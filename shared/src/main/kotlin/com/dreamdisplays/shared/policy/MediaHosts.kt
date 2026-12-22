package com.dreamdisplays.shared.policy

import com.dreamdisplays.api.media.source.MediaPlatform
import java.net.URI
import java.util.*

/**
 * Which hosts the mod talks to on its own initiative, and which
 * it only reaches because a player pasted a link at it.
 *
 * The distinction drives how a request is made rather than whether it
 * is made: a host nobody vouched for gets no identifying headers, tighter
 * limits, and has to prove it really serves media.
 */
object MediaHosts {
    private val PLATFORM_DOMAINS: List<Pair<MediaPlatform, List<String>>> = [
        MediaPlatform.YOUTUBE to [
            "youtube.com", "youtu.be", "youtube-nocookie.com", "ytimg.com", "ggpht.com",
            "googlevideo.com", "googleusercontent.com", "youtubei.googleapis.com",
        ],
        MediaPlatform.TWITCH to ["twitch.tv", "ttvnw.net", "jtvnw.net", "live-video.net"],
        MediaPlatform.VIMEO to ["vimeo.com", "vimeocdn.com"],
        MediaPlatform.KICK to ["kick.com"],
        MediaPlatform.BILIBILI to ["bilibili.com", "hdslb.com", "bilivideo.com"],
    ]

    private val PLATFORM_REFERERS: Map<MediaPlatform, String> = mapOf(
        MediaPlatform.YOUTUBE to "https://www.youtube.com/",
        MediaPlatform.TWITCH to "https://www.twitch.tv/",
        MediaPlatform.VIMEO to "https://vimeo.com/",
        MediaPlatform.KICK to "https://kick.com/",
        MediaPlatform.BILIBILI to "https://www.bilibili.com/",
    )

    /**
     * The platform [url]'s host belongs to, or `null` when it belongs
     * to none of them.
     */
    fun platformOf(url: String): MediaPlatform? {
        val host = hostOf(url) ?: return null
        return PLATFORM_DOMAINS.firstOrNull { (_, domains) -> domains.any { covers(host, it) } }?.first
    }

    /**
     * `true` when [url] points at one of the supported platforms.
     *
     * `false` covers everything a player can paste, which is exactly the traffic
     * that must not carry anything identifying.
     */
    fun isFirstParty(url: String): Boolean = platformOf(url) != null

    /**
     * The `Referer` to send with [url], or `null` to send none.
     */
    fun refererFor(url: String): String? = platformOf(url)?.let { PLATFORM_REFERERS[it] }

    /**
     * YouTube signs a stream URL for the app that asked for it (`c=VISIONOS` for the one
     * NewPipeExtractor signs in as) and may refuse other apps, so requests for such a URL must name
     * the same app. Has to match the pinned NewPipeExtractor's own value; `YtUserAgentTest` checks it.
     */
    const val YOUTUBE_VISIONOS_USER_AGENT =
        "com.google.visionos.youtube/1.04(RealityDevice17,1; U; CPU visionOS 26_6_0 like Mac OS X; GB)"

    /**
     * The `User-Agent` [url] was signed for, or `null` when any will do.
     */
    fun userAgentFor(url: String): String? {
        if (hostOf(url)?.let { covers(it, "googlevideo.com") } != true) return null
        val query = runCatching { URI(url.trim()).rawQuery }.getOrNull() ?: return null
        return YOUTUBE_VISIONOS_USER_AGENT.takeIf { "c=VISIONOS" in query.split('&') }
    }

    /**
     * Host of [url] in lower case, without IPv6 literal brackets, or `null` when it has none.
     */
    fun hostOf(url: String): String? = runCatching {
        URI(url.trim()).host?.removeSurrounding("[", "]")?.lowercase(Locale.ROOT)?.takeIf { it.isNotEmpty() }
    }.getOrNull()

    private fun covers(host: String, domain: String): Boolean =
        host == domain || host.endsWith(".$domain")
}
