@file:OptIn(Experimental::class)

package com.dreamdisplays.core.audio

import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.media.audio.AcousticEnvironment

/**
 * Traces the world around a display.
 */
interface AcousticProbePort {
    /**
     * Reverb character of the space that the screen of [source] faces.
     */
    fun probeReverb(source: ProbeSource): AcousticEnvironment

    /**
     * Occlusion from 0 (open) to 1 (blocked) between the screen of [source] and its listener.
     */
    fun probeOcclusion(source: ProbeSource): Float
}
