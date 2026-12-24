// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.server.utils.net

import com.dreamdisplays.core.protocol.common.packets.AdminDisplayDetail
import com.dreamdisplays.core.protocol.common.packets.AdminDisplaySummary
import com.dreamdisplays.platform.server.datatypes.display.DisplayData
import com.dreamdisplays.platform.server.playback.TimelineManager

/**
 * Everything the Admin screen's detail view shows about [display] (#102). [summary] is its row in the
 * listing, which each platform builds itself.
 */
internal fun adminDetailOf(display: DisplayData, summary: AdminDisplaySummary): AdminDisplayDetail {
    val clock = TimelineManager.clockOf(display)
    return AdminDisplayDetail(
        id = display.id,
        found = true,
        summary = summary,
        width = display.width,
        height = display.height,
        facing = display.displayBox.facing.byte.toInt(),
        access = display.access.wire,
        audioRange = display.audioRange ?: -1,
        positionMs = clock?.positionMs ?: -1,
        durationMs = display.duration?.let { it / 1_000_000L } ?: 0,
        paused = clock?.paused ?: false,
        queue = display.queue.map { it.url },
    )
}
