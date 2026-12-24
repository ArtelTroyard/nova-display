// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.server.commands.subcommands

import com.dreamdisplays.api.playback.model.PlaybackMode
import com.dreamdisplays.core.server.utils.ServerMessage
import com.dreamdisplays.platform.client.compat.minecraft.text.literalText
import com.dreamdisplays.platform.server.ModLoaderOnly
import com.dreamdisplays.platform.server.PaperServer
import com.dreamdisplays.platform.server.datatypes.display.DisplayData
import com.dreamdisplays.platform.server.datatypes.display.PaperDisplayData
import com.dreamdisplays.platform.server.datatypes.display.VanillaDisplayData
import com.dreamdisplays.platform.server.playback.PlaybackContexts
import com.dreamdisplays.platform.server.utils.net.DisplayActions
import com.dreamdisplays.platform.server.utils.net.VanillaDisplayActions
import com.dreamdisplays.platform.server.utils.sendTo
import com.mojang.brigadier.context.CommandContext
import io.github.arnodoelinger.platformweaver.PaperOnly
import net.minecraft.commands.CommandSourceStack
import net.minecraft.server.level.ServerPlayer
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player

/**
 * Handles `/display play` and `/display pause`: the menu's play / pause button for the display the
 * player is looking at (or a remote id). Both displays of a Sync Group follow.
 */
@PaperOnly
class PauseCommand(private val paused: Boolean) : SubCommand {
    override val name = if (paused) "pause" else "play"
    override val permission = PaperServer.config.permissions.video
    override val playerOnly = true

    override fun execute(sender: CommandSender, args: Array<String?>) {
        val player = (sender as? Player) ?: return
        val data = resolvePaperDisplayTarget(sender, player, args.getOrNull(0) ?: "this") as? PaperDisplayData ?: return
        reply(data, DisplayActions.setPaused(player, data, paused), paused).sendTo(player)
    }
}

/**
 * Shared `Fabric` / `NeoForge` implementation of `/display play` and `/display pause`.
 */
@ModLoaderOnly
object VanillaPauseCommand {
    fun execute(ctx: CommandContext<CommandSourceStack>, token: String, paused: Boolean): Int {
        val player = ctx.source.entity as? ServerPlayer
            ?: return ctx.source.sendFailure(literalText("Players only.")).let { 0 }
        val data = resolveVanillaDisplayTarget(player, token) as? VanillaDisplayData ?: return 0
        val done = VanillaDisplayActions.setPaused(player, data, paused)
        reply(data, done, paused).sendTo(player)
        return if (done) 1 else 0
    }
}

private fun reply(data: DisplayData, done: Boolean, paused: Boolean): ServerMessage {
    val mode = PlaybackContexts.effectiveMode(data)
    return when {
        done -> if (paused) ServerMessage.SETTED_PAUSED else ServerMessage.SETTED_PLAYING
        // Nobody can pause these with a command, whatever their rights.
        mode == PlaybackMode.BROADCAST || mode == PlaybackMode.WATCH_PARTY -> ServerMessage.PLAYBACK_NOT_CONTROLLABLE
        else -> ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION
    }
}
