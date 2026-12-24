// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.server.commands.subcommands

//? if <1.19 {
import com.dreamdisplays.platform.server.utils.sendSystemMessage
//?}
import com.dreamdisplays.core.server.managers.ChangeLockout
import com.dreamdisplays.platform.client.compat.minecraft.text.literalText
import com.dreamdisplays.platform.server.ModLoaderOnly
import com.dreamdisplays.platform.server.PaperServer
import com.dreamdisplays.core.server.utils.ServerMessage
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
 * Handles the `/display admin` command: sends the requesting operator the full server-wide
 * display listing and opens their Admin screen. Gated to
 * [com.dreamdisplays.core.server.config.ServerConfigModel.PermissionsSection.deleteOthers] -- the
 * same "staff" node that already gates every other cross-player moderation action (delete
 * others' displays, bypass the lock, etc.) -- rather than a new permission node of its own.
 *
 * `/display admin lockout [on|off]` shows or sets the server-wide lockout (#12), also from the console.
 */
@PaperOnly
class AdminCommand : SubCommand {
    override val name = "admin"
    override val permission = PaperServer.config.permissions.deleteOthers

    override fun execute(sender: CommandSender, args: Array<String?>) {
        if (args.getOrNull(0) == "lockout") {
            args.getOrNull(1)?.let { ChangeLockout.set(it == "on", sender.name) }
            lockoutState().sendTo(sender)
            return
        }
        // Opens without any displays too: the lockout switch is still useful then.
        val player = sender as? Player ?: return ServerMessage.COMMAND_PLAYERS_ONLY.sendTo(sender)
        DisplayActions.sendAdminList(player)
    }
}

/**
 * Shared `Fabric` / `NeoForge` implementation of the `/display admin` command.
 */
@ModLoaderOnly
object VanillaAdminCommand {
    /**
     * Sends the requesting operator the full server-wide display listing and opens their Admin screen.
     */
    fun execute(ctx: CommandContext<CommandSourceStack>): Int {
        val player = ctx.source.entity as? ServerPlayer
            ?: return ctx.source.sendFailure(literalText("Players only.")).let { 0 }

        VanillaDisplayActions.sendAdminList(player)
        return 1
    }

    /**
     * Turns the server-wide lockout [on] or off, or only shows its state when [on] is `null`.
     */
    fun lockout(ctx: CommandContext<CommandSourceStack>, on: Boolean?): Int {
        on?.let { ChangeLockout.set(it, ctx.source.textName) }
        val player = ctx.source.entity as? ServerPlayer
        if (player != null) {
            lockoutState().sendTo(player)
        } else {
            ctx.source.sendSystemMessage(
                literalText("The display change lockout is ${if (ChangeLockout.enabled) "on" else "off"}.")
            )
        }
        return 1
    }
}

private fun lockoutState(): ServerMessage =
    if (ChangeLockout.enabled) ServerMessage.LOCKOUT_ON else ServerMessage.LOCKOUT_OFF
