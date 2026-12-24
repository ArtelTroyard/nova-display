// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.client.ui.menu

import com.dreamdisplays.api.playback.model.PlaybackMode
import com.dreamdisplays.core.ui.UiRect
import com.dreamdisplays.platform.client.compat.minecraft.text.translatableText
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.platform.client.ui.ClientMessage
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.VideoTitles
import com.dreamdisplays.platform.client.ui.drawText
import com.dreamdisplays.platform.client.ui.kit.UiText
import com.dreamdisplays.platform.client.ui.kit.UiTheme
import com.dreamdisplays.platform.client.ui.kit.shown
import com.dreamdisplays.platform.client.ui.widgets.IconButton
import net.minecraft.client.Minecraft

/**
 * The display's Queue and Sync Group panels: the Queue tab's Up next list (each entry with a
 * remove button, plus Skip and Clear), and the Sync Group block on the Access & sync tab (the linked partner,
 * Remove sync, and how to link with `/display link`).
 *
 * Adding to the queue stays on the search cards' "+" and `/display queue this add`, and linking stays
 * on `/display link`, which is where the physical-adjacency rule is checked and explained.
 *
 * [removeButtons] is a fixed pool: button `i` removes queue entry `i + 1`. Entries past the pool,
 * or past the panel's height, are summarized as "+N more".
 */
class QueueSection(
    private val ds: DisplayScreen,
    private val removeButtons: List<IconButton>,
    private val skipButton: IconButton,
    private val clearButton: IconButton,
    private val unlinkButton: IconButton,
) {

    /** Draws the Queue tab into [panel], below its title line. */
    fun renderQueue(g: GuiGraphicsCompat, panel: UiRect) {
        val font = Minecraft.getInstance().font
        val x = panel.x + UiTheme.PANEL_PADDING_X
        val w = panel.w - UiTheme.PANEL_PADDING_X * 2
        val bottom = panel.bottom - UiTheme.PANEL_PADDING_Y
        var y = panel.y + UiTheme.PANEL_PADDING_Y + font.lineHeight + 6

        if (!ds.menuControls) {
            removeButtons.forEach { it.shown = false }
            skipButton.shown = false
            clearButton.shown = false
            unsupported(g, x, y, w, bottom)
            return
        }

        // How the queue is fed, and why it might not be moving on by itself right now.
        y = paragraph(g, ClientMessage.UI_QUEUE_HINT.component().string, x, y, w, bottom, UiTheme.TEXT_SECONDARY)
        val note = when {
            ds.effectiveMode == PlaybackMode.BROADCAST -> ClientMessage.UI_QUEUE_BROADCAST
            ds.loop -> ClientMessage.UI_QUEUE_LOOP_ON
            else -> null
        }
        if (note != null) y = paragraph(g, note.component().string, x, y, w, bottom, UiTheme.TEXT_WARNING)
        y += 4

        val rowH = UiTheme.ROW_H
        val btn = UiTheme.CONTROL_BUTTON
        val queue = ds.queue
        skipButton.shown = queue.isNotEmpty()
        clearButton.shown = queue.isNotEmpty() && ds.supportsQueueClear
        if (skipButton.shown) skipButton.place(UiRect(x + w - btn, y, btn, rowH))
        if (clearButton.shown) clearButton.place(UiRect(x + w - btn * 2 - 4, y, btn, rowH))
        val buttonsW = if (clearButton.shown) btn * 2 + 4 else btn
        y = header(g, ClientMessage.UI_SETTINGS_QUEUE, x, y, w, if (queue.isNotEmpty()) buttonsW + 6 else 0)
        if (queue.isEmpty()) {
            removeButtons.forEach { it.shown = false }
            g.fill(x, y, x + w, y + rowH, UiTheme.ROW_BG)
            g.drawText(
                font, UiText.trim(font, ClientMessage.UI_ADVANCED_QUEUE_EMPTY.component().string, w - 12),
                x + 6, y + (rowH - font.lineHeight) / 2, UiTheme.TEXT_SECONDARY, false,
            )
            return
        }

        val entryH = font.lineHeight * 2 + ENTRY_PAD * 2 + ENTRY_LINE_GAP
        val moreH = font.lineHeight + 4
        var shownCount = 0
        for ((i, button) in removeButtons.withIndex()) {
            val fits = y + entryH + moreH <= bottom
            if (i >= queue.size || !fits) {
                button.shown = false
                continue
            }
            g.fill(x, y, x + w, y + entryH, UiTheme.ROW_BG)
            button.shown = true
            button.place(UiRect(x + w - btn, y + (entryH - btn) / 2, btn, btn))
            drawEntry(g, i, queue[i], x, y, w - btn, entryH)
            y += entryH + UiTheme.ROW_GAP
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

    /** One queued video: its title over its link, or only the link while the title isn't known (#46). */
    private fun drawEntry(g: GuiGraphicsCompat, index: Int, url: String, x: Int, y: Int, w: Int, h: Int) {
        val font = Minecraft.getInstance().font
        val centerY = y + (h - font.lineHeight) / 2
        g.drawText(font, "${index + 1}.", x + 6, centerY, UiTheme.TEXT_SECONDARY, false)
        val textX = x + 6 + font.width("00.") + 4
        val textW = x + w - 8 - textX
        val title = VideoTitles.of(url)
        if (title == null) {
            g.drawText(font, UiText.trim(font, url, textW), textX, centerY, UiTheme.TEXT_PRIMARY, false)
            return
        }
        g.drawText(font, UiText.trim(font, title, textW), textX, y + ENTRY_PAD, UiTheme.TEXT_PRIMARY, false)
        val linkY = y + ENTRY_PAD + font.lineHeight + ENTRY_LINE_GAP
        g.drawText(font, UiText.trim(font, url, textW), textX, linkY, UiTheme.TEXT_SECONDARY, false)
    }

    /** Height of the Sync Group block for a column [width] wide. */
    fun syncGroupHeight(width: Int): Int {
        val font = Minecraft.getInstance().font
        val lines = UiText.wrap(font, syncHintText(), width - PAD * 2, MAX_HINT_LINES).size
        return UiTheme.ROW_H + 2 + UiTheme.ROW_H + 6 + lines * (font.lineHeight + 2) + PAD
    }

    /** Draws the Sync Group block (heading, partner row, how-to text) into [r]. */
    fun renderSyncGroup(g: GuiGraphicsCompat, r: UiRect) {
        val font = Minecraft.getInstance().font
        if (!ds.menuControls) {
            unlinkButton.shown = false
            unsupported(g, r.x, r.y, r.w, r.bottom)
            return
        }
        var y = header(g, ClientMessage.UI_ADVANCED_SYNC_GROUP, r.x, r.y, r.w, 0)
        val rowH = UiTheme.ROW_H
        val btn = UiTheme.CONTROL_BUTTON
        g.fill(r.x, y, r.right, y + rowH, UiTheme.ROW_BG)
        val textY = y + (rowH - font.lineHeight) / 2
        if (ds.linkedTo != null) {
            unlinkButton.shown = true
            unlinkButton.place(UiRect(r.right - btn, y, btn, rowH))
            val label = translatableText(ClientMessage.UI_ADVANCED_LINKED_WITH.key, ds.linkedName).string
            g.drawText(font, UiText.trim(font, label, r.w - btn - 12), r.x + PAD, textY, UiTheme.TEXT_PRIMARY, false)
        } else {
            unlinkButton.shown = false
            g.drawText(font, ClientMessage.UI_ADVANCED_NOT_LINKED.component().string.let { UiText.trim(font, it, r.w - 12) },
                r.x + PAD, textY, UiTheme.TEXT_SECONDARY, false)
        }
        y += rowH + 6
        paragraph(g, syncHintText(), r.x + PAD, y, r.w - PAD * 2, r.bottom, UiTheme.TEXT_DIM)
    }

    /** Hides the Sync Group block's button (when its block isn't drawn this frame). */
    fun hideSyncGroup() {
        unlinkButton.shown = false
    }

    private fun syncHintText(): String = ClientMessage.UI_SYNC_GROUP_HINT.component().string

    private fun unsupported(g: GuiGraphicsCompat, x: Int, top: Int, w: Int, bottom: Int) {
        paragraph(g, ClientMessage.UI_ADVANCED_UNSUPPORTED.component().string, x, top, w, bottom, UiTheme.TEXT_SECONDARY)
    }

    /** Word-wrapped text from [top]; returns the y below it. */
    private fun paragraph(g: GuiGraphicsCompat, text: String, x: Int, top: Int, w: Int, bottom: Int, color: Int): Int {
        val font = Minecraft.getInstance().font
        var y = top
        for (line in UiText.wrap(font, text, w, MAX_HINT_LINES)) {
            if (y + font.lineHeight > bottom) break
            g.drawText(font, line, x, y, color, false)
            y += font.lineHeight + 2
        }
        return y
    }

    /**
     * Draws a section title, vertically centered in a [UiTheme.ROW_H]-tall strip, with a rule after
     * it that stops [rightReserve] pixels short of the right edge (room for a button there).
     * Returns the y where the section's content starts.
     */
    private fun header(g: GuiGraphicsCompat, title: ClientMessage, x: Int, y: Int, w: Int, rightReserve: Int): Int {
        val font = Minecraft.getInstance().font
        val text = title.component().string.uppercase()
        val textY = y + (UiTheme.ROW_H - font.lineHeight) / 2
        g.drawText(font, text, x, textY, UiTheme.ACCENT, false)
        val ruleX = x + font.width(text) + 6
        val ruleEnd = x + w - rightReserve
        val ruleY = y + UiTheme.ROW_H / 2
        if (ruleX < ruleEnd) g.fill(ruleX, ruleY, ruleEnd, ruleY + 1, UiTheme.PANEL_BORDER_DIM)
        return y + UiTheme.ROW_H + 2
    }

    companion object {
        /** Queue rows the Queue tab can show at once; the rest are counted as "+N more". */
        const val MAX_VISIBLE_ENTRIES: Int = 10
        private const val PAD = 6

        /** Space above and below an entry's two lines, and between them. */
        private const val ENTRY_PAD = 3
        private const val ENTRY_LINE_GAP = 1
        private const val MAX_HINT_LINES = 4
    }
}
