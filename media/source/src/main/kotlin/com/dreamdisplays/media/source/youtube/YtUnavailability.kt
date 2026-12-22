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
 *
 * NewPipe only has a type of its own for some refusals; the rest arrive as a plain "content not
 * available" that quotes YouTube, so the wording is read too.
 */
object YtUnavailability {
    private const val TTL_NANOS = 10L * 60L * 1_000_000_000L

    private class Verdict(val error: DreamMediaException, val specific: Boolean, val atNanos: Long)

    private val QUOTED = Regex("\"(.+)\"", RegexOption.DOT_MATCHES_ALL)
    private const val MAX_QUOTE_LENGTH = 120

    private val verdicts = ConcurrentHashMap<String, Verdict>()

    /** Records [error] for [url] when it is one of NewPipe's "content not available" refusals. */
    fun record(url: String, error: Throwable) {
        val reason = generateSequence(error) { it.cause }.firstOrNull { it is ContentNotAvailableException } ?: return
        val specific = when (reason) {
            is PrivateContentException -> privateVideo(reason)
            is AgeRestrictedContentException -> ageRestricted(reason)
            is GeographicRestrictionException -> geoBlocked(reason)
            is PaidContentException -> membersOnly(reason)
            else -> classify(reason.message, reason)
        }
        store(url, specific ?: generic(reason), specific != null)
    }

    /**
     * Records [message] (`yt-dlp`'s error output) for [url] when it names a reason. A message that
     * doesn't is ignored: yt-dlp also fails for reasons that have nothing to do with the video.
     */
    fun recordMessage(url: String, message: String?) {
        classify(message, null)?.let { store(url, it, specific = true) }
    }

    private fun store(url: String, error: DreamMediaException, specific: Boolean) {
        evictExpired()
        val verdict = Verdict(error, specific, System.nanoTime())
        // A vague refusal never replaces one that says why.
        verdicts.merge(key(url), verdict) { old, new -> if (old.specific && !new.specific) old else new }
    }

    private fun classify(message: String?, cause: Throwable?): DreamMediaException? {
        val text = message?.lowercase() ?: return null
        return when {
            "confirm your age" in text || "age-restricted" in text || "inappropriate for some users" in text -> ageRestricted(cause)
            "not a bot" in text -> DreamMediaException.Network(
                "YouTube wants this connection to prove it isn't a bot. Try again later.", cause, isFatal = true,
            )
            "private video" in text || "video is private" in text -> privateVideo(cause)
            "in your country" in text || "in your region" in text || "your location" in text -> geoBlocked(cause)
            "members-only" in text || "channel's members" in text || "requires payment" in text -> membersOnly(cause)
            else -> null
        }
    }

    private fun privateVideo(cause: Throwable?) = DreamMediaException.NotFound("This video is private.", cause)

    private fun ageRestricted(cause: Throwable?) = DreamMediaException.NotFound(
        "This video is age-restricted and can't be played without a signed-in YouTube account.", cause,
    )

    private fun geoBlocked(cause: Throwable?) =
        DreamMediaException.GeoBlocked("This video isn't available in this region.", cause)

    private fun membersOnly(cause: Throwable?) =
        DreamMediaException.NotFound("This video is only available to paying members.", cause)

    /** No reason we know, so pass on YouTube's own words when it gave any. */
    private fun generic(reason: Throwable): DreamMediaException {
        val quote = reason.message?.let(QUOTED::find)?.groupValues?.get(1)?.trim()?.trimEnd('.')
            ?.takeIf { it.isNotEmpty() && it != "null" }
        return DreamMediaException.NotFound(
            if (quote == null) "This video is unavailable (removed or blocked)."
            else "YouTube says: ${quote.take(MAX_QUOTE_LENGTH)}.",
            reason,
        )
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
