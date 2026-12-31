// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.client.ui.menu

import com.dreamdisplays.core.ui.UiRect
import com.dreamdisplays.platform.client.acoustics.WorldSpeakers
import com.dreamdisplays.platform.client.compat.minecraft.text.literalText
import com.dreamdisplays.platform.client.compat.minecraft.text.translatableText
import com.dreamdisplays.platform.client.ui.ClientMessage
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.drawText
import com.dreamdisplays.platform.client.ui.kit.PixelIcon
import com.dreamdisplays.platform.client.ui.kit.UiText
import com.dreamdisplays.platform.client.ui.kit.UiTheme
import com.dreamdisplays.platform.client.ui.kit.drawOutline
import com.dreamdisplays.platform.client.ui.kit.shown
import com.dreamdisplays.platform.client.ui.widgets.ModeSlider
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
 *
 * A [Planned] card is a feature the UI is ready for but the code doesn't have yet: no control, a
 * greyed name, a bright yellow COMING SOON badge with a hammer-and-wrench mark, and a one-line
 * description of what it will do.
 */
class SettingsCards(
    private val sections: List<Section>,
    /**
     * `false` keeps cards to one line plus any warning, with the explanation in a hover tooltip on
     * the setting's name instead of an always-visible box. The Playback tab uses it so the player
     * and search stay in view without scrolling.
     */
    private val showHints: Boolean = true,
) {
    /** A setting card: [row] plus the extras the card shows. */
    class Card(
        val row: SettingsSection.Row?,
        val subtitleKey: String? = null,
        val ownerOnly: Boolean = false,
        val planned: Planned? = null,
        /** Shows the NOVA AUDIO badge while that add-on is installed. */
        val novaAudio: Boolean = false,
    ) {
        init {
            require((row == null) != (planned == null)) { "A card is either a setting row or a planned feature" }
        }

        val labelKey: String get() = row?.labelKey ?: planned!!.labelKey

        internal fun matches(query: String): Boolean =
            row?.matches(query) ?: (query.isEmpty() || translatableText(labelKey).string.lowercase().contains(query))
    }

    /** A planned feature: its name and the translation key of its one-line description. */
    class Planned(val labelKey: String, val hintKey: String)

    /** A titled group of cards. */
    class Section(val titleKey: String, val cards: List<Card>)

    /** Current settings-search text; blank shows every card. */
    var filter: String = ""

    /** `true` if any card's name contains [query] (case ignored). */
    fun hasMatch(query: String): Boolean {
        val q = query.trim().lowercase()
        return q.isNotEmpty() && sections.any { s -> s.cards.any { it.matches(q) } }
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
                nav += SectionNav.Entry(card.labelKey, items.size, cardVisible[i], navIcon(card))
                items += cardItem(card, cardVisible[i])
            }
        }
    }

    private fun isCardVisible(card: Card): Boolean =
        (card.row?.control?.shown ?: true) && card.matches(filter.trim().lowercase())

    private fun headingItem(titleKey: String, visible: () -> Boolean) = ScrollColumn.Item(
        measure = { Minecraft.getInstance().font.lineHeight + 4 },
        draw = { g, r -> drawHeading(g, r, translatableText(titleKey).string) },
        visible = visible,
    )

    private fun cardItem(card: Card, visible: () -> Boolean) = ScrollColumn.Item(
        measure = { w -> layout(card, w).height },
        draw = { g, r -> drawCard(g, r, card) },
        hide = {
            card.row?.control?.shown = false
            card.row?.reset?.shown = false
        },
        visible = visible,
    )

    private class CardLayout(
        val warnings: List<Component>, val hints: List<Component>, val boxed: Boolean, val stacked: Boolean,
    ) {
        val height: Int
            get() {
                val lh = Minecraft.getInstance().font.lineHeight
                var h = UiTheme.ROW_H + PAD
                if (stacked) h += UiTheme.ROW_H + 2
                if (warnings.isNotEmpty()) h += warnings.size * (lh + 1) + 2
                // Plain (unboxed) hint lines skip the box padding.
                if (hints.isNotEmpty()) h += hints.size * (lh + 1) + if (boxed) BOX_PAD * 2 + 2 else 0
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
        val lines = card.row?.tooltip()?.drop(1)?.filter { it.string.isNotBlank() }
            ?: listOf(translatableText(card.planned!!.hintKey))
        val (warnings, hints) = lines.partition { it.style.color == YELLOW }
        return CardLayout(
            warnings.flatMap { wrap(font, it, width - PAD * 2) },
            // A planned card's description is plain text (no box), so it always shows.
            if (showHints || card.planned != null) hints.flatMap { wrap(font, it, width - PAD * 2 - BOX_PAD * 2) } else emptyList(),
            boxed = card.planned == null,
            stacked = isStacked(card, width),
        )
    }

    /** Whether the choices don't fit beside the name, so they get a line of their own. */
    private fun isStacked(card: Card, width: Int): Boolean =
        (card.row?.control as? ModeSlider<*>)?.let { it.compactWidth(Minecraft.getInstance().font) > (width - PAD * 2) / 2 } == true

    /**
     * The tooltip of the setting whose name is under ([mx], [my]) this frame, or null. Only used
     * when [showHints] is off, since otherwise the card already shows the same text.
     */
    fun hoveredTooltip(mx: Int, my: Int): List<Component>? {
        if (showHints) return null
        for (section in sections) for (card in section.cards) {
            val row = card.row ?: continue
            if (!row.control.shown) continue
            if (row.isHovered(mx, my)) return row.tooltip()
        }
        return null
    }

    /** Sidebar mark for [card]: tools for a planned feature, a lock while its control is disabled. */
    private fun navIcon(card: Card): () -> PixelIcon? = {
        when {
            card.planned != null -> PixelIcon.TOOLS
            card.row != null && !card.row.control.active -> PixelIcon.LOCK
            else -> null
        }
    }

    private fun drawCard(g: GuiGraphicsCompat, r: UiRect, card: Card) {
        val font = Minecraft.getInstance().font
        val lh = font.lineHeight
        g.fill(r.x, r.y, r.right, r.bottom, UiTheme.ROW_BG)

        // Header line: name, subtitle, badges on the left; control and reset on the right.
        val headerY = r.y + PAD / 2
        val row = card.row
        val textRight = if (row != null) {
            var rightEdge = r.right - PAD
            row.reset.place(UiRect(rightEdge - UiTheme.RESET_W, headerY, UiTheme.RESET_W, UiTheme.ROW_H))
            rightEdge -= UiTheme.RESET_W + 4
            val maxW = max(60, (r.w - PAD * 2) / 2)
            val control = row.control
            // Segmented mode pickers size to their labels; everything else gets the standard width.
            val controlW = if (control is ModeSlider<*>) min(control.preferredWidth(font), maxW) else min(UiTheme.CONTROL_W, maxW)
            if (isStacked(card, r.w)) {
                val lineW = r.w - PAD * 2
                val lineControlW = min((control as ModeSlider<*>).preferredWidth(font), lineW)
                control.place(UiRect(r.x + PAD, headerY + UiTheme.ROW_H + 2, lineControlW, UiTheme.ROW_H))
                rightEdge - 8
            } else {
                row.control.place(UiRect(rightEdge - controlW, headerY, controlW, UiTheme.ROW_H))
                rightEdge - controlW - 8
            }
        } else {
            r.right - PAD
        }

        val textY = headerY + (UiTheme.ROW_H - lh) / 2
        var x = r.x + PAD
        val label = translatableText(card.labelKey)
        val labelColor = if (row != null) UiTheme.TEXT_PRIMARY else UiTheme.TEXT_SECONDARY
        g.drawText(font, UiText.trim(font, label.string, (textRight - x).coerceAtLeast(0)), x, textY, labelColor, false)
        // The whole header line up to the control: the name alone is only a few pixels high and easy to miss.
        row?.labelHover = UiRect(r.x, headerY, textRight - r.x, UiTheme.ROW_H)
        x += font.width(label) + 6
        val subtitle = card.subtitleKey?.let { translatableText(it).string }
        if (card.novaAudio && WorldSpeakers.current != null) {
            x += drawNovaAudioBadge(g, font, x, textY, textRight, subtitle?.let { font.width(it) } ?: 0)
        }
        subtitle?.let { sub ->
            if (x + font.width(sub) <= textRight) {
                g.drawText(font, sub, x, textY, UiTheme.TEXT_SECONDARY, false)
                x += font.width(sub) + 6
            }
        }
        if (card.planned != null) {
            x += drawComingSoonBadge(g, x, textY, textRight)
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
        if (layout.stacked) y += UiTheme.ROW_H + 2
        for (line in layout.warnings) {
            g.drawText(font, line, r.x + PAD, y, UiTheme.TEXT_WARNING, false)
            y += lh + 1
        }
        if (layout.warnings.isNotEmpty()) y += 2
        if (layout.hints.isNotEmpty() && card.planned != null) {
            for (line in layout.hints) {
                g.drawText(font, line, r.x + PAD, y, UiTheme.TEXT_SECONDARY, false)
                y += lh + 1
            }
        } else if (layout.hints.isNotEmpty()) {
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
     * Draws the NOVA AUDIO badge at [x] and returns the width it takes up, gap included. In a tight
     * row it shrinks to its speaker if that keeps the subtitle ([subtitleW] wide) on the line.
     */
    private fun drawNovaAudioBadge(g: GuiGraphicsCompat, font: Font, x: Int, textY: Int, textRight: Int, subtitleW: Int): Int {
        val icon = PixelIcon.SPEAKER
        val iconW = icon.size + 6
        val fullW = iconW + 3 + font.width(NOVA_AUDIO_NAME)
        val room = textRight - x
        val withSubtitle = if (subtitleW > 0) 6 + subtitleW else 0
        val full = fullW + withSubtitle <= room || (iconW + withSubtitle > room && fullW <= room)
        val badgeW = if (full) fullW else iconW
        if (badgeW > room) return 0
        g.drawOutline(UiRect(x, textY - 2, badgeW, font.lineHeight + 3), UiTheme.NOVA_AUDIO)
        icon.draw(g, x + 3, textY + (font.lineHeight - 1 - icon.size) / 2, UiTheme.NOVA_AUDIO)
        if (full) g.drawText(font, NOVA_AUDIO_NAME, x + 3 + icon.size + 3, textY, UiTheme.NOVA_AUDIO, false)
        return badgeW + 6
    }

    /**
     * Word-wraps [line] to [maxW]. A line that fits keeps its mixed styles (bold names, colored
     * values); a longer one is re-flowed as plain text in the line's own base style.
     */
    private fun wrap(font: Font, line: Component, maxW: Int): List<Component> {
        if (maxW <= 0 || font.width(line) <= maxW) return listOf(line)
        return UiText.wrap(font, line.string, maxW, MAX_WRAPPED_LINES).map { literalText(it).withStyle(line.style) }
    }

    companion object {
        private const val PAD = 6
        private const val BOX_PAD = 4
        private const val MAX_WRAPPED_LINES = 6

        /** The add-on's name, the same in every language. */
        private const val NOVA_AUDIO_NAME = "NOVA AUDIO"

        private val TOOLS_ICON_SIZE = PixelIcon.TOOLS.size

        /** The color that marks a tooltip line as a warning. */
        internal val YELLOW: TextColor? = TextColor.fromLegacyFormat(ChatFormatting.YELLOW)

        /** A section heading: [title] in capitals and a line up to the right edge of [r]. */
        internal fun drawHeading(g: GuiGraphicsCompat, r: UiRect, title: String) {
            val font = Minecraft.getInstance().font
            val text = title.uppercase()
            g.drawText(font, text, r.x, r.y + 1, UiTheme.ACCENT, false)
            val ruleX = r.x + font.width(text) + 6
            val ruleY = r.y + 1 + font.lineHeight / 2
            if (ruleX < r.right) g.fill(ruleX, ruleY, r.right, ruleY + 1, UiTheme.PANEL_BORDER_DIM)
        }

        /** Width of the COMING SOON badge. */
        internal fun comingSoonBadgeWidth(): Int = TOOLS_ICON_SIZE + 3 + 6 +
            Minecraft.getInstance().font.width(ClientMessage.UI_BADGE_COMING_SOON.component().string.uppercase())

        /**
         * Draws the COMING SOON badge at [x] if it fits before [right], and returns the width it takes up, gap
         * included.
         */
        internal fun drawComingSoonBadge(g: GuiGraphicsCompat, x: Int, textY: Int, right: Int): Int {
            val font = Minecraft.getInstance().font
            val width = comingSoonBadgeWidth()
            if (x + width > right) return 0
            g.drawOutline(UiRect(x, textY - 2, width, font.lineHeight + 3), UiTheme.COMING_SOON)
            PixelIcon.TOOLS.draw(g, x + 3, textY + (font.lineHeight - 1 - TOOLS_ICON_SIZE) / 2, UiTheme.COMING_SOON)
            val badge = ClientMessage.UI_BADGE_COMING_SOON.component().string.uppercase()
            g.drawText(font, badge, x + 3 + TOOLS_ICON_SIZE + 3, textY, UiTheme.COMING_SOON, false)
            return width + 4
        }
    }
}
