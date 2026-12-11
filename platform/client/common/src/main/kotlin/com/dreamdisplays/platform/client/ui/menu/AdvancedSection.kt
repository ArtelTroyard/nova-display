// Nova Display: written for the 2.0 rework by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.client.ui.menu

import com.dreamdisplays.core.ui.UiRect
import com.dreamdisplays.platform.client.compat.minecraft.text.translatableText
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.platform.client.ui.ClientMessage
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.drawText
import com.dreamdisplays.platform.client.ui.kit.UiText
import com.dreamdisplays.platform.client.ui.kit.UiTheme
import com.dreamdisplays.platform.client.ui.kit.shown
import com.dreamdisplays.platform.client.ui.widgets.IconButton
import net.minecraft.client.Minecraft

/**
 * The Advanced tab's panel: the display's Queue (each entry with a remove button, plus Skip) and
 * its Sync Group (the linked partner and a Remove sync button).
 *
 * Adding to the queue stays on the search cards' "+" and `/display queue add`, and linking stays
 * on `/display link`, which is where the physical-adjacency rule is checked and explained.
 *
 * [removeButtons] is a fixed pool: button `i` removes queue entry `i + 1`. Entries past the pool,
 * or past the panel's height, are summarized as "+N more".
 */
class AdvancedSection(
    private val ds: DisplayScreen,
    private val removeButtons: List<IconButton>,
    private val skipButton: IconButton,
    private val unlinkButton: IconButton,
) {

    /** Draws the panel's contents into [panel], below its title line. */
    fun render(g: GuiGraphicsCompat, panel: UiRect) {
        val font = Minecraft.getInstance().font
        val x = panel.x + UiTheme.PANEL_PADDING_X
        val w = panel.w - UiTheme.PANEL_PADDING_X * 2
        val bottom = panel.bottom - UiTheme.PANEL_PADDING_Y
        var y = panel.y + UiTheme.PANEL_PADDING_Y + font.lineHeight + 6

        if (!ds.menuControls) {
            removeButtons.forEach { it.shown = false }
            skipButton.shown = false
            unlinkButton.shown = false
            for (line in UiText.wrap(font, ClientMessage.UI_ADVANCED_UNSUPPORTED.component().string, w, 6)) {
                if (y + font.lineHeight > bottom) break
                g.drawText(font, line, x, y, UiTheme.TEXT_SECONDARY, false)
                y += font.lineHeight + 2
            }
            return
        }

        // Sync Group first: one fixed-height block, so the queue list below gets whatever room is left.
        val rowH = UiTheme.ROW_H
        y = header(g, ClientMessage.UI_ADVANCED_SYNC_GROUP, x, y, w, 0)
        g.fill(x, y, x + w, y + rowH, UiTheme.ROW_BG)
        val btn = UiTheme.CONTROL_BUTTON
        val textY = y + (rowH - font.lineHeight) / 2
        if (ds.linkedTo != null) {
            unlinkButton.shown = true
            unlinkButton.place(UiRect(x + w - btn, y, btn, rowH))
            val label = translatableText(ClientMessage.UI_ADVANCED_LINKED_WITH.key, ds.linkedName).string
            g.drawText(font, UiText.trim(font, label, w - btn - 12), x + 6, textY, UiTheme.TEXT_PRIMARY, false)
        } else {
            unlinkButton.shown = false
            val label = ClientMessage.UI_ADVANCED_NOT_LINKED.component().string
            g.drawText(font, UiText.trim(font, label, w - 12), x + 6, textY, UiTheme.TEXT_SECONDARY, false)
        }
        y += rowH + 10

        // Queue: its header row carries Skip on the right while anything is queued.
        val queue = ds.queue
        skipButton.shown = queue.isNotEmpty()
        if (queue.isNotEmpty()) skipButton.place(UiRect(x + w - btn, y, btn, rowH))
        y = header(g, ClientMessage.UI_ADVANCED_QUEUE, x, y, w, if (queue.isNotEmpty()) btn + 6 else 0)
        if (queue.isEmpty()) {
            removeButtons.forEach { it.shown = false }
            g.fill(x, y, x + w, y + rowH, UiTheme.ROW_BG)
            g.drawText(
                font, UiText.trim(font, ClientMessage.UI_ADVANCED_QUEUE_EMPTY.component().string, w - 12),
                x + 6, y + (rowH - font.lineHeight) / 2, UiTheme.TEXT_SECONDARY, false,
            )
            return
        }

        val hintH = font.lineHeight + 4
        var shownCount = 0
        for ((i, button) in removeButtons.withIndex()) {
            val fits = y + rowH + hintH <= bottom
            if (i >= queue.size || !fits) {
                button.shown = false
                continue
            }
            g.fill(x, y, x + w, y + rowH, UiTheme.ROW_BG)
            button.shown = true
            button.place(UiRect(x + w - btn, y, btn, rowH))
            val number = "${i + 1}."
            val ty = y + (rowH - font.lineHeight) / 2
            g.drawText(font, number, x + 6, ty, UiTheme.TEXT_SECONDARY, false)
            val urlX = x + 6 + font.width("00.") + 4
            g.drawText(font, UiText.trim(font, queue[i], x + w - btn - 8 - urlX), urlX, ty, UiTheme.TEXT_PRIMARY, false)
            y += rowH + UiTheme.ROW_GAP
            shownCount++
        }
        val hidden = queue.size - shownCount
        if (hidden > 0 && y + font.lineHeight <= bottom) {
            g.drawText(
                font, translatableText(ClientMessage.UI_ADVANCED_QUEUE_MORE.key, hidden).string,
                x + 6, y + 2, UiTheme.TEXT_SECONDARY, false,
            )
        }
    }

    /**
     * Draws a section title, vertically centered in a [UiTheme.ROW_H]-tall strip, with a rule after
     * it that stops [rightReserve] pixels short of the right edge (room for a button there).
     * Returns the y where the section's content starts.
     */
    private fun header(g: GuiGraphicsCompat, title: ClientMessage, x: Int, y: Int, w: Int, rightReserve: Int): Int {
        val font = Minecraft.getInstance().font
        val text = title.component().string
        val textY = y + (UiTheme.ROW_H - font.lineHeight) / 2
        g.drawText(font, text, x, textY, UiTheme.ACCENT, false)
        val ruleX = x + font.width(text) + 6
        val ruleEnd = x + w - rightReserve
        val ruleY = y + UiTheme.ROW_H / 2
        if (ruleX < ruleEnd) g.fill(ruleX, ruleY, ruleEnd, ruleY + 1, UiTheme.PANEL_BORDER)
        return y + UiTheme.ROW_H + 2
    }

    companion object {
        /** Queue rows the Advanced tab can show at once; the rest are counted as "+N more". */
        const val MAX_VISIBLE_ENTRIES: Int = 10
    }
}
