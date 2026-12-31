// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.client.ui.menu

import com.dreamdisplays.core.ui.UiRect
import com.dreamdisplays.platform.client.compat.minecraft.text.translatableText
import com.dreamdisplays.platform.client.ui.ClientMessage
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.drawText
import com.dreamdisplays.platform.client.ui.kit.PixelIcon
import com.dreamdisplays.platform.client.ui.kit.UiText
import com.dreamdisplays.platform.client.ui.kit.UiTheme
import net.minecraft.client.Minecraft

/**
 * Planned features at the bottom of a settings tab, two to a line: a greyed name with a COMING SOON badge and
 * nothing to click. What a feature will do is in its hover hint, so the tab still fits without scrolling. The
 * Coming soon tab lists the same features with their descriptions.
 */
class PlannedSection(private val features: List<SettingsCards.Planned>) {
    private val font get() = Minecraft.getInstance().font

    /** Where each feature was drawn this frame, for its hover hint. */
    private val drawn = mutableListOf<Pair<UiRect, SettingsCards.Planned>>()

    /**
     * Current settings-search text; blank shows every feature.
     */
    var filter: String = ""

    /**
     * Whether any feature's name contains [query] (case ignored).
     */
    fun hasMatch(query: String): Boolean = query.isNotBlank() && matching(query).isNotEmpty()

    /**
     * Adds the heading and the lines of features.
     */
    fun appendTo(items: MutableList<ScrollColumn.Item>, nav: MutableList<SectionNav.Entry>) {
        val title = ClientMessage.UI_TAB_COMING_SOON
        nav += SectionNav.Entry(title.key, items.size, { matching(filter).isNotEmpty() }, { PixelIcon.TOOLS })
        items += ScrollColumn.Item(
            measure = { font.lineHeight + 4 },
            draw = { g, r -> SettingsCards.drawHeading(g, r, title.component().string) },
            visible = { matching(filter).isNotEmpty() },
        )
        for (line in 0 until (features.size + 1) / 2) {
            items += ScrollColumn.Item(
                measure = { UiTheme.ROW_H + PAD },
                draw = { g, r -> drawLine(g, r, matching(filter).drop(line * 2).take(2)) },
                visible = { matching(filter).size > line * 2 },
            )
        }
    }

    /**
     * Forgets where the features were. Call it before the tab is drawn.
     */
    fun startFrame() = drawn.clear()

    /**
     * The feature drawn under ([mx], [my]) this frame, or `null`.
     */
    fun hovered(mx: Int, my: Int): SettingsCards.Planned? = drawn.firstOrNull { it.first.contains(mx, my) }?.second

    private fun matching(query: String): List<SettingsCards.Planned> {
        val q = query.trim().lowercase()
        return features.filter { q.isEmpty() || translatableText(it.labelKey).string.lowercase().contains(q) }
    }

    private fun drawLine(g: GuiGraphicsCompat, r: UiRect, line: List<SettingsCards.Planned>) {
        val cellW = (r.w - GAP) / 2
        line.forEachIndexed { column, feature ->
            val cell = UiRect(if (column == 0) r.x else r.right - cellW, r.y, cellW, r.h)
            g.fill(cell.x, cell.y, cell.right, cell.bottom, UiTheme.ROW_BG)
            drawn += cell to feature
            val y = cell.y + (cell.h - font.lineHeight) / 2 + 1
            val x = cell.x + PAD
            // The badge says the most, so a long name gives way to it.
            val room = cell.w - PAD * 2 - SettingsCards.comingSoonBadgeWidth() - PAD
            val name = UiText.trim(font, translatableText(feature.labelKey).string, room.coerceAtLeast(0))
            g.drawText(font, name, x, y, UiTheme.TEXT_SECONDARY, false)
            SettingsCards.drawComingSoonBadge(g, x + font.width(name) + PAD, y, cell.right - PAD)
        }
    }

    private companion object {
        const val PAD = 6
        const val GAP = 4
    }
}
