// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.server.speakers

import io.github.arteltroyard.novaaudio.api.NovaAudio
import java.util.*

/**
 * The speakers of [displayId] in Nova Audio. Only call this when Nova Audio is installed.
 */
internal fun speakersOf(displayId: UUID): List<ServerSpeaker> =
    if (!NovaAudio.isAvailable) [] else NovaAudio.speakers.ofDisplay(displayId).map {
        // By name, because the rear ones don't exist in 1.0.0-beta.1.
        val place = when (it.side.name) {
            "LEFT" -> 0
            "RIGHT" -> 1
            "REAR_LEFT" -> 2
            else -> 3
        }
        ServerSpeaker(place, it.box.minX, it.box.minY, it.box.minZ, it.ownerId)
    }
