// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.client.runtime

import com.dreamdisplays.media.runtime.download.SourceLoader
import com.dreamdisplays.media.runtime.download.SupportFiles
import com.dreamdisplays.platform.client.compat.minecraft.client.ChatCompat
import com.dreamdisplays.platform.client.compat.minecraft.text.literalText
import com.dreamdisplays.platform.client.lifecycle.ClientSystem
import com.dreamdisplays.platform.client.lifecycle.Stage
import com.dreamdisplays.platform.client.ui.ClientMessage
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft

/**
 * Tells the player in yellow, once per game start, which support files are out of date because they couldn't be
 * updated. Yellow matches the server's message about its language files; red is for a new mod version.
 */
object SupportFilesWarning : ClientSystem("support-files", Stage.BACKGROUND) {
    private const val QUIET_TICKS = 100

    private val told = mutableSetOf<String>()
    private var quietTicks = 0

    override fun onTick(minecraft: Minecraft) {
        // Waits until the join messages are through and no download is running, which may still fix it.
        if (minecraft.player == null || SourceLoader.isInstalling) {
            quietTicks = 0
            return
        }
        if (quietTicks < QUIET_TICKS) {
            quietTicks++
            return
        }
        val outdated = SupportFiles.outdated
        if (told.containsAll(outdated)) return
        told += outdated
        ChatCompat.systemMessage(
            minecraft,
            literalText("N |").withStyle(ChatFormatting.GRAY)
                .append(literalText(" ").withStyle(ChatFormatting.YELLOW))
                .append(
                    ClientMessage.MESSAGE_OUTDATED_FILES.component(outdated.joinToString())
                        .withStyle(ChatFormatting.YELLOW)
                ),
        )
    }
}
