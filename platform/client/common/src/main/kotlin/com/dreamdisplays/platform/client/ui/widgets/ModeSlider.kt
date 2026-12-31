package com.dreamdisplays.platform.client.ui.widgets

import com.dreamdisplays.platform.client.compat.minecraft.text.emptyText
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.drawText
import com.dreamdisplays.platform.client.ui.kit.UiText
import com.dreamdisplays.platform.client.ui.kit.UiTheme
import com.dreamdisplays.platform.client.ui.kit.UiWidget
import com.dreamdisplays.platform.client.ui.widgets.ModeSlider.Companion.PENDING_TIMEOUT_NANOS
//? if >=1.21.11 {
import com.mojang.blaze3d.platform.cursor.CursorTypes
//?}
//? if >=1.19.4 {
import net.minecraft.client.InputType
//?}
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
//? if >=1.21.11 {
import net.minecraft.client.input.MouseButtonEvent
//?}
import net.minecraft.network.chat.Component

/**
 * Discrete-mode selector drawn as segmented chips (a dark field with one equal-width chip per mode, the selected
 * one filled red), generic over any small [modes] list (playback mode, access, 3D audio, etc). Drawn with
 * plain fills and text only, so it needs no texture and looks the same on every Minecraft version.
 */
class ModeSlider<T : Any>(
    /** The chips, in order. A screen may replace them while it is open. */
    var modes: List<T>,
    initial: T,
    private val current: () -> T,
    private val enabledFor: (T) -> Boolean,
    private val label: (T) -> Component,
    private val onApply: (T) -> Unit,
) : UiWidget(emptyText()) {

    var mode: T = initial
        private set

    private var sliderFocused: Boolean = false
    private var pendingMode: T? = null
    private var pendingUntilNanos: Long = 0L

    override fun handlesWholeWidgetCursor(): Boolean = false

    /**
     * Re-syncs [mode] with [current], honoring a still-pending [onApply] (e.g. one still awaiting a
     * server echo) until it either lands or [PENDING_TIMEOUT_NANOS] elapses.
     */
    fun syncToCurrent() {
        val actual = current()
        val pending = pendingMode
        when {
            pending == null -> mode = actual
            actual == pending -> {
                pendingMode = null
                mode = actual
            }

            System.nanoTime() < pendingUntilNanos -> mode = pending
            else -> {
                pendingMode = null
                mode = actual
            }
        }
    }

    /** Width at which every chip fits its label with a little padding. */
    fun preferredWidth(font: Font): Int {
        val widest = modes.maxOfOrNull { font.width(label(it)) } ?: 0
        return (widest + CHIP_PAD * 2) * modes.size + 4
    }

    /** Width at which every chip is just as wide as its own label needs. */
    fun compactWidth(font: Font): Int = modes.sumOf { font.width(label(it)) + CHIP_PAD * 2 } + 4

    /** The left edge of each chip and the end of the last one: equal chips if the labels fit, else sized to them. */
    private fun edges(font: Font): IntArray {
        val room = width - 4
        val needs = modes.map { font.width(label(it)) + CHIP_PAD * 2 }
        val equal = room / modes.size
        val out = IntArray(modes.size + 1)
        out[0] = x + 2
        if (needs.all { it + 8 <= equal } || needs.sum() > room) {
            for (i in 1 until modes.size) out[i] = out[0] + equal * i
        } else {
            val spare = (room - needs.sum()) / modes.size
            for (i in 1 until modes.size) out[i] = out[i - 1] + needs[i - 1] + spare
        }
        out[modes.size] = x + width - 2
        return out
    }

    override fun draw(g: GuiGraphicsCompat, mouseX: Int, mouseY: Int, partialTick: Float) {
        if (width <= 0 || height <= 0 || modes.isEmpty()) return
        val font = Minecraft.getInstance().font
        g.fill(x, y, x + width, y + height, FIELD_BG)
        val border = if ((isHovered || sliderFocused) && active) UiTheme.CARD_BORDER_HOVER else UiTheme.PANEL_BORDER_DIM
        g.fill(x, y, x + width, y + 1, border)
        g.fill(x, y + height - 1, x + width, y + height, border)
        g.fill(x, y + 1, x + 1, y + height - 1, border)
        g.fill(x + width - 1, y + 1, x + width, y + height - 1, border)

        val edges = edges(font)
        val textY = y + (height - font.lineHeight) / 2 + 1
        val hovered = if (isHovered && active) modeAt(mouseX.toDouble()) else null
        modes.forEachIndexed { i, m ->
            val cx = edges[i]
            val cw = edges[i + 1] - cx
            val selected = m == mode
            val usable = active && enabledFor(m)
            when {
                selected -> g.fill(cx, y + 2, cx + cw, y + height - 2, if (active) UiTheme.ACCENT else UiTheme.SWITCH_TRACK_DISABLED)
                m == hovered && usable -> g.fill(cx, y + 2, cx + cw, y + height - 2, UiTheme.HOVER_FILL)
            }
            val color = when {
                selected -> UiTheme.TEXT_PRIMARY
                usable -> UiTheme.TEXT_DIM
                else -> DISABLED_TEXT
            }
            val text = UiText.trim(font, label(m).string, (cw - 4).coerceAtLeast(0))
            g.drawText(font, text, cx + (cw - font.width(text)) / 2, textY, color, false)
        }
        //? if >=1.21.11 {
        if (isHovered) {
            g.requestCursor(if (active) CursorTypes.POINTING_HAND else CursorTypes.NOT_ALLOWED)
        }
        //?}
    }

    private fun trySelect(mouseX: Double) {
        if (pendingMode != null) return
        val next = modeFromMouse(mouseX)
        if (next == mode || !enabledFor(next)) return
        mode = next
        if (next != current()) {
            pendingMode = next
            pendingUntilNanos = System.nanoTime() + PENDING_TIMEOUT_NANOS
            onApply(next)
        }
        playDownSound(Minecraft.getInstance().soundManager)
    }

    // NeoForge deprecates the 2-arg onClick and reroutes mouseClicked to a Neo-only 3-arg overload
    // that Fabric lacks, so the legacy (1.21.1) branch overrides mouseClicked itself so the mode
    // cycle fires on both platforms.
    //? if >=1.21.11 {
    override fun onClick(event: MouseButtonEvent, doubleClick: Boolean) {
        trySelect(event.x())
    }
    //?} else
    /*override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        if (!isValidClickButton(button) || !clicked(mouseX, mouseY)) return false
        trySelect(mouseX)
        return true
    }*/

    //? if >=1.21.11 {
    override fun onDrag(event: MouseButtonEvent, dragX: Double, dragY: Double) {
        trySelect(event.x())
    }
    //?} else
    /*override fun onDrag(mouseX: Double, mouseY: Double, dragX: Double, dragY: Double) {
        trySelect(mouseX)
    }*/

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

    private fun modeFromMouse(mouseX: Double): T = modeAt(mouseX) ?: mode

    /** The chip under [mouseX]; clicks and drags past either end clamp to the first / last chip. */
    private fun modeAt(mouseX: Double): T? {
        if (modes.isEmpty()) return null
        val edges = edges(Minecraft.getInstance().font)
        return modes[(1 until modes.size).count { mouseX >= edges[it] }]
    }

    companion object {
        private const val FIELD_BG = 0xFF0E0303.toInt()
        private const val DISABLED_TEXT = 0xFF6A5A5A.toInt()
        private const val CHIP_PAD = 5
        private const val PENDING_TIMEOUT_NANOS = 2_000_000_000L
    }
}
