// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.client.ui.menu

import com.dreamdisplays.core.ui.UiRect
import com.dreamdisplays.platform.client.compat.minecraft.text.translatableText
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.drawText
import com.dreamdisplays.platform.client.ui.kit.PixelIcon
import com.dreamdisplays.platform.client.ui.kit.UiText
import com.dreamdisplays.platform.client.ui.kit.UiTheme
import net.minecraft.client.Minecraft

/**
 * The menu's left sidebar: each section's name, with its settings listed under it. Clicking a
 * setting scrolls the tab's [ScrollColumn] to it, and the setting at the top of the column is
 * highlighted.
 */
class SectionNav {
    /**
     * A sidebar line: a section name ([target] = null) or a setting that scrolls to [target].
     * [icon] marks a setting as locked for this viewer or as still in development.
     */
    class Entry(
        val labelKey: String,
        val target: Int?,
        val visible: () -> Boolean = { true },
        val icon: () -> PixelIcon? = { null },
    )

    private var hitAreas: List<Pair<UiRect, Int>> = emptyList()

    /**
     * Draws [entries] into [area]. [active] is the [ScrollColumn] index shown at the top; the
     * setting at or just above it is highlighted.
     */
    fun render(g: GuiGraphicsCompat, area: UiRect, entries: List<Entry>, active: Int) {
        val font = Minecraft.getInstance().font
        g.fill(area.x, area.y, area.right, area.bottom, UiTheme.ROW_BG)
        g.fill(area.right - 1, area.y, area.right, area.bottom, UiTheme.PANEL_BORDER_DIM)
        val shown = entries.filter { it.visible() }
        val highlighted = shown.filter { it.target != null && it.target <= active }.maxByOrNull { it.target!! }
            ?: shown.firstOrNull { it.target != null }
        val hits = ArrayList<Pair<UiRect, Int>>()
        var y = area.y + 4
        val textW = area.w - PAD_X * 2
        for (entry in shown) {
            val isGroup = entry.target == null
            if (isGroup && y > area.y + 4) y += 4
            val h = font.lineHeight + if (isGroup) 3 else 7
            if (y + h > area.bottom) break
            val label = translatableText(entry.labelKey).string.let { if (isGroup) it.uppercase() else it }
            if (isGroup) {
                g.drawText(font, UiText.trim(font, label, textW), area.x + PAD_X, y, UiTheme.TEXT_SECONDARY, false)
            } else {
                val row = UiRect(area.x, y, area.w - 1, h)
                if (entry === highlighted) {
                    g.fill(row.x, row.y, row.right, row.bottom, UiTheme.ACTIVE_ROW_FILL)
                    g.fill(row.x, row.y, row.x + 2, row.bottom, UiTheme.ACCENT)
                }
                val icon = entry.icon()
                var labelW = textW
                if (icon != null) {
                    val color = if (icon == PixelIcon.TOOLS) UiTheme.COMING_SOON else UiTheme.TEXT_WARNING
                    icon.draw(g, row.right - PAD_X - icon.size, y + 4 + (font.lineHeight - 1 - icon.size) / 2, color)
                    labelW -= icon.size + 4
                }
                val labelColor = if (icon == PixelIcon.TOOLS) UiTheme.TEXT_SECONDARY else UiTheme.TEXT_PRIMARY
                g.drawText(font, UiText.trim(font, label, labelW), area.x + PAD_X, y + 4, labelColor, false)
                hits += row to entry.target!!
            }
            y += h
        }
        hitAreas = hits
    }

    /** The width [render] needs to show every one of [entries] uncut. */
    fun widthFor(entries: List<Entry>): Int {
        val font = Minecraft.getInstance().font
        return entries.filter { it.visible() }.maxOfOrNull { entry ->
            val label = translatableText(entry.labelKey).string
            if (entry.target == null) font.width(label.uppercase())
            else font.width(label) + (entry.icon()?.let { it.size + 4 } ?: 0)
        }?.plus(PAD_X * 2) ?: 0
    }

    /** Forgets the lines of the last frame, for frames in which the sidebar isn't drawn. */
    fun hide() {
        hitAreas = emptyList()
    }

    /** The [ScrollColumn] index under ([mx], [my]) from the last frame, or null. */
    fun targetAt(mx: Int, my: Int): Int? = hitAreas.firstOrNull { it.first.contains(mx, my) }?.second

    private companion object {
        const val PAD_X = 8
    }
}
