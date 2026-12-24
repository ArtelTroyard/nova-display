// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.api.playback.model

import kotlinx.serialization.Serializable

/**
 * One queued video on a display's Queue: the same `(url, lang)` pair [DisplayData.url]/
 * [DisplayData.lang] hold for the video currently playing, just waiting its turn. [playlist] is the
 * id of the YouTube playlist the video was added from, or empty when it was added on its own.
 *
 * @since 1.9.x
 */
@Serializable
data class QueueEntry(val url: String, val lang: String = "", val playlist: String = "")
