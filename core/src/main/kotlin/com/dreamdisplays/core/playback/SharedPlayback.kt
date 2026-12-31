package com.dreamdisplays.core.playback

import com.dreamdisplays.api.playback.model.PlaybackMode
import java.util.UUID

/**
 * Sync Groups (#77): when two linked displays can run on one player, and which of them owns it.
 *
 * The owner decodes, plays the sound and follows the server's clock; the other display draws the
 * owner's picture. Anything that isn't sure to look the same on both keeps two players, as before.
 */
object SharedPlayback {
    /** What the rules need to know about one display. */
    data class Side(
        val id: UUID,
        val linkedTo: UUID?,
        val url: String,
        val mode: PlaybackMode,
        val width: Int,
        val height: Int,
        val qualityCap: Int = 0,
        val powered: Boolean = true,
        val inWatchParty: Boolean = false,
        val virtual: Boolean = false,
    )

    /** One display of a pair as a place the shared sound can come from. */
    data class Voice(val distance: Double, val silent: Boolean, val poppedOut: Boolean)

    /** How much nearer the other display must be before the sound moves to it. */
    const val VOICE_HYSTERESIS_BLOCKS = 1.5

    /**
     * `true` when [a] and [b] are linked with each other and show the same picture at the same time.
     *
     * `LOCAL` displays are left out, because every viewer pauses and seeks each of them separately.
     * The proportions must match exactly: the picture is fitted to the display when it is decoded.
     * The language isn't compared: a viewer may have picked one on a single display of the pair, and the
     * pair then plays the one its owner uses.
     */
    fun canShare(a: Side, b: Side): Boolean =
        a.id != b.id && a.linkedTo == b.id && b.linkedTo == a.id &&
            a.url.isNotEmpty() && a.url == b.url &&
            a.mode == b.mode && (a.mode == PlaybackMode.SYNCED || a.mode == PlaybackMode.BROADCAST) &&
            a.powered && b.powered && !a.inWatchParty && !b.inWatchParty && !a.virtual && !b.virtual &&
            a.qualityCap == b.qualityCap &&
            a.width.toLong() * b.height == b.width.toLong() * a.height

    /**
     * Which of two running players survives when a pair starts to share: the one already showing its
     * video, else the lower id, so the choice doesn't depend on who asks.
     */
    fun firstOwns(first: UUID, firstStarted: Boolean, second: UUID, secondStarted: Boolean): Boolean =
        if (firstStarted != secondStarted) firstStarted else first < second

    /**
     * Where the shared sound comes from: `true` for [other], `false` for [current].
     *
     * A display that is popped out wins, then one that isn't silent, then the nearer one. The current
     * one keeps the sound until the other is clearly nearer, so it doesn't jump between the two.
     */
    fun movesVoice(current: Voice, other: Voice): Boolean = when {
        current.poppedOut != other.poppedOut -> other.poppedOut
        current.silent != other.silent -> current.silent
        else -> other.distance + VOICE_HYSTERESIS_BLOCKS < current.distance
    }
}
