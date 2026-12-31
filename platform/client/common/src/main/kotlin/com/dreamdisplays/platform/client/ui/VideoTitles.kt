// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.client.ui

import com.dreamdisplays.api.media.source.CustomMediaUrls
import com.dreamdisplays.api.media.source.MediaSource
import com.dreamdisplays.media.source.bilibili.BilibiliMetadataCache
import com.dreamdisplays.media.source.kick.KickMetadataCache
import com.dreamdisplays.media.source.twitch.TwitchMetadataCache
import com.dreamdisplays.media.source.vimeo.VimeoMetadataCache
import com.dreamdisplays.media.source.youtube.cache.VideoMetadataCache
import com.dreamdisplays.media.source.youtube.cache.VideoTitleCache

/**
 * Titles for links the menus list but don't play, such as queued videos (#46). The titles come from
 * the same caches the preview and the search use.
 *
 * Client thread only.
 */
object VideoTitles {
    private class Entry(val source: MediaSource, var askedAtMs: Long = 0, var title: String? = null)

    /** The most recently used links, parsed once: the menus ask for every row on every frame. */
    private val entries = object : LinkedHashMap<String, Entry>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>): Boolean = size > MAX_ENTRIES
    }

    /**
     * The title of the video behind [url], or `null` while it isn't known. A missing title is looked
     * up in the background, so a later call has it.
     */
    fun of(url: String): String? {
        if (url.isBlank()) return null
        val entry = entries.getOrPut(url) { Entry(MediaSource.from(url)) }
        // Kept here once known: the caches drop a title after half an hour, and the row would fall back to its link.
        titleOf(entry.source)?.takeIf { it.isNotBlank() }?.let { entry.title = it }
        entry.title?.let { return it }

        // A private or removed video never gets a title, so don't ask for it again on every frame.
        val now = System.currentTimeMillis()
        if (now - entry.askedAtMs >= RETRY_MS) {
            entry.askedAtMs = now
            request(entry.source)
        }
        return null
    }

    private fun titleOf(source: MediaSource): String? = when (source) {
        is MediaSource.YouTube -> VideoTitleCache.get(source.videoId)
        is MediaSource.Twitch -> TwitchMetadataCache.get(TwitchMetadataCache.cacheKey(source))?.title
        is MediaSource.Vimeo -> VimeoMetadataCache.get(VimeoMetadataCache.cacheKey(source))?.title
        is MediaSource.Kick -> KickMetadataCache.get(KickMetadataCache.cacheKey(source))?.title
        is MediaSource.Bilibili -> BilibiliMetadataCache.get(BilibiliMetadataCache.cacheKey(source))?.title
        // A direct link has no title anywhere; its file name says the most.
        is MediaSource.DirectStream -> CustomMediaUrls.displayName(source.streamUrl)
        is MediaSource.Remote -> null
    }

    private fun request(source: MediaSource) {
        when (source) {
            is MediaSource.YouTube -> VideoMetadataCache.requestAsync(source.videoId)
            is MediaSource.Twitch -> TwitchMetadataCache.requestAsync(source)
            is MediaSource.Vimeo -> VimeoMetadataCache.requestAsync(source)
            is MediaSource.Kick -> KickMetadataCache.requestAsync(source)
            is MediaSource.Bilibili -> BilibiliMetadataCache.requestAsync(source)
            is MediaSource.DirectStream, is MediaSource.Remote -> {}
        }
    }

    private const val MAX_ENTRIES = 200
    private const val RETRY_MS = 30_000L
}
