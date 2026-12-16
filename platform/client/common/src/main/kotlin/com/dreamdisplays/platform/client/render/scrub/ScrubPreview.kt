package com.dreamdisplays.platform.client.render.scrub

import com.dreamdisplays.media.player.process.FFmpegBinary
import com.dreamdisplays.media.runtime.security.MediaHostGuard
import com.dreamdisplays.platform.client.compat.render.Identifier
import com.dreamdisplays.platform.client.render.texture.sha1Hex
import com.dreamdisplays.platform.client.render.texture.RegisteredTexture
import com.dreamdisplays.shared.policy.MediaHosts
import com.dreamdisplays.util.DreamCoroutines
import com.github.benmanes.caffeine.cache.Cache
import com.github.benmanes.caffeine.cache.Caffeine
import com.github.benmanes.caffeine.cache.RemovalCause
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import net.minecraft.client.Minecraft
import org.slf4j.LoggerFactory
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.cancellation.CancellationException

/**
 * Generates and caches seek-bar scrub-preview thumbnails: sparse frames sampled across
 * the video duration via `FFmpeg`.
 */
object ScrubPreview {
    private val logger = LoggerFactory.getLogger(javaClass)

    private const val SAMPLE_COUNT = 20
    private const val THIRD_PARTY_SAMPLE_COUNT = 6
    private const val MIN_SAMPLE_SPACING_NANOS = 5_000_000_000L
    private const val EXTRACT_CONCURRENCY = 2
    private const val THIRD_PARTY_CONCURRENCY = 1

    /**
     * Past this length a preview frame means a deep range read into a multi-GB file, which competes
     * with the displays playing the same video (#139), so frames are read one at a time.
     */
    private const val LONG_VIDEO_NANOS = 3_600_000_000_000L

    /** Stop sampling after this many failures in a row: the rest would fail the same way (#139). */
    private const val MAX_CONSECUTIVE_FAILURES = 3

    const val FRAME_WIDTH = 256
    const val FRAME_HEIGHT = 144

    private class Frame(val timestampNanos: Long, val texture: Identifier)

    private val FRAMES: Cache<String, List<Frame>> = Caffeine.newBuilder()
        .maximumSize(8)
        .expireAfterAccess(30, TimeUnit.MINUTES)
        .removalListener<String, List<Frame>> { _, frames, cause ->
            if (cause != RemovalCause.REPLACED) releaseAll(frames)
        }
        .build()

    private val IN_FLIGHT: Cache<String, Boolean> = Caffeine.newBuilder()
        .maximumSize(64)
        .expireAfterWrite(10, TimeUnit.MINUTES)
        .build()

    /**
     * Schedules background generation of scrub-preview frames for [key] if
     * not already generated or in flight.
     */
    fun request(key: String, rawUrl: String, durationNanos: Long, seekByDecoding: Boolean = false) {
        if (durationNanos <= 0 || FRAMES.getIfPresent(key) != null) return
        if (IN_FLIGHT.asMap().putIfAbsent(key, true) != null) return

        logger.info("Requesting scrub preview for $key (durationNanos=$durationNanos).")

        DreamCoroutines.clientIo.launch {
            runCatching {
                val safeUrl = MediaHostGuard.resolveSafeUrl(rawUrl)
                generate(key, safeUrl, durationNanos, seekByDecoding)
            }.onFailure { e ->
                if (e is CancellationException) throw e

                logger.warn("Scrub preview generation failed for $key: ${e.message}.", e)
                FRAMES.put(key, [])
            }.also {
                IN_FLIGHT.invalidate(key)
            }
        }
    }

    /**
     * @return the texture of the frame nearest [positionNanos] for [key],
     * or `null` if not ready yet.
     */
    fun frameAt(key: String, positionNanos: Long): Identifier? {
        val frames = FRAMES.getIfPresent(key) ?: return null
        if (frames.isEmpty()) return null
        var lo = 0
        var hi = frames.size - 1
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            if (frames[mid].timestampNanos <= positionNanos) lo = mid else hi = mid - 1
        }
        return frames[lo].texture
    }

    private suspend fun generate(key: String, sourceUrl: String, durationNanos: Long, seekByDecoding: Boolean) {
        val ffmpeg = FFmpegBinary.getPath()
        if (ffmpeg == null) {
            logger.warn("Scrub preview aborted for $key: no FFmpeg binary available.")
            FRAMES.put(key, [])
            return
        }
        val firstParty = MediaHosts.isFirstParty(sourceUrl)
        val samples = if (firstParty) SAMPLE_COUNT else THIRD_PARTY_SAMPLE_COUNT
        val concurrency =
            if (firstParty && durationNanos < LONG_VIDEO_NANOS) EXTRACT_CONCURRENCY else THIRD_PARTY_CONCURRENCY
        val spacing = (durationNanos / samples).coerceAtLeast(MIN_SAMPLE_SPACING_NANOS)
        val timestamps = generateSequence(spacing / 2) { it + spacing }.takeWhile { it < durationNanos }.toList()
        logger.info("Generating $key: ${timestamps.size} sample(s), concurrency=$concurrency, ffmpeg=$ffmpeg.")

        val collected = Collections.synchronizedList(ArrayList<Frame>(timestamps.size))
        val semaphore = Semaphore(concurrency)
        val failuresInARow = AtomicInteger()
        FRAMES.put(key, [])
        val outcomes = coroutineScope {
            timestamps.map { ts ->
                async {
                    semaphore.withPermit {
                        if (failuresInARow.get() >= MAX_CONSECUTIVE_FAILURES) return@withPermit false
                        val bytes = ScrubFrameExtractor.extract(key, ffmpeg, sourceUrl, ts, seekByDecoding)
                        val id = bytes?.let { registerFrame(key, ts, it) }
                        if (id != null) {
                            failuresInARow.set(0)
                            collected.add(Frame(ts, id))
                            FRAMES.put(key, collected.sortedBy { it.timestampNanos })
                        } else if (failuresInARow.incrementAndGet() == MAX_CONSECUTIVE_FAILURES) {
                            logger.warn("Scrub preview for $key stopped after $MAX_CONSECUTIVE_FAILURES failed frames in a row.")
                        }
                        id != null
                    }
                }
            }.awaitAll()
        }
        val failures = outcomes.count { !it }
        logger.info("Generated $key: ${collected.size} frame(s) ready, $failures extraction failure(s).")
    }

    private fun registerFrame(key: String, timestampNanos: Long, bytes: ByteArray): Identifier? {
        val image = runCatching {
            ScrubFrameDecoder.decode(bytes)
        }.onFailure { e ->
            logger.warn("Scrub frame decode failed for $key@$timestampNanos: ${e.message}.")
        }.getOrNull() ?: return null

        val latch = CountDownLatch(1)
        var result: Identifier? = null
        Minecraft.getInstance().execute {
            runCatching {
                val texKey = "$key@$timestampNanos"
                result = RegisteredTexture.dynamic("scrub/${sha1Hex(texKey)}", image).id
            }.onFailure { e ->
                logger.warn("Scrub frame register failed for $key@$timestampNanos: ${e.message}.")
                runCatching { image.close() }
            }.also {
                latch.countDown()
            }
        }
        latch.await(5, TimeUnit.SECONDS)
        return result
    }

    private fun releaseAll(frames: List<Frame>?) {
        if (frames.isNullOrEmpty()) return
        Minecraft.getInstance().execute {
            for (f in frames) RegisteredTexture.release(f.texture)
        }
    }
}
