// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.client.ui.widgets

import com.dreamdisplays.core.ui.UiRect
import com.dreamdisplays.platform.client.compat.minecraft.text.emptyText
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.drawText
import com.dreamdisplays.platform.client.ui.kit.UiTheme
import com.dreamdisplays.platform.client.ui.kit.UiWidget
import com.dreamdisplays.platform.client.ui.kit.drawOutline
//? if >=1.21.11 {
import com.mojang.blaze3d.platform.cursor.CursorTypes
import net.minecraft.client.input.MouseButtonEvent
//?}
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.network.chat.Component

/**
 * A small text-labeled button -- unlike [IconButton], which always draws a centered icon, this
 * is for actions that read better as words, such as the Admin screen's "Enable all".
 * Follows the exact same version-gated click pattern as [IconButton] / [ToggleSwitch].
 */
class TextButton(
    private val label: Component,
    private val onPress: () -> Unit,
) : UiWidget(emptyText()) {
    fun labelWidth(f: Font): Int = f.width(label) + 16

    override fun handlesWholeWidgetCursor(): Boolean = false

    //? if >=1.21.11 {
    override fun onClick(event: MouseButtonEvent, doubleClick: Boolean) {
        onPress()
        playDownSound(Minecraft.getInstance().soundManager)
    }
    //?} else
    /*override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (!isValidClickButton(button) || !clicked(mouseX, mouseY)) return false
        onPress()
        playDownSound(Minecraft.getInstance().soundManager)
        return true
    }*/

    override fun draw(g: GuiGraphicsCompat, mouseX: Int, mouseY: Int, partialTick: Float) {
        if (width <= 0 || height <= 0) return
        val f = Minecraft.getInstance().font
        val bg = if (isHovered) UiTheme.CARD_BG_HOVER else UiTheme.CARD_BG
        g.fill(x, y, x + width, y + height, bg)
        g.drawOutline(UiRect(x, y, width, height), UiTheme.PANEL_BORDER)
        g.drawText(f, label, x + (width - f.width(label)) / 2, y + (height - f.lineHeight) / 2, UiTheme.TEXT_PRIMARY, false)
        //? if >=1.21.11 {
        if (isHovered) g.requestCursor(if (active) CursorTypes.POINTING_HAND else CursorTypes.NOT_ALLOWED)
        //?}
    }
}
