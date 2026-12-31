// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
@file:OptIn(Experimental::class)

package com.dreamdisplays.platform.client.speakers

import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.media.audio.SpeakerChannel
import com.dreamdisplays.core.audio.SoundBox
import com.dreamdisplays.core.audio.SoundVector
import com.dreamdisplays.platform.client.acoustics.LinkedSpeaker
import com.dreamdisplays.platform.client.acoustics.PlacedSpeaker
import com.dreamdisplays.platform.client.acoustics.SpeakerBalance
import com.dreamdisplays.platform.client.acoustics.SpeakerPlace
import com.dreamdisplays.platform.client.acoustics.WorldSpeakers
import com.mojang.brigadier.tree.CommandNode
import io.github.arteltroyard.novaaudio.api.NovaAudioClient
import io.github.arteltroyard.novaaudio.api.SoundPoint
import io.github.arteltroyard.novaaudio.api.SpeakerLayout
import io.github.arteltroyard.novaaudio.api.SpeakerLevel
import io.github.arteltroyard.novaaudio.api.SpeakerSide
import net.minecraft.client.Minecraft
import org.slf4j.LoggerFactory
import java.util.*
import io.github.arteltroyard.novaaudio.api.SpeakerChannel as NovaChannel

/**
 * Reads the speakers of Nova Audio in the player's game. Only load this class when the mod
 * `novaaudio` is installed: its API isn't part of Nova Display.
 */
object NovaAudioSpeakers : WorldSpeakers {
    private val logger = LoggerFactory.getLogger(javaClass)

    /**
     * Whether the installed Nova Audio has rear speakers. Version 1.0.0-beta.1 doesn't.
     */
    private val knowsRear = runCatching { SpeakerSide.valueOf("REAR_LEFT") }.isSuccess

    /**
     * Makes the Enhanced and Advanced levels of 3D audio available.
     */
    fun install() {
        WorldSpeakers.current = this
        logger.info("Nova Audio found: 3D audio can play on its speakers.")
    }

    override fun ofDisplay(displayId: UUID): List<LinkedSpeaker> = orWithout([]) {
        NovaAudioClient.soundPoints(displayId).map { LinkedSpeaker(it.speakerId, placeOf(it), it.box.minX, it.box.minY, it.box.minZ) }
    }

    override fun mix(
        displayId: UUID, x: Double, y: Double, z: Double, rear: Boolean, rangeGain: (Double) -> Double,
    ): SpeakerBalance = orWithout(SpeakerBalance.SCREEN_ONLY) {
        val mix = if (rear && knowsRear) {
            NovaAudioClient.mix(displayId, x, y, z, SpeakerLayout.SURROUND) { distance -> rangeGain(distance) }
        } else {
            NovaAudioClient.mix(displayId, x, y, z) { distance -> rangeGain(distance) }
        }
        if (mix.speakers.isEmpty()) SpeakerBalance.SCREEN_ONLY
        else SpeakerBalance(mix.screenGain.toFloat(), mix.screenMono.toFloat(), mix.speakers.map(::placed))
    }

    // The server only tells a player about the commands they may use.
    private val command: CommandNode<*>?
        get() =
            //? if >=26.4 {
            Minecraft.getInstance().connection?.let { connection ->
                connection.commandSuggestions().parse("audio", connection.suggestionsProvider).parseResults().context.nodes.firstOrNull()?.node
            }
            //?} else
            /*Minecraft.getInstance().connection?.commands?.root?.getChild("audio")*/

    override val isOnServer: Boolean get() = command != null

    override fun createCommand(place: SpeakerPlace): String? {
        val word = when (place) {
            SpeakerPlace.FRONT_LEFT -> "left"
            SpeakerPlace.FRONT_RIGHT -> "right"
            SpeakerPlace.REAR_LEFT -> "rear-left"
            SpeakerPlace.REAR_RIGHT -> "rear-right"
        }
        return if (command?.getChild("create")?.getChild(word) == null) null else "/audio create $word"
    }

    override fun remove(speakerId: UUID) {
        //? if >=1.19.4 {
        Minecraft.getInstance().connection?.sendCommand("audio delete $speakerId")
        //?} else
        /*Minecraft.getInstance().player?.chat("/audio delete $speakerId")*/
    }

    private fun placed(level: SpeakerLevel): PlacedSpeaker {
        val point = level.point
        val box = point.box
        return PlacedSpeaker(
            point.speakerId, channelOf(point.channel), level.gain.toFloat(), point.x, point.y, point.z,
            SoundBox(
                SoundVector(box.minX.toDouble(), box.minY.toDouble(), box.minZ.toDouble()),
                SoundVector(box.maxX + 1.0, box.maxY + 1.0, box.maxZ + 1.0),
            ),
        )
    }

    // By name, because the rear ones don't exist in 1.0.0-beta.1.
    private fun channelOf(channel: NovaChannel): SpeakerChannel =
        SpeakerChannel.entries.firstOrNull { it.name == channel.name } ?: SpeakerChannel.BOTH

    private fun placeOf(point: SoundPoint): SpeakerPlace = when (if (knowsRear) point.side.name else point.channel.name) {
        "RIGHT" -> SpeakerPlace.FRONT_RIGHT
        "REAR_LEFT" -> SpeakerPlace.REAR_LEFT
        "REAR_RIGHT" -> SpeakerPlace.REAR_RIGHT
        else -> SpeakerPlace.FRONT_LEFT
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
