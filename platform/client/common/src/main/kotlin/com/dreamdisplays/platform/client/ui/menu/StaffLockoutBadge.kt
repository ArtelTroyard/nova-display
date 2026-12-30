// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.client.ui.menu

import com.dreamdisplays.core.ui.UiRect
import com.dreamdisplays.platform.client.ui.ClientMessage
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.drawText
import com.dreamdisplays.platform.client.ui.kit.PixelIcon
import com.dreamdisplays.platform.client.ui.kit.UiTheme
import com.dreamdisplays.platform.client.ui.kit.drawOutline
import net.minecraft.ChatFormatting
import net.minecraft.client.gui.Font
import net.minecraft.network.chat.Component

/**
 * The aqua STAFF LOCKOUT badge with a padlock, drawn after a screen's title while the server-wide
 * change lockout is on. It only informs: the server refuses the changes.
 */
class StaffLockoutBadge {
    private var area: UiRect? = null

    /**
     * Draws the badge at [x] on the title line at [textY], or only its padlock when the text would
     * reach past [right]. Draws nothing while the lockout is off ([on]). Returns the x where the
     * badge ends, which is [x] when there is none.
     */
    fun draw(g: GuiGraphicsCompat, font: Font, x: Int, textY: Int, right: Int, on: Boolean): Int {
        area = null
        if (!on) return x
        val icon = PixelIcon.LOCK
        val iconW = icon.size + 6
        val text = ClientMessage.UI_BADGE_STAFF_LOCKOUT.component().string.uppercase()
        val fullW = iconW + 3 + font.width(text)
        val full = x + fullW <= right
        val badge = UiRect(x, textY - 2, if (full) fullW else iconW, font.lineHeight + 3)
        area = badge
        g.drawOutline(badge, UiTheme.STAFF_LOCKOUT)
        icon.draw(g, x + 3, textY + (font.lineHeight - 1 - icon.size) / 2, UiTheme.STAFF_LOCKOUT)
        if (full) g.drawText(font, text, x + 3 + icon.size + 3, textY, UiTheme.STAFF_LOCKOUT, false)
        return badge.right
    }

    /** What the lockout means, while the pointer is on the badge as last drawn. */
    fun hoverHint(mouseX: Int, mouseY: Int): List<Component>? {
        if (area?.contains(mouseX, mouseY) != true) return null
        return listOf(
            ClientMessage.UI_BADGE_STAFF_LOCKOUT.component().withStyle { it.withColor(ChatFormatting.WHITE).withBold(true) },
            ClientMessage.UI_BADGE_STAFF_LOCKOUT_HINT_1.component().withStyle { it.withColor(ChatFormatting.GRAY) },
            ClientMessage.UI_BADGE_STAFF_LOCKOUT_HINT_2.component().withStyle { it.withColor(ChatFormatting.GRAY) },
        )
    }
}
