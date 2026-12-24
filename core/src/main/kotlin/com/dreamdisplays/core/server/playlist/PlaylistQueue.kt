// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.core.server.playlist

import com.dreamdisplays.api.media.source.YouTubeUrls
import com.dreamdisplays.api.playback.model.QueueEntry

/**
 * How a playlist goes into a display's Queue (#52), shared by every server platform.
 */
object PlaylistQueue {
    /** Most videos one playlist link adds. */
    const val MAX_VIDEOS: Int = 20

    /**
     * Whether [queue] still holds videos from a playlist. Until they have played or the queue is
     * cleared, no other video may replace the current one.
     */
    fun holdsPlaylist(queue: List<QueueEntry>): Boolean = queue.any { it.playlist.isNotEmpty() }

    /**
     * What to do with a playlist: [playNow] goes on the display (if it should start right away) and
     * [queued] to the end of the queue. [cut] when some of its videos didn't fit.
     */
    data class Plan(val playNow: QueueEntry?, val queued: List<QueueEntry>, val cut: Boolean) {
        val size: Int get() = queued.size + if (playNow != null) 1 else 0
    }

    /**
     * Fits [videoIds] of playlist [id] into a queue of [queueSize] entries that may hold [maxQueueSize].
     *
     * @return `null` when there is no room for even one.
     */
    fun plan(
        id: String, videoIds: List<String>, lang: String, startNow: Boolean, queueSize: Int, maxQueueSize: Int,
    ): Plan? {
        val room = (maxQueueSize - queueSize).coerceAtLeast(0) + if (startNow) 1 else 0
        val entries = videoIds.take(minOf(MAX_VIDEOS, room)).map { QueueEntry(YouTubeUrls.watchUrl(it), lang, id) }
        if (entries.isEmpty()) return null
        val cut = entries.size < videoIds.size
        return if (startNow) Plan(entries.first(), entries.drop(1), cut) else Plan(null, entries, cut)
    }
}
