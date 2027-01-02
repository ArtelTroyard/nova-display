// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
@file:OptIn(Experimental::class)

package com.dreamdisplays.platform.client.acoustics

import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.media.audio.SpeakerChannel
import com.dreamdisplays.core.audio.SoundBox
import java.util.*
import kotlin.math.sqrt

/**
 * Where a display's sound comes from besides the screen. An add-on that has speaker blocks, such as
 * Nova Audio, installs itself here; without one, 3D audio has no Enhanced and Advanced levels.
 */
interface WorldSpeakers {
    /**
     * Every speaker of [displayId] the player's game knows about, for the menu.
     */
    fun ofDisplay(displayId: UUID): List<LinkedSpeaker>

    /**
     * The balance between the screen and the speakers of [displayId] for a listener at [x], [y], [z].
     * [rear] says whether the rear speakers play too. [rangeGain] turns a distance into the display's audio
     * range gain, from 0 to 1.
     */
    fun mix(
        displayId: UUID, x: Double, y: Double, z: Double, rear: Boolean, rangeGain: (Double) -> Double,
    ): SpeakerBalance

    /**
     * Whether the server the player is on has the add-on too. Without it, displays there can't have speakers.
     */
    val isOnServer: Boolean

    /**
     * The chat command that makes a speaker at [place], or `null` when the server doesn't offer it to this player.
     */
    fun createCommand(place: SpeakerPlace): String?

    /**
     * Asks the server to remove the speaker with [speakerId]. The server checks whether the player may.
     */
    fun remove(speakerId: UUID)

    companion object {
        /**
         * The installed add-on, or `null`.
         */
        @Volatile
        var current: WorldSpeakers? = null
    }
}

/**
 * The places around a display a speaker can have, seen by someone facing the screen. The order is the
 * number in [com.dreamdisplays.core.protocol.common.packets.AdminSpeaker.place].
 */
enum class SpeakerPlace(val isRear: Boolean) {
    FRONT_LEFT(false),
    FRONT_RIGHT(false),
    REAR_LEFT(true),
    REAR_RIGHT(true),
}

/**
 * A speaker of a display and its lowest block.
 */
class LinkedSpeaker(val id: UUID, val place: SpeakerPlace, val x: Int, val y: Int, val z: Int)

/**
 * How a screen and its speakers share the sound for one listener.
 */
class SpeakerBalance(
    val screenGain: Float,
    val screenMono: Float,
    val speakers: List<PlacedSpeaker>,
) {
    /**
     * The same speakers, but with the screen as a true center speaker: it keeps its full loudness and plays
     * [screenLeft] and [screenRight] instead of both sides blended together.
     */
    fun allAround() = SpeakerBalance(1f, 0f, speakers)

    /**
     * How much of the left sound the screen still plays itself. It fades out on the way to a front speaker that plays
     * it, and stays when there is none in range, so nothing gets lost.
     */
    val screenLeft: Float get() = 1f - loudest(SpeakerChannel.LEFT)

    /**
     * The same for the right sound.
     */
    val screenRight: Float get() = 1f - loudest(SpeakerChannel.RIGHT)

    private fun loudest(channel: SpeakerChannel): Float =
        speakers.filter { it.channel == channel || it.channel == SpeakerChannel.BOTH }.maxOfOrNull { it.gain } ?: 0f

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
    val blocks: SoundBox,
) {
    fun distanceTo(x: Double, y: Double, z: Double): Double {
        val dx = this.x - x
        val dy = this.y - y
        val dz = this.z - z
        return sqrt(dx * dx + dy * dy + dz * dz)
    }
}
