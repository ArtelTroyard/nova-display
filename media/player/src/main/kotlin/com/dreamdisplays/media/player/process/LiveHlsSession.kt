package com.dreamdisplays.media.player.process

import com.dreamdisplays.media.player.util.daemon
import com.dreamdisplays.shared.policy.MediaHosts
import org.slf4j.LoggerFactory
import java.io.IOException
import java.net.URI
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * One live HLS media playlist that is loaded ahead: polls it, downloads new segments right away, and hands out a
 * playlist that only lists segments that have already arrived.
 *
 * The first playlist is the exception: it lists everything the stream lists, so that the reader joins at the same
 * place as one that reads the stream directly.
 */
internal class LiveHlsSession(
    private val playlistUrl: String,
    private val fetcher: Fetcher,
    private val onClose: (LiveHlsSession) -> Unit = {},
    private val retryDelayMs: Long = 300L,
) {
    /** A response body and the address it finally came from. */
    class Fetched(val finalUrl: String, val body: ByteArray)

    fun interface Fetcher {
        @Throws(IOException::class)
        fun fetch(url: String): Fetched
    }

    /** One segment of the playlist with the tags in front of it. */
    private class Block(val seq: Long, val url: String, val name: String, val lines: List<String>)

    private class Playlist(
        val targetMs: Long,
        val blocks: List<Block>,
        val header: List<String>,
        val ended: Boolean,
    ) {
        val newest: Long get() = blocks.last().seq
    }

    private val logger = LoggerFactory.getLogger(javaClass)
    private val lock = Any()
    private val downloads: ExecutorService =
        Executors.newFixedThreadPool(PARALLEL_DOWNLOADS) { r -> daemon(r, "MediaPlayer-live-ahead-fetch") }

    // All guarded by [lock].
    private lateinit var current: Playlist
    private val segments = sortedMapOf<Long, CompletableFuture<ByteArray>>()
    private val inits = LinkedHashMap<String, CompletableFuture<ByteArray>>()
    private var nextToLoad = 0L
    private var listedTo = 0L
    private var pollFailure: String? = null
    private var firstTimed = false

    @Volatile
    private var closed = false

    @Volatile
    private var lastReadNanos = System.nanoTime()

    /** `false` once a new reader would be better off opening the stream again. */
    val usable: Boolean get() = !closed && synchronized(lock) { pollFailure == null && !current.ended }

    /**
     * Fetches the first playlist and starts loading.
     *
     * @return `false` when this isn't a live media playlist that can be served from here.
     */
    @Throws(IOException::class)
    fun start(): Boolean {
        val first = try {
            fetchPlaylist()
        } catch (e: IOException) {
            close()
            throw e
        }
        if (first == null || first.ended) {
            close()
            return false
        }
        synchronized(lock) {
            current = first
            listedTo = first.newest
            nextToLoad = (first.newest - JOIN_SEGMENTS + 1).coerceAtLeast(first.blocks.first().seq)
            loadNew()
        }
        daemon(::pollLoop, "MediaPlayer-live-ahead-poll").start()
        return true
    }

    fun touch() {
        lastReadNanos = System.nanoTime()
    }

    fun close() {
        closed = true
        downloads.shutdownNow()
        synchronized(lock) {
            segments.values.forEach { it.cancel(false) }
            segments.clear()
            inits.clear()
        }
        onClose(this)
    }

    /**
     * The playlist as far as its segments have arrived.
     */
    @Throws(IOException::class)
    fun playlist(): String {
        touch()
        synchronized(lock) {
            if (closed) throw IOException("The live stream is closed.")
            pollFailure?.let { throw IOException(it) }
            val blocks = current.blocks
            while (listedTo < current.newest && segments[listedTo + 1].let { it == null || it.isDone }) listedTo++
            val listed = blocks.filter { it.seq <= listedTo }.ifEmpty { [blocks.first()] }
            return buildString {
                current.header.forEach { appendLine(it) }
                listed.forEach { block ->
                    block.lines.forEach { appendLine(it) }
                    appendLine(block.name)
                }
                if (current.ended && listed.size == blocks.size) appendLine("#EXT-X-ENDLIST")
            }
        }
    }

    /**
     * The bytes of the segment or init segment called [name] in [playlist]. Waits if it is still on its way.
     */
    @Throws(IOException::class)
    fun read(name: String): ByteArray {
        touch()
        val download = synchronized(lock) {
            if (closed) throw IOException("The live stream is closed.")
            inits[name] ?: name.substringBefore('.').toLongOrNull()?.let { seq ->
                segments[seq] ?: current.blocks.firstOrNull { it.seq == seq }?.let(::loadSegment)
            }
        } ?: throw IOException("Not part of the stream any more.")
        try {
            return download.get(READ_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        } catch (e: ExecutionException) {
            throw IOException(e.cause?.message ?: "Download failed.", e)
        } catch (e: TimeoutException) {
            throw IOException("Download took too long.", e)
        } catch (e: CancellationException) {
            throw IOException("The live stream is closed.", e)
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            throw IOException(e)
        }
    }

    private fun pollLoop() {
        var failures = 0
        while (!closed) {
            val pause = synchronized(lock) { (current.targetMs / 2).coerceIn(MIN_POLL_MS, MAX_POLL_MS) }
            try {
                Thread.sleep(pause)
            } catch (_: InterruptedException) {
                break
            }
            if (System.nanoTime() - lastReadNanos > IDLE_NANOS) break
            // Nothing new will come; what is there stays readable until the readers are done with it
            if (synchronized(lock) { current.ended || pollFailure != null }) continue
            try {
                val next = fetchPlaylist() ?: throw IOException("The playlist changed to one that can't be loaded ahead.")
                failures = 0
                synchronized(lock) { accept(next) }
            } catch (e: IOException) {
                if (++failures < MAX_POLL_FAILURES) continue
                logger.warn("Live playlist failed $failures times in a row (${e.message}); giving up on it.")
                synchronized(lock) { pollFailure = e.message ?: "Playlist failed." }
            }
        }
        close()
    }

    private fun accept(next: Playlist) {
        // A server may answer with a slightly older copy; a much older one means the stream started over.
        if (next.newest < current.newest) {
            if (current.newest - next.newest <= STALE_SEGMENTS) return
            segments.clear()
            nextToLoad = next.blocks.first().seq
            listedTo = nextToLoad - 1
        }
        current = next
        loadNew()
        evict()
    }

    private fun loadNew() {
        current.blocks.filter { it.seq >= nextToLoad && it.seq !in segments }.forEach(::loadSegment)
        nextToLoad = maxOf(nextToLoad, current.newest + 1)
    }

    private fun loadSegment(block: Block): CompletableFuture<ByteArray> =
        download(block.url, isSegment = true).also { segments[block.seq] = it }

    private fun evict() {
        fun held() = segments.values.sumOf { f -> if (f.isDone && !f.isCompletedExceptionally) f.join().size.toLong() else 0L }
        while (segments.size > KEEP_SEGMENTS || (segments.size > JOIN_SEGMENTS + 1 && held() > KEEP_BYTES)) {
            segments.remove(segments.firstKey())
        }
        while (inits.size > KEEP_INITS) inits.remove(inits.keys.first())
    }

    private fun download(url: String, isSegment: Boolean): CompletableFuture<ByteArray> {
        val result = CompletableFuture<ByteArray>()
        val task = Runnable {
            val started = System.nanoTime()
            var attempt = 0
            while (!result.isDone) {
                try {
                    result.complete(fetcher.fetch(url).body)
                    if (isSegment) logFirstSegment((System.nanoTime() - started) / 1_000_000)
                } catch (e: IOException) {
                    if (closed || ++attempt >= FETCH_ATTEMPTS) {
                        result.completeExceptionally(e)
                    } else try {
                        Thread.sleep(retryDelayMs * attempt)
                    } catch (_: InterruptedException) {
                        result.completeExceptionally(e)
                    }
                } catch (e: RuntimeException) {
                    result.completeExceptionally(e)
                }
            }
        }
        try {
            downloads.execute(task)
        } catch (_: RejectedExecutionException) {
            result.cancel(false) // Closed in the meantime
        }
        return result
    }

    /** One line per stream, so a report shows where it comes from and how long the host takes. */
    private fun logFirstSegment(tookMs: Long) {
        val seconds = synchronized(lock) {
            if (firstTimed) return
            firstTimed = true
            current.targetMs / 1_000.0
        }
        logger.info("Live stream from ${MediaHosts.hostOf(playlistUrl)}: loading ahead, segments up to $seconds s, the first took $tookMs ms.")
    }

    /**
     * Fetches and rewrites the playlist, or returns `null` when it is a master playlist, is empty, or
     * uses byte ranges.
     */
    @Throws(IOException::class)
    private fun fetchPlaylist(): Playlist? {
        val response = fetcher.fetch(playlistUrl)
        val base = URI(response.finalUrl)
        fun absolute(uri: String): String = try {
            base.resolve(uri).toString()
        } catch (e: IllegalArgumentException) {
            throw IOException("Bad address in the playlist.", e)
        }
        val lines = response.body.toString(Charsets.UTF_8).lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lines.firstOrNull()?.startsWith("#EXTM3U") != true) throw IOException("Not a playlist.")

        var seq = 0L
        var targetMs = 2_000L
        var ended = false
        var hasInit = false
        val header = ArrayList<String>()
        val blocks = ArrayList<Block>()
        var tags = ArrayList<String>()
        for (line in lines) {
            when {
                line.startsWith("#EXT-X-STREAM-INF") || line.startsWith("#EXT-X-BYTERANGE") -> return null
                line == "#EXT-X-ENDLIST" -> ended = true
                line.startsWith("#EXT-X-MAP:") -> {
                    if ("BYTERANGE=" in line) return null
                    val uri = uriIn(line) ?: return null
                    hasInit = true
                    tags += line.replace("\"$uri\"", "\"${initName(absolute(uri))}\"")
                }

                line.startsWith("#EXT-X-KEY:") ->
                    tags += uriIn(line)?.let { line.replace("\"$it\"", "\"${absolute(it)}\"") } ?: line

                line.startsWith("#EXTINF") || line == "#EXT-X-DISCONTINUITY" || line.startsWith("#EXT-X-PROGRAM-DATE-TIME") ->
                    tags += line

                line.startsWith("#") -> {
                    if (line.startsWith("#EXT-X-MEDIA-SEQUENCE:")) seq = line.substringAfter(':').trim().toLongOrNull() ?: 0L
                    if (line.startsWith("#EXT-X-TARGETDURATION:")) {
                        targetMs = line.substringAfter(':').trim().toDoubleOrNull()?.let { (it * 1_000).toLong() } ?: targetMs
                    }
                    // Tags between segments that aren't listed above (ad markers, low-latency parts) mean nothing to FFmpeg
                    if (blocks.isEmpty()) header += line
                }

                else -> {
                    val url = absolute(line)
                    blocks += Block(seq, url, "$seq.${extensionOf(url, hasInit)}", tags)
                    tags = ArrayList()
                    seq++
                }
            }
        }
        return if (blocks.isEmpty()) null else Playlist(targetMs, blocks, header, ended)
    }

    private fun initName(url: String): String = synchronized(lock) {
        val name = "init${url.hashCode().toUInt().toString(16)}.mp4"
        inits[name]?.takeIf { !it.isCompletedExceptionally } ?: download(url, isSegment = false).also { inits[name] = it }
        name
    }

    private fun uriIn(tag: String): String? =
        tag.substringAfter("URI=\"", "").substringBefore('"').takeIf { it.isNotEmpty() }

    /** FFmpeg refuses segments whose extension doesn't fit their content, so a known one is kept. */
    private fun extensionOf(url: String, hasInit: Boolean): String {
        val own = url.substringBefore('?').substringAfterLast('/').substringAfterLast('.', "").lowercase()
        return if (own in SEGMENT_EXTENSIONS) own else if (hasInit) "m4s" else "ts"
    }

    companion object {
        /** How long a stream nobody reads is still loaded. */
        const val IDLE_NANOS = 30_000_000_000L

        /** FFmpeg and [HlsAudioFeeder] both join this many segments before the end. */
        private const val JOIN_SEGMENTS = 3
        private const val KEEP_SEGMENTS = 8
        private const val KEEP_BYTES = 64L * 1024L * 1024L
        private const val KEEP_INITS = 8
        private const val STALE_SEGMENTS = 3
        private const val PARALLEL_DOWNLOADS = 3
        private const val FETCH_ATTEMPTS = 3
        private const val MAX_POLL_FAILURES = 4
        private const val MIN_POLL_MS = 500L
        private const val MAX_POLL_MS = 2_500L
        private const val READ_TIMEOUT_MS = 20_000L
        private val SEGMENT_EXTENSIONS = setOf("ts", "m4s", "mp4", "aac", "m4a", "m4v", "cmfv", "cmfa")
    }
}
