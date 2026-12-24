// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
@file:OptIn(Experimental::class)

package com.dreamdisplays.platform.client.speakers

import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.media.audio.SpeakerChannel
import com.dreamdisplays.platform.client.acoustics.PlacedSpeaker
import com.dreamdisplays.platform.client.acoustics.SpeakerBalance
import com.dreamdisplays.platform.client.acoustics.WorldSpeakers
import io.github.arteltroyard.novaaudio.api.NovaAudioClient
import io.github.arteltroyard.novaaudio.api.SpeakerLevel
import org.slf4j.LoggerFactory
import java.util.*
import io.github.arteltroyard.novaaudio.api.SpeakerChannel as NovaChannel

/**
 * Reads the speakers of Nova Audio in the player's game. Only load this class when the mod
 * `novaaudio` is installed: its API isn't part of Nova Display.
 */
internal object NovaAudioSpeakers : WorldSpeakers {
    private val logger = LoggerFactory.getLogger(javaClass)

    /**
     * Makes the Enhanced level of 3D audio available.
     */
    fun install() {
        WorldSpeakers.current = this
        logger.info("Nova Audio found: 3D audio can play on its speakers.")
    }

    override fun hasSpeakers(displayId: UUID): Boolean =
        orWithout(false) { NovaAudioClient.soundPoints(displayId).isNotEmpty() }

    override fun mix(
        displayId: UUID, x: Double, y: Double, z: Double, rangeGain: (Double) -> Double,
    ): SpeakerBalance = orWithout(SpeakerBalance.SCREEN_ONLY) {
        val mix = NovaAudioClient.mix(displayId, x, y, z) { distance -> rangeGain(distance) }
        if (mix.speakers.isEmpty()) SpeakerBalance.SCREEN_ONLY
        else SpeakerBalance(mix.screenGain.toFloat(), mix.screenMono.toFloat(), mix.speakers.map(::placed))
    }

    private fun placed(level: SpeakerLevel): PlacedSpeaker {
        val point = level.point
        val box = point.box
        return PlacedSpeaker(
            point.speakerId, channelOf(point.channel), level.gain.toFloat(), point.x, point.y, point.z,
            box.minX..box.maxX, box.minY..box.maxY, box.minZ..box.maxZ,
        )
    }

    private fun channelOf(channel: NovaChannel): SpeakerChannel = when (channel) {
        NovaChannel.LEFT -> SpeakerChannel.LEFT
        NovaChannel.RIGHT -> SpeakerChannel.RIGHT
        else -> SpeakerChannel.BOTH
    }

    /**
     * Nova Audio's API can still change. With a version that doesn't fit, displays go back to their
     * normal sound and the log says why, instead of the game crashing.
     */
    private inline fun <T> orWithout(fallback: T, read: () -> T): T = try {
        read()
    } catch (e: LinkageError) {
        WorldSpeakers.current = null
        logger.error("This version of Nova Audio doesn't work with this Nova Display, so its speakers stay silent. Update both mods.", e)
        fallback
    }
}
