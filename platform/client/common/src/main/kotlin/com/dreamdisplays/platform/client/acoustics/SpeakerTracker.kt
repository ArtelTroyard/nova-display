// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
@file:OptIn(Experimental::class)

package com.dreamdisplays.platform.client.acoustics

import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.media.audio.ListenerPose
import com.dreamdisplays.api.media.audio.SpeakerSource
import java.util.*

/**
 * Turns the speakers of one display into sound sources each tick. Walls are only checked every
 * [occlusionIntervalTicks] ticks, like those between the listener and the screen.
 */
class SpeakerTracker(private val probe: VoxelProbe, private val occlusionIntervalTicks: Int) {
    private var occlusion: Map<UUID, Float> = emptyMap()
    private var countdown = 0

    /**
     * The sources for [speakers] at the viewer's own [volume]. [behindCue] makes speakers behind the listener
     * sound like they are behind.
     */
    fun update(
        speakers: List<PlacedSpeaker>, listener: ListenerPose, volume: Float, behindCue: Boolean,
    ): List<SpeakerSource> {
        if (speakers.isEmpty()) {
            occlusion = emptyMap()
            countdown = 0
            return []
        }
        if (countdown > 0 && speakers.all { it.id in occlusion }) {
            countdown--
        } else {
            occlusion = speakers.associate { it.id to probe.probeOcclusion(it, listener) }
            countdown = occlusionIntervalTicks
        }
        return speakers.map {
            SpeakerSource(it.id, it.x, it.y, it.z, it.channel, it.gain * volume, occlusion[it.id] ?: 0f, behindCue)
        }
    }
}
