package com.dreamdisplays.media.source.youtube

import com.dreamdisplays.media.source.youtube.model.YtStream
import com.dreamdisplays.shared.policy.MediaHosts
import com.dreamdisplays.util.net.DreamHttpClient
import org.slf4j.LoggerFactory
import java.io.IOException
import java.net.URI

/**
 * Finds stream URLs YouTube will only serve the first minute or so of: it hands them out normally,
 * then answers 403 for every byte past that point, so the video freezes or starts over partway
 * through (#147). Asking for the last bytes of one small stream shows it before playback starts.
 *
 * URLs from the same YouTube app (the `c` parameter) share their fate, so one is asked per app.
 */
internal class YtCutShortProbe(private val statusOfRange: (url: String, from: Long, to: Long) -> Int = ::requestStatus) {
    private val logger = LoggerFactory.getLogger(javaClass)

    /**
     * [streams] without those YouTube would cut off. Empty when it would cut off all of them; the
     * same list when none are, or when that can't be told (live, too short, probe failed).
     */
    fun withoutCutShort(streams: List<YtStream>): List<YtStream> {
        val refused = streams.filter(::canBeCutShort)
            .groupBy { appOf(it.url) }
            .filterValues { group -> isRefused(group.minBy { contentLength(it.url) ?: Long.MAX_VALUE }.url) }
            .keys
        if (refused.isEmpty()) return streams
        logger.info("YouTube only serves the start of this video to {}; looking for another source.", refused)
        return streams.filterNot { isVideoPlayback(it.url) && appOf(it.url) in refused }
    }

    private fun canBeCutShort(stream: YtStream): Boolean =
        !stream.isLive && stream.durationNanos > MIN_DURATION_NANOS &&
            isVideoPlayback(stream.url) && contentLength(stream.url) != null

    private fun isRefused(url: String): Boolean {
        val length = contentLength(url) ?: return false
        return try {
            statusOfRange(url, (length - PROBE_BYTES).coerceAtLeast(0L), length - 1) == HTTP_FORBIDDEN
        } catch (e: IOException) {
            // Not a refusal: leave the verdict to playback, which re-resolves if the stream is cut off.
            logger.debug("Could not check whether YouTube serves the whole video: {}", e.message)
            false
        }
    }

    private companion object {
        /** The cut comes after about 60 s; anything this short plays out before it. */
        const val MIN_DURATION_NANOS = 60_000_000_000L
        const val PROBE_BYTES = 1024L
        const val HTTP_FORBIDDEN = 403

        fun isVideoPlayback(url: String): Boolean =
            MediaHosts.hostOf(url)?.endsWith(".googlevideo.com") == true && "/videoplayback" in url

        fun appOf(url: String): String = param(url, "c") ?: "unknown"

        fun contentLength(url: String): Long? = param(url, "clen")?.toLongOrNull()?.takeIf { it > 0L }

        fun param(url: String, name: String): String? =
            runCatching { URI(url).rawQuery }.getOrNull()
                ?.split('&')
                ?.firstOrNull { it.startsWith("$name=") }
                ?.substringAfter('=')

        fun requestStatus(url: String, from: Long, to: Long): Int {
            val headers = buildMap {
                put("Range", listOf("bytes=$from-$to"))
                MediaHosts.refererFor(url)?.let { put("Referer", listOf(it)) }
                MediaHosts.userAgentFor(url)?.let { put("User-Agent", listOf(it)) }
            }
            return DreamHttpClient.executeLimited(
                url, PROBE_BYTES.toInt(),
                DreamHttpClient.RequestOptions(headers = headers, connectTimeoutMs = 4_000, readTimeoutMs = 4_000),
            ).code
        }
    }
}
