// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.client.ui

import com.dreamdisplays.api.playback.model.PlaybackMode
import com.dreamdisplays.core.protocol.common.packets.AdminDeleteDisplay
import com.dreamdisplays.core.protocol.common.packets.AdminDisplayList
import com.dreamdisplays.core.protocol.common.packets.AdminDisplaySummary
import com.dreamdisplays.core.protocol.common.packets.AdminSetAllPowered
import com.dreamdisplays.core.protocol.common.packets.AdminSetLockout
import com.dreamdisplays.core.protocol.common.packets.AdminSetLoop
import com.dreamdisplays.core.protocol.common.packets.AdminSetPowered
import com.dreamdisplays.core.protocol.common.packets.DreamPacket
import com.dreamdisplays.core.ui.ScrollBar
import com.dreamdisplays.core.ui.UiRect
import com.dreamdisplays.platform.client.DreamDisplaysInit
import com.dreamdisplays.platform.client.compat.minecraft.client.Screens
import com.dreamdisplays.platform.client.compat.minecraft.input.MouseButtons
import com.dreamdisplays.platform.client.compat.minecraft.sound.buttonClickUiSound
import com.dreamdisplays.platform.client.ui.kit.UiScreenBase
import com.dreamdisplays.platform.client.ui.kit.UiText
import com.dreamdisplays.platform.client.ui.kit.UiTheme
import com.dreamdisplays.platform.client.ui.kit.NOVA_MARK_H
import com.dreamdisplays.platform.client.ui.kit.NOVA_MARK_SPRITE
import com.dreamdisplays.platform.client.ui.kit.NOVA_MARK_W
import com.dreamdisplays.platform.client.ui.kit.drawPanelSprite
import com.dreamdisplays.platform.client.runtime.ClientState
import com.dreamdisplays.platform.client.ui.menu.StaffLockoutBadge
import com.dreamdisplays.platform.client.ui.kit.drawScrollBar
import com.dreamdisplays.platform.client.ui.kit.requestScrollCursor
import com.dreamdisplays.platform.client.ui.widgets.IconButton
import com.dreamdisplays.platform.client.ui.widgets.TextButton
import com.dreamdisplays.platform.client.ui.widgets.ToggleSwitch
//? if <1.21.11 {
import com.dreamdisplays.platform.client.ui.enableScissorPoseAware
//?}
//? if >=1.21.11 {
import com.mojang.blaze3d.platform.cursor.CursorTypes
import net.minecraft.client.input.MouseButtonEvent
//?}
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The server-wide Admin screen, opened by `/display admin` (operators only -- gated server-side on
 * [com.dreamdisplays.core.server.config.ServerConfigModel.PermissionsSection.deleteOthers]): a
 * scrollable list of every display currently loaded on the server, with a per-row Powered / Loop
 * toggle and Delete button, plus a bulk "Enable all" / "Disable all" action. Unlike the per-display
 * menu, every row-level action here bypasses the usual physical-proximity check server-side -- this
 * screen manages the whole server, not just nearby displays.
 *
 * The whole screen is simply rebuilt (via [handle]) every time a fresh [AdminDisplayList] arrives --
 * on open, and again after every action the admin takes -- rather than patching individual widgets
 * in place, which is simpler; only the scroll position carries over.
 *
 * The switch in the title line is the server-wide lockout: while it is on, only staff may place,
 * change or delete displays.
 *
 * Clicking a row opens [AdminDetailScreen] for that display.
 */
class AdminScreen internal constructor(
    private val listing: AdminDisplayList,
    /** Row at the top of the list; the list scrolls by whole rows, like the display menu's tabs. */
    private var firstRow: Int = 0,
) : UiScreenBase(ClientMessage.UI_ADMIN_TITLE.component()) {

    private class Row(
        val summary: AdminDisplaySummary,
        val powered: ToggleSwitch,
        val loop: ToggleSwitch,
        val delete: IconButton,
    ) {
        /**
         * Whether the row is inside the scroll viewport this frame. Drives its widgets' visibility,
         * so a row scrolled out of view can't be clicked through the panel's edges.
         */
        var inViewport: Boolean = false

        /** Where the row's text was drawn this frame: clicking it opens the details. Null when out of view. */
        var textArea: UiRect? = null

        init {
            val inView = { inViewport }
            powered.visibleWhen = inView
            loop.visibleWhen = inView
            delete.visibleWhen = inView
        }

        private val location: String = locationOf(summary)

        /** What the display is: its name (or place, when it has none), its owner and its Sync Group partner. */
        val title: Label = Label(
            [
                summary.name.ifBlank { location },
                summary.ownerName.ifBlank { ClientMessage.UI_ADMIN_OWNER_UNKNOWN.component().string },
                when {
                    !summary.linked -> ClientMessage.UI_ADMIN_NOT_LINKED.component().string
                    // An older server only says that there is a partner, not which one.
                    summary.linkedName.isBlank() -> ClientMessage.UI_ADMIN_LINKED.component().string
                    else -> ClientMessage.UI_ADVANCED_LINKED_WITH.component(summary.linkedName).string
                },
            ],
        )

        /**
         * Where it is and what it plays. The mode is spelled out as the playback mode, because a
         * bare "SYNCED" read as "linked with another display".
         */
        val details: Label = Label(
            [
                if (summary.name.isBlank()) ClientMessage.UI_ADMIN_UNNAMED.component().string else location,
                ClientMessage.UI_ADMIN_MODE.component(modeName(summary.modeLabel)).string,
                summary.url.ifBlank { ClientMessage.UI_ADMIN_NO_VIDEO.component().string },
            ],
        )
    }

    /**
     * One line of a row, built once: a row's summary is an immutable snapshot and the whole screen is
     * rebuilt whenever a fresh listing arrives, so this can never go stale.
     */
    private class Label(parts: List<String>) {
        private val text: String = parts.joinToString("  •  ")
        private var trimmedWidth: Int = -1
        private var trimmedText: String = ""

        /**
         * [text] trimmed to [maxW] pixels, memoized on the width it was computed for.
         *
         * [UiText.trim] walks the label a code point at a time and re-measures the whole prefix at
         * each step, so its cost grows with the square of the label length -- and these are among
         * the longest labels in the UI. Recomputing that for every visible row on every frame, when
         * neither the text nor the width has changed, was pure waste; it now only runs when the row
         * is first drawn or the panel is resized.
         */
        fun trimmed(font: Font, maxW: Int): String {
            if (trimmedWidth != maxW) {
                trimmedText = UiText.trim(font, text, maxW)
                trimmedWidth = maxW
            }
            return trimmedText
        }
    }

    private val rows: List<Row> = listing.displays.map { d ->
        Row(
            summary = d,
            powered = addUi(ToggleSwitch(
                value = { d.powered },
                onToggle = { send(AdminSetPowered(d.id, it)) },
            )),
            loop = addUi(ToggleSwitch(
                value = { d.loop },
                onToggle = { send(AdminSetLoop(d.id, it)) },
            )),
            delete = addUi(IconButton(
                icon = { IconButton.modIcon("delete") },
                sprites = IconButton.RED_SPRITES,
            ) {
                confirmDelete(d.linked, onCancel = ::reopen) {
                    reopen()
                    send(AdminDeleteDisplay(d.id))
                }
            }),
        )
    }

    /** Back to the same listing. A new screen, because this one's widgets are only added once. */
    private fun reopen() = Screens.setScreen(Minecraft.getInstance(), AdminScreen(listing, firstRow))

    private val enableAllButton = addUi(
        TextButton(ClientMessage.UI_ADMIN_ENABLE_ALL.component()) { send(AdminSetAllPowered(true)) }
    )
    private val disableAllButton = addUi(
        TextButton(ClientMessage.UI_ADMIN_DISABLE_ALL.component()) { send(AdminSetAllPowered(false)) }
    )

    /** The server-wide lockout (#138); hidden when the server is older than it. */
    private val lockoutSwitch = addUi(ToggleSwitch(
        value = ::lockoutOn,
        onToggle = { send(AdminSetLockout(it)) },
    )).also { it.visibleWhen = { listing.hasLockout } }

    private val lockoutBadge = StaffLockoutBadge()

    /**
     * Whether the lockout is on right now. The server tells every player, so this follows a change
     * made elsewhere while the screen is open; a server older than that only says so in the listing.
     */
    private fun lockoutOn(): Boolean = ClientState.current.lockout ?: listing.lockout

    private var viewportTop: Int = 0
    private var viewportBottom: Int = 0
    /** Furthest [firstRow]; the list then ends exactly at its last row. 0 when every row fits. */
    private var maxFirstRow: Int = 0
    private val scrollBar = ScrollBar()

    override fun minContentSize(): Pair<Int, Int> = MIN_CONTENT_W to MIN_CONTENT_H

    override fun drawScreen(g: GuiGraphicsCompat, mouseX: Int, mouseY: Int, partialTick: Float) {
        // Opaque, like the display menu: the world no longer shows around the panel.
        g.fill(0, 0, width, height, UiTheme.WINDOW_BG)
        val f = Minecraft.getInstance().font

        val panel = UiRect(
            UiTheme.SCREEN_PADDING, UiTheme.SCREEN_PADDING,
            width - UiTheme.SCREEN_PADDING * 2, height - UiTheme.SCREEN_PADDING * 2,
        )
        // Panel with the N mark ahead of the title, matching the display menu's header.
        g.drawPanelSprite(panel)
        val titleX = panel.x + UiTheme.PANEL_PADDING_X
        val titleY = panel.y + UiTheme.PANEL_PADDING_Y
        g.drawPanelSprite(
            UiRect(titleX, titleY + (f.lineHeight - NOVA_MARK_H) / 2 - 1, NOVA_MARK_W, NOVA_MARK_H),
            NOVA_MARK_SPRITE,
        )
        g.drawText(
            f, ClientMessage.UI_ADMIN_TITLE.component().string,
            titleX + NOVA_MARK_W + 4, titleY, UiTheme.TEXT_PRIMARY, false,
        )
        if (listing.hasLockout) {
            val titleRight = titleX + NOVA_MARK_W + 4 + f.width(ClientMessage.UI_ADMIN_TITLE.component())
            drawLockout(g, f, titleRight, panel.right - UiTheme.PANEL_PADDING_X, titleY)
        }

        val innerX = panel.x + UiTheme.PANEL_PADDING_X
        val innerW = panel.w - UiTheme.PANEL_PADDING_X * 2
        val headerY = panel.y + UiTheme.PANEL_PADDING_Y + f.lineHeight + 6
        placeHeaderButtons(f, innerX, innerW, headerY)
        val countText = ClientMessage.UI_ADMIN_COUNT.component(rows.size).string
        val countMaxW = (enableAllButton.x - 8 - innerX).coerceAtLeast(0)
        g.drawText(
            f, UiText.trim(f, countText, countMaxW),
            innerX, headerY + (UiTheme.CONTROL_BUTTON - f.lineHeight) / 2, UiTheme.TEXT_SECONDARY, false,
        )

        // Footer: how this screen was opened and what its actions reach.
        val footerLines = UiText.wrap(f, ClientMessage.UI_ADMIN_ROW_HINT.component().string + " " + ClientMessage.UI_ADMIN_FOOTER.component().string, innerW, MAX_FOOTER_LINES)
        val footerY = panel.bottom - UiTheme.PANEL_PADDING_Y - footerLines.size * (f.lineHeight + 1) + 1
        for ((i, line) in footerLines.withIndex()) {
            g.drawText(f, line, innerX, footerY + i * (f.lineHeight + 1), UiTheme.TEXT_SECONDARY, false)
        }

        val columnsY = headerY + UiTheme.CONTROL_BUTTON + 6
        viewportTop = columnsY + f.lineHeight + 4
        viewportBottom = footerY - 6

        if (rows.isEmpty()) {
            g.drawText(f, ClientMessage.UI_ADMIN_EMPTY.component().string, innerX, viewportTop, UiTheme.TEXT_SECONDARY, false)
            drawChildren(g, mouseX, mouseY, partialTick)
            drawLockoutHint(g, mouseX, mouseY)
            return
        }

        val viewportH = viewportBottom - viewportTop
        val contentH = rows.size * (ROW_H + UiTheme.ROW_GAP) - UiTheme.ROW_GAP
        val maxOff = max(0, contentH - viewportH)
        val step = ROW_H + UiTheme.ROW_GAP
        // Rounded, so the last step, which ends at the last row, is never just a few pixels.
        maxFirstRow = if (maxOff > 0) max(1, (maxOff.toDouble() / step).roundToInt()) else 0
        firstRow = firstRow.coerceIn(0, maxFirstRow)
        val scrollOffset = if (firstRow == maxFirstRow) maxOff else firstRow * step
        // The rows end before the scrollbar, so the Delete buttons no longer cover it.
        val rowW = if (maxOff > 0) innerW - ScrollBar.WIDTH - ScrollBar.GAP else innerW

        // Column captions: the rows' first line on the left, and one over each control (#123).
        g.drawText(
            f, UiText.trim(f, ClientMessage.UI_ADMIN_COLUMNS.component().string, rowW - CONTROLS_W - 12),
            innerX + 6, columnsY, UiTheme.TEXT_SECONDARY, false,
        )
        val right = innerX + rowW
        caption(g, f, ClientMessage.UI_ADMIN_COL_DELETE, right - DELETE_W, DELETE_W, columnsY)
        caption(g, f, ClientMessage.UI_ADMIN_COL_LOOP, right - DELETE_W - 4 - SWITCH_W, SWITCH_W, columnsY)
        caption(g, f, ClientMessage.UI_ADMIN_COL_POWERED, right - DELETE_W - 8 - SWITCH_W * 2, SWITCH_W, columnsY)

        //? if >=1.21.11 {
        g.enableScissor(innerX, viewportTop, innerX + innerW, viewportBottom)
        //?} else
        /*g.enableScissorPoseAware(innerX, viewportTop, innerX + innerW, viewportBottom)*/
        var rowY = viewportTop - scrollOffset
        for (row in rows) {
            val visible = rowY + ROW_H >= viewportTop && rowY <= viewportBottom
            // Switches and the delete button draw after the scissor is lifted, so they only show on
            // rows that fit whole: a cut-off last row used to draw its controls over the footer.
            row.inViewport = rowY >= viewportTop && rowY + ROW_H <= viewportBottom
            // syncState() already ran for this frame, so apply it now rather than one frame late.
            row.powered.syncVisibility()
            row.loop.syncVisibility()
            row.delete.syncVisibility()
            row.textArea = null
            if (visible) drawRow(g, f, row, innerX, rowY, rowW, mouseX, mouseY)
            rowY += ROW_H + UiTheme.ROW_GAP
        }
        g.disableScissor()

        scrollBar.layout(
            UiRect(innerX + innerW - ScrollBar.WIDTH, viewportTop, ScrollBar.WIDTH, viewportH),
            viewportH, contentH, scrollBar.positionAt(firstRow, maxFirstRow),
        )
        g.drawScrollBar(scrollBar)

        drawChildren(g, mouseX, mouseY, partialTick)
        drawLockoutHint(g, mouseX, mouseY)
        g.requestScrollCursor(scrollBar, mouseX, mouseY)
    }

    private fun drawLockoutHint(g: GuiGraphicsCompat, mouseX: Int, mouseY: Int) {
        lockoutBadge.hoverHint(mouseX, mouseY)?.let { showTooltip(g, it, mouseX, mouseY) }
    }

    /**
     * The rest of the title line, between the title's end ([left]) and [right]: the lockout badge
     * while it is on, then the switch and its label, right-aligned. The badge shrinks to its
     * padlock before the label has to be cut.
     */
    private fun drawLockout(g: GuiGraphicsCompat, f: Font, left: Int, right: Int, y: Int) {
        val on = lockoutOn()
        val slot = UiRect(right - LOCKOUT_SWITCH_W, y + (f.lineHeight - LOCKOUT_SWITCH_H) / 2, LOCKOUT_SWITCH_W, LOCKOUT_SWITCH_H)
        lockoutSwitch.place(slot)
        val text = ClientMessage.UI_ADMIN_LOCKOUT.component().string
        val badgeEnd = lockoutBadge.draw(g, f, left + 8, y, slot.x - 6 - f.width(text) - LOCKOUT_GAP, on)
        val label = UiText.trim(f, text, slot.x - 6 - badgeEnd - LOCKOUT_GAP)
        val color = if (on) UiTheme.TEXT_WARNING else UiTheme.TEXT_SECONDARY
        g.drawText(f, label, slot.x - 6 - f.width(label), y, color, false)
    }

    private fun placeHeaderButtons(f: Font, innerX: Int, innerW: Int, y: Int) {
        val btnH = UiTheme.CONTROL_BUTTON
        var x = innerX + innerW
        val disableW = disableAllButton.labelWidth(f)
        x -= disableW
        disableAllButton.place(UiRect(x, y, disableW, btnH))
        x -= 6
        val enableW = enableAllButton.labelWidth(f)
        x -= enableW
        enableAllButton.place(UiRect(x, y, enableW, btnH))
    }

    private fun drawRow(g: GuiGraphicsCompat, f: Font, row: Row, x: Int, y: Int, w: Int, mouseX: Int, mouseY: Int) {
        g.fill(x, y, x + w, y + ROW_H, UiTheme.ROW_BG)
        val top = y.coerceAtLeast(viewportTop)
        val area = UiRect(x, top, w - CONTROLS_W, (y + ROW_H).coerceAtMost(viewportBottom) - top)
        row.textArea = area
        if (area.contains(mouseX, mouseY)) {
            g.fill(x, y, x + w, y + ROW_H, UiTheme.HOVER_FILL)
            //? if >=1.21.11 {
            g.requestCursor(CursorTypes.POINTING_HAND)
            //?}
        }

        val textW = (w - CONTROLS_W - 12).coerceAtLeast(20)
        g.drawText(f, row.title.trimmed(f, textW), x + 6, y + 4, UiTheme.TEXT_PRIMARY, false)
        g.drawText(f, row.details.trimmed(f, textW), x + 6, y + 6 + f.lineHeight, UiTheme.TEXT_SECONDARY, false)

        var rightEdge = x + w
        val btn = UiTheme.CONTROL_BUTTON
        row.delete.place(UiRect(rightEdge - (DELETE_W + btn) / 2, y + (ROW_H - btn) / 2, btn, btn))
        rightEdge -= DELETE_W + 4
        row.loop.place(UiRect(rightEdge - SWITCH_W, y, SWITCH_W, ROW_H))
        rightEdge -= SWITCH_W + 4
        row.powered.place(UiRect(rightEdge - SWITCH_W, y, SWITCH_W, ROW_H))
    }

    /** A column caption centered over a control slot [w] wide starting at [x]. */
    private fun caption(g: GuiGraphicsCompat, f: Font, key: ClientMessage, x: Int, w: Int, y: Int) {
        val text = key.component().string.uppercase()
        g.drawText(f, text, x + (w - f.width(text)) / 2, y, UiTheme.TEXT_SECONDARY, false)
    }

    /** Scrolls to where the bar was just moved. Returns [moved], so a missed bar passes the mouse on. */
    private fun followBar(moved: Boolean): Boolean {
        if (moved) firstRow = scrollBar.stepAt(maxFirstRow)
        return moved
    }

    /** Opens the details of the display whose row text is under ([mx], [my]). */
    private fun openDetailsAt(mx: Double, my: Double): Boolean {
        val row = rows.firstOrNull { it.textArea?.contains(mx.toInt(), my.toInt()) == true } ?: return false
        val mc = Minecraft.getInstance()
        mc.soundManager.play(buttonClickUiSound(1f))
        Screens.setScreen(mc, AdminDetailScreen(listing, firstRow, row.summary))
        return true
    }

    //? if >=1.21.11 {
    override fun onMouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean =
        MouseButtons.isLeft(event.button()) &&
            (followBar(scrollBar.press(event.x(), event.y())) || openDetailsAt(event.x(), event.y()))

    override fun onMouseDragged(event: MouseButtonEvent, dragX: Double, dragY: Double): Boolean =
        followBar(scrollBar.drag(event.y()))

    override fun onMouseReleased(event: MouseButtonEvent): Boolean = scrollBar.release()
    //?} else
    /*override fun onMouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean =
        button == 0 && (followBar(scrollBar.press(mouseX, mouseY)) || openDetailsAt(mouseX, mouseY))

    override fun onMouseDragged(mouseX: Double, mouseY: Double, button: Int, dragX: Double, dragY: Double): Boolean =
        followBar(scrollBar.drag(mouseY))

    override fun onMouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean = scrollBar.release()*/

    override fun onMouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean {
        if (mouseY < viewportTop || mouseY > viewportBottom) return false
        if (scrollY == 0.0) return true
        // drawScreen keeps the row inside the list.
        firstRow += if (scrollY < 0) 1 else -1
        return true
    }

    private fun send(packet: DreamPacket) {
        DreamDisplaysInit.sendPacket(packet)
    }

    companion object {
        /** Slot width of a row's Powered / Loop switch: wide enough for a captioned track. */
        private const val SWITCH_W = 44

        /** Slot width of the Delete column: wide enough for its caption. */
        private const val DELETE_W = 40
        private const val CONTROLS_W = SWITCH_W * 2 + DELETE_W + 8

        /** Height of a row: two lines of text. */
        private const val ROW_H = 28
        private const val MAX_FOOTER_LINES = 3

        private const val LOCKOUT_SWITCH_W = 26
        private const val LOCKOUT_SWITCH_H = 18

        /** Least room between the lockout badge (or the title) and the switch's label. */
        private const val LOCKOUT_GAP = 8
        private const val MIN_CONTENT_W = 420
        private const val MIN_CONTENT_H = 260

        /** The menu's own name for a playback mode, or the raw value for one this version doesn't know. */
        internal fun modeName(mode: String): String = when (mode) {
            PlaybackMode.LOCAL.name -> ClientMessage.MODE_LOCAL
            PlaybackMode.SYNCED.name -> ClientMessage.MODE_SYNCED
            PlaybackMode.WATCH_PARTY.name -> ClientMessage.MODE_WATCH_PARTY
            PlaybackMode.BROADCAST.name -> ClientMessage.MODE_BROADCAST
            else -> null
        }?.component()?.string ?: mode

        /**
         * Opens or refreshes the Admin screen with [packet]'s listing -- always rebuilds the whole
         * screen from scratch rather than patching it in place (see the class doc).
         */
        fun handle(packet: AdminDisplayList) {
            val mc = Minecraft.getInstance()
            when (val current = Screens.currentScreen(mc)) {
                // The reply to a switch flipped just before a row was clicked: keep the details open.
                is AdminDetailScreen -> current.listing = packet
                is AdminScreen -> Screens.setScreen(mc, AdminScreen(packet, current.firstRow))
                else -> Screens.setScreen(mc, AdminScreen(packet))
            }
        }

        /** "world (x, y, z)". */
        internal fun locationOf(d: AdminDisplaySummary): String = "${d.world} (${d.x}, ${d.y}, ${d.z})"
    }
}
