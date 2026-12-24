// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.api.media.audio

import com.dreamdisplays.api.Experimental
import java.util.*

/**
 * One speaker block in the world that plays a part of a display's sound, for one game tick.
 *
 * @since 1.0.2
 */
@Experimental
data class SpeakerSource(
    /**
     * Tells the speakers of one display apart between ticks.
     */
    val id: UUID,

    /**
     * World position the sound comes from.
     */
    val x: Double,
    val y: Double,
    val z: Double,

    /**
     * Which part of the stereo sound it plays.
     */
    val channel: SpeakerChannel,

    /**
     * Loudness: the viewer's volume times the display's audio range gain. Distance falloff comes on top.
     */
    val gain: Float,

    /**
     * Blockage between the listener and the speaker: 0 = open, 1 = fully walled off.
     */
    val occlusion: Float = 0f,
)

/**
 * The part of a display's stereo sound a speaker plays.
 *
 * @since 1.0.2
 */
@Experimental
enum class SpeakerChannel {
    LEFT,
    RIGHT,

    /**
     * Left and right mixed together.
     */
    BOTH,
}
