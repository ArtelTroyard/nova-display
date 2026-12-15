// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.client.ui.widgets

import com.dreamdisplays.platform.client.compat.minecraft.text.emptyText
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.kit.UiTheme
import com.dreamdisplays.platform.client.ui.kit.UiWidget
//? if >=1.21.11 {
import com.mojang.blaze3d.platform.cursor.CursorTypes
import net.minecraft.client.input.MouseButtonEvent
//?}
import net.minecraft.client.Minecraft

/**
 * A small track-and-knob on/off switch, hand-drawn with flat fills (track + a sliding knob)
 * instead of a texture: unlike [IconButton]'s icon-swap pattern -- which Loop uses, since a
 * matching two-state icon pair (`loop` / `loop_off`) already exists -- no icon asset exists for a
 * generic boolean toggle, so this widget draws its own.
 */
class ToggleSwitch(
    private val value: () -> Boolean,
    private val onToggle: (Boolean) -> Unit,
) : UiWidget(emptyText()) {

    override fun handlesWholeWidgetCursor(): Boolean = false

    //? if >=1.21.11 {
    override fun onClick(event: MouseButtonEvent, doubleClick: Boolean) {
        onToggle(!value())
        playDownSound(Minecraft.getInstance().soundManager)
    }
    //?} else
    /*override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (!isValidClickButton(button) || !clicked(mouseX, mouseY)) return false
        onToggle(!value())
        playDownSound(Minecraft.getInstance().soundManager)
        return true
    }*/

    override fun draw(g: GuiGraphicsCompat, mouseX: Int, mouseY: Int, partialTick: Float) {
        if (width <= 0 || height <= 0) return
        val on = value()
        // A pill-shaped track about twice as wide as it is tall, centered in the widget's slot, with
        // a round-cornered knob: a square slot used to fill almost entirely with the knob, so the
        // switch read as a blank white box (#123).
        val trackH = (height - 6).coerceIn(8, 12)
        val trackW = (trackH * 2 + 2).coerceAtMost(width)
        // Centered in a narrow slot (Admin columns); right-aligned in a wide one (setting cards).
        val tx = if (width <= trackW * 2) x + (width - trackW) / 2 else x + width - trackW
        val ty = y + (height - trackH) / 2
        val trackColor = when {
            !active -> UiTheme.SWITCH_TRACK_DISABLED
            on -> UiTheme.ACCENT
            else -> UiTheme.SWITCH_TRACK_OFF
        }
        roundedFill(g, tx, ty, trackW, trackH, trackColor)
        if (!on) roundedOutline(g, tx, ty, trackW, trackH, UiTheme.PANEL_BORDER_DIM)
        if (isHovered && active) roundedOutline(g, tx, ty, trackW, trackH, UiTheme.CARD_BORDER_HOVER)

        val knob = trackH - 4
        val knobX = if (on) tx + trackW - 2 - knob else tx + 2
        val knobColor = if (on) UiTheme.TEXT_PRIMARY else UiTheme.SWITCH_KNOB_OFF
        roundedFill(g, knobX, ty + 2, knob, knob, knobColor)

        //? if >=1.21.11 {
        if (isHovered) {
            g.requestCursor(if (active) CursorTypes.POINTING_HAND else CursorTypes.NOT_ALLOWED)
        }
        //?}
    }

    /** A filled rectangle with its four corner pixels cut, which reads as rounded at GUI scale. */
    private fun roundedFill(g: GuiGraphicsCompat, x: Int, y: Int, w: Int, h: Int, color: Int) {
        if (w < 3 || h < 3) {
            g.fill(x, y, x + w, y + h, color)
            return
        }
        g.fill(x + 1, y, x + w - 1, y + 1, color)
        g.fill(x, y + 1, x + w, y + h - 1, color)
        g.fill(x + 1, y + h - 1, x + w - 1, y + h, color)
    }

    /** A 1 px outline matching [roundedFill]'s shape. */
    private fun roundedOutline(g: GuiGraphicsCompat, x: Int, y: Int, w: Int, h: Int, color: Int) {
        g.fill(x + 1, y, x + w - 1, y + 1, color)
        g.fill(x + 1, y + h - 1, x + w - 1, y + h, color)
        g.fill(x, y + 1, x + 1, y + h - 1, color)
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, color)
    }
}
