package com.dreamdisplays.media.source.youtube

import com.dreamdisplays.api.media.model.DreamMediaException
import org.schabi.newpipe.extractor.exceptions.AgeRestrictedContentException
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException
import org.schabi.newpipe.extractor.exceptions.GeographicRestrictionException
import org.schabi.newpipe.extractor.exceptions.PaidContentException
import org.schabi.newpipe.extractor.exceptions.PrivateContentException
import com.dreamdisplays.api.media.source.YouTubeUrls
import java.util.concurrent.ConcurrentHashMap

/**
 * Remembers why YouTube refused a video (private, removed, age-restricted, region-blocked) when
 * NewPipeExtractor says so, so that a resolve that fails everywhere can tell the player *why*
 * instead of a generic "all resolvers failed" (#148).
 *
 * A verdict is only used once every resolver has failed: yt-dlp may still play an
 * age-restricted video with the player's cookies, so it never short-circuits a resolve.
 */
object YtUnavailability {
    private const val TTL_NANOS = 10L * 60L * 1_000_000_000L

    private class Verdict(val error: DreamMediaException, val atNanos: Long)

    private val verdicts = ConcurrentHashMap<String, Verdict>()

    /** Records [error] for [url] when it is one of NewPipe's "content not available" refusals. */
    fun record(url: String, error: Throwable) {
        val reason = generateSequence(error) { it.cause }.firstOrNull { it is ContentNotAvailableException } ?: return
        val mapped = when (reason) {
            is PrivateContentException -> DreamMediaException.NotFound("This video is private.", reason)
            is AgeRestrictedContentException -> DreamMediaException.NotFound(
                "This video is age-restricted and can't be played without a signed-in YouTube account.", reason,
            )
            is GeographicRestrictionException -> DreamMediaException.GeoBlocked("This video isn't available in this region.", reason)
            is PaidContentException -> DreamMediaException.NotFound("This video is only available to paying members.", reason)
            else -> DreamMediaException.NotFound("This video is unavailable (removed or blocked).", reason)
        }
        evictExpired()
        verdicts[key(url)] = Verdict(mapped, System.nanoTime())
    }

    /** The recorded reason [url] can't be played, or `null` when none is known. */
    fun verdictFor(url: String): DreamMediaException? {
        val verdict = verdicts[key(url)] ?: return null
        if (System.nanoTime() - verdict.atNanos > TTL_NANOS) {
            verdicts.remove(key(url), verdict)
            return null
        }
        return verdict.error
    }

    private fun key(url: String): String = YouTubeUrls.extractVideoId(url) ?: url

    private fun evictExpired() {
        val now = System.nanoTime()
        verdicts.entries.removeIf { now - it.value.atNanos > TTL_NANOS }
    }
}
