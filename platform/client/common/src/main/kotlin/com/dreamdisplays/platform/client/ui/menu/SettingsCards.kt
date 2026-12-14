// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.client.ui.menu

import com.dreamdisplays.core.ui.UiRect
import com.dreamdisplays.platform.client.compat.minecraft.text.literalText
import com.dreamdisplays.platform.client.compat.minecraft.text.translatableText
import com.dreamdisplays.platform.client.ui.ClientMessage
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.drawText
import com.dreamdisplays.platform.client.ui.kit.UiText
import com.dreamdisplays.platform.client.ui.kit.UiTheme
import com.dreamdisplays.platform.client.ui.kit.drawOutline
import com.dreamdisplays.platform.client.ui.kit.shown
import net.minecraft.ChatFormatting
import net.minecraft.client.gui.Font
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.TextColor
import kotlin.math.max
import kotlin.math.min

/**
 * The settings of one menu tab as sections of cards, the layout of the Nova Display UI renders:
 * a red section heading, then one card per setting with its name (plus a short subtitle and an
 * OWNER ONLY badge where they apply), its control and reset button on the right, any warning in
 * yellow, and the setting's explanation in a box underneath instead of only in a hover tooltip.
 *
 * The explanation reuses each [SettingsSection.Row]'s tooltip lines, so the text stays the same
 * translated text the tooltips always showed. The settings search filters cards by name.
 */
class SettingsCards(private val sections: List<Section>) {
    /** A setting card: [row] plus the extras the card shows. */
    class Card(
        val row: SettingsSection.Row,
        val subtitleKey: String? = null,
        val ownerOnly: Boolean = false,
    )

    /** A titled group of cards. */
    class Section(val titleKey: String, val cards: List<Card>)

    /** Current settings-search text; blank shows every card. */
    var filter: String = ""

    /** `true` if any card's name contains [query] (case ignored). */
    fun hasMatch(query: String): Boolean {
        val q = query.trim().lowercase()
        return q.isNotEmpty() && sections.any { s -> s.cards.any { it.row.matches(q) } }
    }

    /** `true` when a search is active and no card on this tab matches it. */
    fun nothingMatches(): Boolean = filter.isNotBlank() && !hasMatch(filter)

    /**
     * Appends this tab's section headings and cards to [items], and the matching sidebar lines to
     * [nav].
     */
    fun appendTo(items: MutableList<ScrollColumn.Item>, nav: MutableList<SectionNav.Entry>) {
        for (section in sections) {
            val cardVisible = section.cards.map { card -> { isCardVisible(card) } }
            val sectionVisible = { cardVisible.any { it() } }
            nav += SectionNav.Entry(section.titleKey, null, sectionVisible)
            items += headingItem(section.titleKey, sectionVisible)
            for ((i, card) in section.cards.withIndex()) {
                nav += SectionNav.Entry(card.row.labelKey, items.size, cardVisible[i])
                items += cardItem(card, cardVisible[i])
            }
        }
    }

    private fun isCardVisible(card: Card): Boolean =
        card.row.control.shown && card.row.matches(filter.trim().lowercase())

    private fun headingItem(titleKey: String, visible: () -> Boolean) = ScrollColumn.Item(
        measure = { Minecraft.getInstance().font.lineHeight + 4 },
        draw = { g, r -> drawHeading(g, r, titleKey) },
        visible = visible,
    )

    private fun cardItem(card: Card, visible: () -> Boolean) = ScrollColumn.Item(
        measure = { w -> layout(card, w).height },
        draw = { g, r -> drawCard(g, r, card) },
        hide = {
            card.row.control.shown = false
            card.row.reset.shown = false
        },
        visible = visible,
    )

    private class CardLayout(val warnings: List<Component>, val hints: List<Component>) {
        val height: Int
            get() {
                val lh = Minecraft.getInstance().font.lineHeight
                var h = UiTheme.ROW_H + PAD
                if (warnings.isNotEmpty()) h += warnings.size * (lh + 1) + 2
                if (hints.isNotEmpty()) h += hints.size * (lh + 1) + BOX_PAD * 2 + 2
                return h + PAD
            }
    }

    /**
     * Splits the row's tooltip into yellow warning lines and the explanation, word-wrapped to
     * [width]. The tooltip's first line is the setting's own name (already the card title) and
     * blank spacer lines aren't needed between boxed lines, so both are dropped.
     */
    private fun layout(card: Card, width: Int): CardLayout {
        val font = Minecraft.getInstance().font
        val lines = card.row.tooltip().drop(1).filter { it.string.isNotBlank() }
        val (warnings, hints) = lines.partition { it.style.color == YELLOW }
        return CardLayout(
            warnings.flatMap { wrap(font, it, width - PAD * 2) },
            hints.flatMap { wrap(font, it, width - PAD * 2 - BOX_PAD * 2) },
        )
    }

    private fun drawHeading(g: GuiGraphicsCompat, r: UiRect, titleKey: String) {
        val font = Minecraft.getInstance().font
        val title = translatableText(titleKey).string.uppercase()
        g.drawText(font, title, r.x, r.y + 1, UiTheme.ACCENT, false)
        val ruleX = r.x + font.width(title) + 6
        val ruleY = r.y + 1 + font.lineHeight / 2
        if (ruleX < r.right) g.fill(ruleX, ruleY, r.right, ruleY + 1, UiTheme.PANEL_BORDER_DIM)
    }

    private fun drawCard(g: GuiGraphicsCompat, r: UiRect, card: Card) {
        val font = Minecraft.getInstance().font
        val lh = font.lineHeight
        g.fill(r.x, r.y, r.right, r.bottom, UiTheme.CARD_BG)

        // Header line: name, subtitle, badge on the left; control and reset on the right.
        val headerY = r.y + PAD / 2
        var rightEdge = r.right - PAD
        card.row.reset.place(UiRect(rightEdge - UiTheme.RESET_W, headerY, UiTheme.RESET_W, UiTheme.ROW_H))
        rightEdge -= UiTheme.RESET_W + 4
        val controlW = min(UiTheme.CONTROL_W, max(60, (r.w - PAD * 2) / 2))
        card.row.control.place(UiRect(rightEdge - controlW, headerY, controlW, UiTheme.ROW_H))
        val textRight = rightEdge - controlW - 8

        val textY = headerY + (UiTheme.ROW_H - lh) / 2
        var x = r.x + PAD
        val label = translatableText(card.row.labelKey)
        g.drawText(font, UiText.trim(font, label.string, (textRight - x).coerceAtLeast(0)), x, textY, UiTheme.TEXT_PRIMARY, false)
        card.row.labelHover = UiRect(x, textY, font.width(label), lh)
        x += font.width(label) + 6
        card.subtitleKey?.let { key ->
            val sub = translatableText(key).string
            if (x + font.width(sub) <= textRight) {
                g.drawText(font, sub, x, textY, UiTheme.TEXT_SECONDARY, false)
                x += font.width(sub) + 6
            }
        }
        if (card.ownerOnly) {
            val badge = ClientMessage.UI_BADGE_OWNER_ONLY.component().string.uppercase()
            val badgeW = font.width(badge) + 6
            if (x + badgeW <= textRight) {
                g.drawOutline(UiRect(x, textY - 2, badgeW, lh + 3), UiTheme.TEXT_WARNING)
                g.drawText(font, badge, x + 3, textY, UiTheme.TEXT_WARNING, false)
            }
        }

        // Warnings, then the explanation box.
        val layout = layout(card, r.w)
        var y = headerY + UiTheme.ROW_H + PAD / 2
        for (line in layout.warnings) {
            g.drawText(font, line, r.x + PAD, y, UiTheme.TEXT_WARNING, false)
            y += lh + 1
        }
        if (layout.warnings.isNotEmpty()) y += 2
        if (layout.hints.isNotEmpty()) {
            val boxH = layout.hints.size * (lh + 1) + BOX_PAD * 2
            val box = UiRect(r.x + PAD, y, r.w - PAD * 2, boxH)
            g.fill(box.x, box.y, box.right, box.bottom, UiTheme.HINT_BOX_BG)
            g.drawOutline(box, UiTheme.PANEL_BORDER)
            var ly = box.y + BOX_PAD
            for (line in layout.hints) {
                g.drawText(font, line, box.x + BOX_PAD, ly, UiTheme.TEXT_DIM, false)
                ly += lh + 1
            }
        }
    }

    /**
     * Word-wraps [line] to [maxW]. A line that fits keeps its mixed styles (bold names, colored
     * values); a longer one is re-flowed as plain text in the line's own base style.
     */
    private fun wrap(font: Font, line: Component, maxW: Int): List<Component> {
        if (maxW <= 0 || font.width(line) <= maxW) return listOf(line)
        return UiText.wrap(font, line.string, maxW, MAX_WRAPPED_LINES).map { literalText(it).withStyle(line.style) }
    }

    private companion object {
        const val PAD = 6
        const val BOX_PAD = 4
        const val MAX_WRAPPED_LINES = 6
        val YELLOW: TextColor? = TextColor.fromLegacyFormat(ChatFormatting.YELLOW)
    }
}
