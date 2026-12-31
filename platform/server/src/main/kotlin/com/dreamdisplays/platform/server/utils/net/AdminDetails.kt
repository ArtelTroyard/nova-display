// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.server.utils.net

import com.dreamdisplays.core.protocol.common.packets.AdminDisplayDetail
import com.dreamdisplays.core.protocol.common.packets.AdminDisplaySummary
import com.dreamdisplays.core.protocol.common.packets.AdminSpeaker
import com.dreamdisplays.platform.server.datatypes.display.DisplayData
import com.dreamdisplays.platform.server.playback.TimelineManager
import com.dreamdisplays.platform.server.speakers.ServerSpeakers
import java.util.UUID

/**
 * Everything the Admin screen's detail view shows about [display] (#102). [summary] is its row in the
 * listing, which each platform builds itself; [nameOf] finds the name of a player who made a speaker.
 */
internal fun adminDetailOf(
    display: DisplayData, summary: AdminDisplaySummary, nameOf: (UUID) -> String?,
): AdminDisplayDetail {
    val speakers = ServerSpeakers.current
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
        hasSpeakers = speakers != null,
        speakers = speakers?.ofDisplay(display.id).orEmpty().map {
            AdminSpeaker(it.place, it.x, it.y, it.z, nameOf(it.ownerId).orEmpty())
        },
    )
}
