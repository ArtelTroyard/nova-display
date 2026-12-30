// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
@file:OptIn(Experimental::class)

package com.dreamdisplays.platform.client.acoustics

import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.media.audio.SpeakerChannel
import java.util.*
import kotlin.math.sqrt

/**
 * Where a display's sound comes from besides the screen. An add-on that has speaker blocks, such as
 * Nova Audio, installs itself here; without one, 3D audio has no Enhanced level.
 */
interface WorldSpeakers {
    /**
     * Whether [displayId] has speakers, near or far.
     */
    fun hasSpeakers(displayId: UUID): Boolean

    /**
     * The balance between the screen and the speakers of [displayId] for a listener at [x], [y], [z].
     * [rangeGain] turns a distance into the display's audio range gain, from 0 to 1.
     */
    fun mix(displayId: UUID, x: Double, y: Double, z: Double, rangeGain: (Double) -> Double): SpeakerBalance

    companion object {
        /**
         * The installed add-on, or `null`.
         */
        @Volatile
        var current: WorldSpeakers? = null
    }
}

/**
 * How a screen and its speakers share the sound for one listener.
 */
class SpeakerBalance(
    val screenGain: Float,
    val screenMono: Float,
    val speakers: List<PlacedSpeaker>,
) {
    /**
     * How far a listener at [x], [y], [z] is from the closest speaker in range, or from the screen when
     * that is closer ([toScreen]).
     */
    fun nearest(toScreen: Double, x: Double, y: Double, z: Double): Double =
        speakers.minOfOrNull { it.distanceTo(x, y, z) }?.let { minOf(it, toScreen) } ?: toScreen

    companion object {
        /**
         * All sound comes from the screen.
         */
        val SCREEN_ONLY = SpeakerBalance(1f, 0f, [])
    }
}

/**
 * A speaker in range: its blocks, the middle of them, and its audio range gain.
 */
class PlacedSpeaker(
    val id: UUID,
    val channel: SpeakerChannel,
    val gain: Float,
    val x: Double,
    val y: Double,
    val z: Double,
    private val blocksX: IntRange,
    private val blocksY: IntRange,
    private val blocksZ: IntRange,
) {
    fun distanceTo(x: Double, y: Double, z: Double): Double {
        val dx = this.x - x
        val dy = this.y - y
        val dz = this.z - z
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    fun contains(blockX: Int, blockY: Int, blockZ: Int): Boolean =
        blockX in blocksX && blockY in blocksY && blockZ in blocksZ
}
