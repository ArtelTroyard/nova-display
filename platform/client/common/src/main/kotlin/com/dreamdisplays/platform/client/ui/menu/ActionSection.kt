// Nova Display: written for the 2.0 rework by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.client.ui.menu

import com.dreamdisplays.core.ui.UiRect
import com.dreamdisplays.platform.client.compat.minecraft.text.translatableText
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.drawText
import com.dreamdisplays.platform.client.ui.kit.UiText
import com.dreamdisplays.platform.client.ui.kit.UiTheme
import com.dreamdisplays.platform.client.ui.kit.shown
import com.dreamdisplays.platform.client.ui.widgets.IconButton
import net.minecraft.client.Minecraft

/**
 * The Moderation tab's panel: one row per action, each with a title, a one-line description under
 * it and the action's button on the right. Rows whose button is hidden (Report when reporting is
 * off on this server) are skipped and the rest close up.
 */
class ActionSection(private val rows: List<Row>) {

    /**
     * One action row. [titleKey] and [descriptionKey] are translation keys; [button] is placed by
     * [render] each frame.
     */
    class Row(val titleKey: String, val descriptionKey: String, val button: IconButton)

    /** Draws the visible rows into [panel], below its title line. */
    fun render(g: GuiGraphicsCompat, panel: UiRect) {
        val font = Minecraft.getInstance().font
        val innerX = panel.x + UiTheme.PANEL_PADDING_X
        val innerW = panel.w - UiTheme.PANEL_PADDING_X * 2
        val rowH = font.lineHeight * 2 + 10
        var rowY = panel.y + UiTheme.PANEL_PADDING_Y + font.lineHeight + 6

        for (row in rows) {
            if (!row.button.shown) continue
            if (rowY + rowH > panel.bottom - UiTheme.PANEL_PADDING_Y) {
                row.button.shown = false
                continue
            }
            g.fill(innerX, rowY, innerX + innerW, rowY + rowH, UiTheme.ROW_BG)
            val btn = UiTheme.CONTROL_BUTTON
            row.button.place(UiRect(innerX + innerW - btn - 4, rowY + (rowH - btn) / 2, btn, btn))
            val textW = innerW - btn - 20
            g.drawText(font, UiText.trim(font, translatableText(row.titleKey).string, textW), innerX + 6, rowY + 4, UiTheme.TEXT_PRIMARY, false)
            g.drawText(
                font, UiText.trim(font, translatableText(row.descriptionKey).string, textW),
                innerX + 6, rowY + 6 + font.lineHeight, UiTheme.TEXT_SECONDARY, false,
            )
            rowY += rowH + UiTheme.ROW_GAP
        }
    }
}
