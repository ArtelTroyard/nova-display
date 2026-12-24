package com.dreamdisplays.platform.client.ui.widgets

import com.dreamdisplays.platform.client.compat.minecraft.text.translatableText
import com.dreamdisplays.platform.client.compat.minecraft.text.emptyText
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.drawText
import com.dreamdisplays.platform.client.ui.kit.UiText
import com.dreamdisplays.platform.client.ui.kit.UiTheme
import com.dreamdisplays.platform.client.ui.kit.UiWidget
import com.dreamdisplays.platform.client.ui.kit.renderChild
//? if >=1.21.11 {
import com.mojang.blaze3d.platform.cursor.CursorTypes
//?}
//? if >=26.3 {
import com.mojang.blaze3d.platform.InputConstants
//?} else
/*import org.lwjgl.glfw.GLFW*/
//? if >=1.19.4 {
import net.minecraft.client.InputType
//?}
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.components.EditBox
import net.minecraft.client.gui.narration.NarratedElementType
import net.minecraft.client.gui.narration.NarrationElementOutput
//? if >=1.21.11 {
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
//?}
import net.minecraft.network.chat.Component
import kotlin.math.abs
import net.minecraft.network.chat.MutableComponent

/**
 * Flat horizontal slider over a fractional value in [0, 1]: a thin red track with a round knob, and the
 * [label] (the current value) in a small dark box on the right when the widget is wide enough. Drawn with
 * plain fills and text only, so it needs no texture. The label and the apply action are consumer-supplied.
 *
 * With [onTyped], clicking the value box lets the player type a whole number there instead of dragging
 * (#163). Enter or a click elsewhere applies it.
 */
class ValueSlider(
    initial: Double,
    private val label: (Double) -> Component,
    private val live: Boolean = true,
    step: Double? = null,
    private val onTyped: ((Int) -> Unit)? = null,
    private val onApply: (Double) -> Unit,
) : UiWidget(emptyText()) {

    var step: Double? = step

    private var pendingCommit: Boolean = false

    /**
     * Current fraction in [0, 1]. Settable from outside (e.g. reset buttons); does not fire [onApply].
     */
    var value: Double = initial
        set(v) {
            field = v.coerceIn(0.0, 1.0)
        }

    private var sliderFocused: Boolean = false

    /** The text field over the value box while the player types a number, else `null`. */
    private var typing: EditBox? = null

    /** True while a number is being typed, so screen-level hotkeys must stand aside. */
    val isTyping: Boolean get() = typing != null

    private fun overBox(mx: Double): Boolean = boxW() > 0 && mx >= x + width - boxW()

    /** Opens the number field when [mx] is on the value box; `false` when this click moves the knob. */
    private fun startTyping(mx: Double): Boolean {
        if (onTyped == null || !overBox(mx)) return false
        if (typing != null) return true
        typing = EditBox(Minecraft.getInstance().font, 0, 0, boxW(), height - 4, emptyText()).also {
            it.setMaxLength(MAX_DIGITS)
            it.value = label(value).string.filter(Char::isDigit)
            //? if >=1.19.4 {
            it.isFocused = true
            //?}
            //? if <1.19.4 {
            /*it.setFocus(true)*/
            //?}
        }
        return true
    }

    /** Closes the number field and applies what was typed; anything but a whole number is dropped. */
    fun finishTyping() {
        val field = typing ?: return
        typing = null
        if (active) field.value.trim().toIntOrNull()?.let { onTyped?.invoke(it) }
    }

    /** Closes the number field on a click outside the value box. */
    fun finishTypingUnlessAt(mx: Double, my: Double) {
        if (typing != null && !(isMouseOver(mx, my) && overBox(mx))) finishTyping()
    }

    override fun handlesWholeWidgetCursor(): Boolean = false

    /** Width of the value box, or 0 when the widget is too narrow for one. */
    private fun boxW(): Int = if (width >= BOX_MIN_WIDGET_W) BOX_W else 0

    /** Left and right x of the track the knob's center travels along. */
    private fun trackStart(): Int = x + KNOB / 2 + 1
    private fun trackEnd(): Int {
        val box = boxW()
        return (if (box > 0) x + width - box - 6 else x + width) - KNOB / 2 - 1
    }

    override fun createNarrationMessage(): MutableComponent =
        translatableText("gui.narrate.slider", label(value))

    //? if >=1.19.3 {
    override fun updateWidgetNarration(builder: NarrationElementOutput) {
    //?} else
    /*override fun updateNarration(builder: NarrationElementOutput) {*/
        builder.add(NarratedElementType.TITLE, createNarrationMessage())
        if (active) {
            builder.add(
                NarratedElementType.USAGE,
                translatableText(if (isFocused) "narration.slider.usage.focused" else "narration.slider.usage.hovered"),
            )
        }
    }

    override fun draw(g: GuiGraphicsCompat, mouseX: Int, mouseY: Int, partialTick: Float) {
        if (width <= 0 || height <= 0) return
        val font = Minecraft.getInstance().font
        val start = trackStart()
        val end = trackEnd().coerceAtLeast(start)
        val cy = y + height / 2
        val knobX = start + (value * (end - start)).toInt()
        val fillColor = if (active) UiTheme.ACCENT else UiTheme.SWITCH_TRACK_DISABLED
        // Thin track: red up to the knob, a muted red after it.
        g.fill(start, cy - 1, end, cy + 1, UiTheme.SLIDER_TRACK)
        g.fill(start, cy - 1, knobX, cy + 1, fillColor)
        // Round knob: a filled square with its corner pixels cut.
        val kx = knobX - KNOB / 2
        val ky = cy - KNOB / 2
        val knobColor = when {
            !active -> UiTheme.SWITCH_KNOB_OFF
            isHovered || sliderFocused -> UiTheme.TEXT_PRIMARY
            else -> KNOB_IDLE
        }
        g.fill(kx + 1, ky, kx + KNOB - 1, ky + KNOB, knobColor)
        g.fill(kx, ky + 1, kx + KNOB, ky + KNOB - 1, knobColor)

        val box = boxW()
        val field = typing
        if (box > 0 && field != null) {
            field.x = x + width - box
            field.y = y + 2
            field.width = box
            field.renderChild(g, mouseX, mouseY, partialTick)
        } else if (box > 0) {
            val bx = x + width - box
            val by = y + 2
            val bh = height - 4
            g.fill(bx, by, bx + box, by + bh, BOX_BG)
            val border = if ((isHovered || sliderFocused) && active) UiTheme.CARD_BORDER_HOVER else UiTheme.PANEL_BORDER_DIM
            g.fill(bx, by, bx + box, by + 1, border)
            g.fill(bx, by + bh - 1, bx + box, by + bh, border)
            g.fill(bx, by + 1, bx + 1, by + bh - 1, border)
            g.fill(bx + box - 1, by + 1, bx + box, by + bh - 1, border)
            val text = UiText.trim(font, label(value).string, box - 4)
            val color = if (active) UiTheme.TEXT_PRIMARY else UiTheme.TEXT_SECONDARY
            g.drawText(font, text, bx + (box - font.width(text)) / 2, by + (bh - font.lineHeight) / 2 + 1, color, false)
        } else if (active && (isHovered || sliderFocused)) {
            // Too narrow for the value box (e.g. the player's volume slider, #150): show the
            // value in a small tag above the knob while the slider is hovered or being dragged.
            val text = label(value).string
            val tw = font.width(text) + 6
            val th = font.lineHeight + 3
            val tx = (knobX - tw / 2).coerceIn(x, (x + width - tw).coerceAtLeast(x))
            val ty = y - th - 1
            g.fill(tx, ty, tx + tw, ty + th, BOX_BG)
            g.fill(tx, ty, tx + tw, ty + 1, UiTheme.CARD_BORDER_HOVER)
            g.fill(tx, ty + th - 1, tx + tw, ty + th, UiTheme.CARD_BORDER_HOVER)
            g.fill(tx, ty + 1, tx + 1, ty + th - 1, UiTheme.CARD_BORDER_HOVER)
            g.fill(tx + tw - 1, ty + 1, tx + tw, ty + th - 1, UiTheme.CARD_BORDER_HOVER)
            g.drawText(font, text, tx + 3, ty + 2, UiTheme.TEXT_PRIMARY, false)
        }
        //? if >=1.21.11 {
        if (isHovered) {
            g.requestCursor(if (active) CursorTypes.RESIZE_EW else CursorTypes.NOT_ALLOWED)
        }
        //?}
    }

    // NeoForge reroutes mouseClicked to a Neo-only 3-arg onClick that Fabric lacks, so the legacy
    // (1.21.1) branch overrides mouseClicked itself so the click-to-set fires on both platforms.
    // onDrag is unchanged across platforms.
    //? if >=1.21.11 {
    override fun onClick(event: MouseButtonEvent, doubleClick: Boolean) {
        if (startTyping(event.x())) return
        setValueFromMouse(event.x())
        playDownSound(Minecraft.getInstance().soundManager)
    }

    override fun onDrag(event: MouseButtonEvent, dragX: Double, dragY: Double) {
        super.onDrag(event, dragX, dragY)
        if (isTyping) return
        setValueFromMouse(event.x())
    }
    //?} else
    /*override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (!isValidClickButton(button) || !clicked(mouseX, mouseY)) return false
        if (startTyping(mouseX)) return true
        setValueFromMouse(mouseX)
        playDownSound(Minecraft.getInstance().soundManager)
        return true
    }

    override fun onDrag(mouseX: Double, mouseY: Double, dragX: Double, dragY: Double) {
        super.onDrag(mouseX, mouseY, dragX, dragY)
        if (isTyping) return
        setValueFromMouse(mouseX)
    }*/

    //? if >=1.21.11 {
    override fun keyPressed(event: KeyEvent): Boolean {
        val field = typing ?: return super.keyPressed(event)
        if (event.key() ==
            //? if >=26.3 {
            InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER
            //?} else
            /*GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER*/
        ) {
            finishTyping()
            return true
        }
        return field.keyPressed(event)
    }

    override fun charTyped(event: CharacterEvent): Boolean =
        typing?.charTyped(event) ?: super.charTyped(event)
    //?} else
    /*override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean {
        val field = typing ?: return super.keyPressed(keyCode, scanCode, modifiers)
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            finishTyping()
            return true
        }
        return field.keyPressed(keyCode, scanCode, modifiers)
    }

    override fun charTyped(chr: Char, modifiers: Int): Boolean =
        typing?.charTyped(chr, modifiers) ?: super.charTyped(chr, modifiers)*/

    override fun setFocused(focused: Boolean) {
        super.setFocused(focused)
        if (!focused) {
            sliderFocused = false
        } else {
            //? if >=1.19.4 {
            val t = Minecraft.getInstance().lastInputType
            if (t == InputType.MOUSE || t == InputType.KEYBOARD_TAB) sliderFocused = true
            //?} else
            /*sliderFocused = true*/
        }
    }

    //? if >=1.21.11 {
    override fun onRelease(event: MouseButtonEvent) {
        //?} else
        /*override fun onRelease(mouseX: Double, mouseY: Double) {*/
        // Non-live sliders defer the (expensive) apply until the drag / click is released
        if (!live && pendingCommit) {
            pendingCommit = false
            onApply(value)
        }
    }

    private fun setValueFromMouse(mouseX: Double) {
        val old = value
        val start = trackStart()
        val span = (trackEnd() - start).coerceAtLeast(1)
        var fraction = (mouseX - start.toDouble()) / span.toDouble()
        val snap = step
        if (snap != null && snap > 0.0) fraction = Math.round(fraction / snap) * snap
        value = fraction
        if (abs(old - value) < 1.0E-5) return
        if (live) onApply(value) else pendingCommit = true
    }

    companion object {
        private const val KNOB = 8
        private const val BOX_W = 36
        private const val MAX_DIGITS = 4
        private const val BOX_MIN_WIDGET_W = 100
        private const val BOX_BG = 0xFF0E0303.toInt()
        private const val KNOB_IDLE = 0xFFF0E6E6.toInt()
    }
}
