// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.server.speakers

import com.dreamdisplays.platform.server.PaperServer
import com.dreamdisplays.platform.server.PaperSurfaces
import com.dreamdisplays.platform.server.baseMaterial
import com.dreamdisplays.platform.server.datatypes.display.DisplayData
import com.dreamdisplays.platform.server.datatypes.display.PaperDisplayData
import com.dreamdisplays.platform.server.managers.DisplayManager
import com.dreamdisplays.platform.server.utils.net.DisplayActions
import io.github.arnodoelinger.platformweaver.PaperOnly
import io.github.arteltroyard.novaaudio.api.BlockBox
import io.github.arteltroyard.novaaudio.api.DisplayInfo
import io.github.arteltroyard.novaaudio.api.DisplayProvider
import io.github.arteltroyard.novaaudio.api.NovaAudio
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.NamespacedKey
import org.bukkit.entity.Player
import org.slf4j.LoggerFactory
import java.util.*

/**
 * [NovaAudioDisplays] for `Paper`. Only load this class when the plugin `NovaAudio` is installed: its API
 * isn't part of Nova Display.
 */
@PaperOnly
internal object PaperNovaAudioDisplays : DisplayProvider, ServerSpeakers {
    private val logger = LoggerFactory.getLogger(javaClass)

    /**
     * Connects for as long as the server runs.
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

    override fun atBlock(world: String, x: Int, y: Int, z: Int): DisplayInfo? {
        val bukkitWorld = NamespacedKey.fromString(world)?.let(Bukkit::getWorld) ?: return null
        // The middle of the block, so a block next to the display never counts as part of it.
        return info(DisplayManager.isContains(Location(bukkitWorld, x + 0.5, y + 0.5, z + 0.5)))
    }

    override fun mayEditAudio(playerId: UUID, displayId: UUID): Boolean {
        val player = player(playerId) ?: return false
        val display = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return false
        return !DisplayActions.isLockedOut(player) && DisplayActions.mayChangeAudioRange(player, display)
    }

    override fun isStaff(playerId: UUID): Boolean = player(playerId)?.let(DisplayActions::isAdmin) == true

    override fun mayUseRemote(playerId: UUID): Boolean =
        player(playerId)?.hasPermission(PaperServer.config.permissions.remote) == true

    override fun isDisplayMaterial(blockId: String): Boolean =
        PaperSurfaces.of(PaperServer.config.settings.baseMaterial).accepts(blockId)

    override fun ofDisplay(displayId: UUID): List<ServerSpeaker> = speakersOf(displayId)

    override fun removeCommand(displayId: UUID): String = "/audio unlink $displayId"

    private fun player(id: UUID): Player? = Bukkit.getPlayer(id)

    private fun info(display: DisplayData?): DisplayInfo? = (display as? PaperDisplayData)?.let {
        val world = it.pos1.world ?: return null
        val box = it.box
        DisplayInfo(
            it.id, it.name,
            BlockBox(
                world.key.toString(), box.minX.toInt(), box.minY.toInt(), box.minZ.toInt(),
                box.maxX.toInt() - 1, box.maxY.toInt() - 1, box.maxZ.toInt() - 1,
            ),
            it.linkedTo != null, it.ownerId,
        )
    }
}
