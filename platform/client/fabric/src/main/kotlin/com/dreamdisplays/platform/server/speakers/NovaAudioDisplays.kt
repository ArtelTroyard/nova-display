// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.server.speakers

import com.dreamdisplays.platform.server.VanillaServerState
import com.dreamdisplays.platform.server.VanillaSurfaces
import com.dreamdisplays.platform.server.baseMaterialId
import com.dreamdisplays.platform.server.datatypes.display.DisplayData
import com.dreamdisplays.platform.server.datatypes.display.VanillaDisplayData
import com.dreamdisplays.platform.server.managers.DisplayManager
import com.dreamdisplays.platform.server.utils.VanillaPermissions
import com.dreamdisplays.platform.server.utils.net.VanillaDisplayActions
import io.github.arteltroyard.novaaudio.api.BlockBox
import io.github.arteltroyard.novaaudio.api.DisplayInfo
import io.github.arteltroyard.novaaudio.api.DisplayProvider
import io.github.arteltroyard.novaaudio.api.NovaAudio
import io.github.arteltroyard.novaaudio.api.SpeakerSide
import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerPlayer
import org.slf4j.LoggerFactory
import java.util.*

/**
 * Tells Nova Audio about the displays on this server. Only load this class when the mod `novaaudio`
 * is installed: its API isn't part of Nova Display.
 */
internal object NovaAudioDisplays : DisplayProvider, ServerSpeakers {
    private val logger = LoggerFactory.getLogger(javaClass)

    /**
     * Whether the installed Nova Audio asks for the owner of a display. Version 1.0.0-beta.1 doesn't.
     */
    private val tellsOwner = DisplayInfo::class.java.constructors.any { it.parameterCount == 5 && it.parameterTypes[4] == UUID::class.java }

    /**
     * Whether the installed Nova Audio has `/audio unlink`. It came in the same version as the rear speakers.
     */
    private val hasUnlink = SpeakerSide.values().any { it.name == "REAR_LEFT" }

    /**
     * Connects for as long as the game runs.
     */
    fun connect() {
        NovaAudio.connectDisplays(this)
        ServerSpeakers.current = this
        DisplayManager.onRemoved = { NovaAudio.displayRemoved(it) }
        logger.info("Connected to Nova Audio.")
    }

    override fun byId(id: UUID): DisplayInfo? = info(DisplayManager.getDisplayData(id))

    override fun all(): List<DisplayInfo> = DisplayManager.getDisplays().mapNotNull(::info)

    override fun byToken(token: String): DisplayInfo? = info(DisplayManager.resolveByIdOrPrefix(token))

    override fun atBlock(world: String, x: Int, y: Int, z: Int): DisplayInfo? =
        info(DisplayManager.isContains(world, BlockPos(x, y, z)))

    override fun mayEditAudio(playerId: UUID, displayId: UUID): Boolean {
        val player = player(playerId) ?: return false
        val display = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData ?: return false
        return !VanillaDisplayActions.isLockedOut(player) && VanillaDisplayActions.mayChangeAudioRange(player, display)
    }

    override fun isStaff(playerId: UUID): Boolean = player(playerId)?.let(VanillaDisplayActions::isAdmin) == true

    override fun mayUseRemote(playerId: UUID): Boolean {
        val player = player(playerId) ?: return false
        return VanillaPermissions.has(player, VanillaServerState.config.permissions.remote, VanillaPermissions.Fallback.OP)
    }

    override fun isDisplayMaterial(blockId: String): Boolean =
        VanillaSurfaces.of(VanillaServerState.config.settings.baseMaterialId).accepts(blockId)

    override fun ofDisplay(displayId: UUID): List<ServerSpeaker> =
        if (!NovaAudio.isAvailable) [] else NovaAudio.speakers.ofDisplay(displayId).map {
            ServerSpeaker(placeOf(it.side), it.box.minX, it.box.minY, it.box.minZ, it.ownerId)
        }

    override fun removeCommand(displayId: UUID): String? = if (hasUnlink) "/audio unlink $displayId" else null

    private fun placeOf(side: SpeakerSide): Int = when (side.name) {
        "LEFT" -> 0
        "RIGHT" -> 1
        "REAR_LEFT" -> 2
        else -> 3
    }

    private fun player(id: UUID): ServerPlayer? = VanillaServerState.server?.playerList?.getPlayer(id)

    private fun info(display: DisplayData?): DisplayInfo? = (display as? VanillaDisplayData)?.let {
        val box = BlockBox(it.worldKey, it.minX, it.minY, it.minZ, it.maxX, it.maxY, it.maxZ)
        val linked = it.linkedTo != null
        if (tellsOwner) DisplayInfo(it.id, it.name, box, linked, it.ownerId) else DisplayInfo(it.id, it.name, box, linked)
    }
}
