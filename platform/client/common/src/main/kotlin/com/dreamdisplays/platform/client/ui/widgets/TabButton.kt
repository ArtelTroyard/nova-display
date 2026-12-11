// Nova Display: written for the 2.0 rework by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.client.ui.widgets

import com.dreamdisplays.platform.client.compat.minecraft.text.emptyText
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.drawText
import com.dreamdisplays.platform.client.ui.kit.UiTheme
import com.dreamdisplays.platform.client.ui.kit.UiWidget
//? if >=1.21.11 {
import com.mojang.blaze3d.platform.cursor.CursorTypes
import net.minecraft.client.input.MouseButtonEvent
//?}
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import net.minecraft.network.chat.Component

/**
 * One tab of the display menu's tab strip: its label, an accent underline while [selected], and a
 * small gold dot while [marked] (used to show that a settings search matches rows on a tab other
 * than the one open). Follows the same version-gated click pattern as [ToggleSwitch].
 */
class TabButton(
    private val label: () -> Component,
    private val selected: () -> Boolean,
    private val marked: () -> Boolean,
    private val onSelect: () -> Unit,
) : UiWidget(emptyText()) {

    /** The width this tab needs for its label, the dot and padding. */
    fun preferredWidth(f: Font): Int = f.width(label()) + PAD_X * 2 + DOT_SPACE

    override fun handlesWholeWidgetCursor(): Boolean = false

    //? if >=1.21.11 {
    override fun onClick(event: MouseButtonEvent, doubleClick: Boolean) {
        if (selected()) return
        onSelect()
        playDownSound(Minecraft.getInstance().soundManager)
    }
    //?} else
    /*override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (!isValidClickButton(button) || !clicked(mouseX, mouseY)) return false
        if (!selected()) {
            onSelect()
            playDownSound(Minecraft.getInstance().soundManager)
        }
        return true
    }*/

    override fun draw(g: GuiGraphicsCompat, mouseX: Int, mouseY: Int, partialTick: Float) {
        if (width <= 0 || height <= 0) return
        val f = Minecraft.getInstance().font
        val isSelected = selected()
        if (isSelected) {
            g.fill(x, y, x + width, y + height, UiTheme.ACTIVE_ROW_FILL)
            g.fill(x, y + height - 2, x + width, y + height, UiTheme.ACCENT)
        } else if (isHovered && active) {
            g.fill(x, y, x + width, y + height, UiTheme.HOVER_FILL)
        }
        val text = label()
        val color = if (isSelected) UiTheme.TEXT_PRIMARY else UiTheme.TEXT_SECONDARY
        val textX = x + PAD_X
        val textY = y + (height - f.lineHeight) / 2 + 1
        g.drawText(f, text, textX, textY, color, false)
        if (marked() && !isSelected) {
            val dotX = textX + f.width(text) + 3
            val dotY = y + height / 2 - 1
            g.fill(dotX, dotY, dotX + 3, dotY + 3, UiTheme.ACCENT_UPDATE)
        }
        //? if >=1.21.11 {
        if (isHovered) g.requestCursor(if (active) CursorTypes.POINTING_HAND else CursorTypes.NOT_ALLOWED)
        //?}
    }

    private companion object {
        const val PAD_X = 8
        const val DOT_SPACE = 6
    }
}
