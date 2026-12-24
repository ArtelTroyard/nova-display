package com.dreamdisplays.platform.client.ui.menu

import com.dreamdisplays.platform.client.compat.minecraft.text.literalText
import com.dreamdisplays.platform.client.ui.ClientMessage
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.drawText
import com.dreamdisplays.core.ui.UiRect
import com.dreamdisplays.platform.client.ui.kit.NOVA_MARK_H
import com.dreamdisplays.platform.client.ui.kit.NOVA_MARK_SPRITE
import com.dreamdisplays.platform.client.ui.kit.NOVA_MARK_W
import com.dreamdisplays.platform.client.ui.kit.UiTheme
import com.dreamdisplays.platform.client.ui.kit.drawPanelSprite
import com.dreamdisplays.util.UpdateCheck
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Style
import java.awt.Desktop
import java.net.URI
import kotlin.math.sin

/**
 * The N mark plus the "Nova Display ⚙ settings" title in the screen corner. Shows a bouncing update arrow when a newer
 * version exists and opens the GitHub releases page when clicked in that state.
 */
class ModTitleLabel {
    private val openedAtMs: Long = System.currentTimeMillis()
    private var hoverArea: UiRect? = null

    /**
     * Width in pixels of the label as last drawn (including the update arrow, when shown), so
     * callers can lay out other header content without overlapping it.
     */
    val occupiedWidth: Int get() = hoverArea?.w ?: 0

    /**
     * Draws the label (and the update arrow when applicable) at ([x], [y]).
     */
    fun draw(g: GuiGraphicsCompat, x: Int, y: Int) {
        val font = Minecraft.getInstance().font
        // "Nova Display ⚙ settings", as in the UI renders; the version moved to the menu's footer.
        val label = literalText("Nova Display")
            .append(literalText(" \u2699 ").withStyle(Style.EMPTY.withColor(UiTheme.ACCENT)))
            .append(ClientMessage.UI_TITLE_SETTINGS.component().withStyle(Style.EMPTY.withBold(true)))
        // The N mark sits left of the text, vertically centered on the font's line.
        val markY = y + (font.lineHeight - NOVA_MARK_H) / 2 - 1
        g.drawPanelSprite(UiRect(x, markY, NOVA_MARK_W, NOVA_MARK_H), NOVA_MARK_SPRITE)
        val textX = x + NOVA_MARK_W + MARK_GAP
        g.drawText(font, label, textX, y, UiTheme.TEXT_PRIMARY, true)

        val textW = font.width(label)
        var totalW = NOVA_MARK_W + MARK_GAP + textW
        if (UpdateCheck.shouldShowArrow()) {
            val t = ((System.currentTimeMillis() - openedAtMs) % 1800L) / 1800f
            var arrowYOffset = 0
            if (t < 0.25f) {
                val p = t / 0.25f
                arrowYOffset = (-sin(p * Math.PI) * 3.0).toInt()
            }
            val arrow = literalText(" ▲")
                .withStyle(Style.EMPTY.withColor(UiTheme.ACCENT_UPDATE))
            g.drawText(font, arrow, textX + textW, y + arrowYOffset, UiTheme.TEXT_PRIMARY, true)
            totalW += font.width(arrow)
        }
        hoverArea = UiRect(x, y - 1, totalW, font.lineHeight + 2)
    }

    /**
     * Opens the newest full release if an update arrow is shown and the click hits the label.
     */
    fun handleClick(mx: Int, my: Int): Boolean {
        if (!UpdateCheck.shouldShowArrow()) return false
        if (hoverArea?.contains(mx, my) != true) return false
        try {
            Desktop.getDesktop().browse(URI.create(LATEST_RELEASE_URL))
        } catch (_: Exception) {
        }
        return true
    }

    companion object {
        private const val MARK_GAP = 4
        private const val LATEST_RELEASE_URL = "https://github.com/ArtelTroyard/nova-display/releases/latest"
    }
}
