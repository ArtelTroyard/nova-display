// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.client.ui

import com.dreamdisplays.api.display.model.property.DisplayFacing
import com.dreamdisplays.api.playback.model.DisplayAccess
import com.dreamdisplays.core.protocol.common.packets.AdminDisplayDetail
import com.dreamdisplays.core.protocol.common.packets.AdminDisplayDetailRequest
import com.dreamdisplays.core.protocol.common.packets.AdminDisplayList
import com.dreamdisplays.core.protocol.common.packets.AdminDisplaySummary
import com.dreamdisplays.core.ui.ScrollBar
import com.dreamdisplays.core.ui.UiRect
import com.dreamdisplays.platform.client.DreamDisplaysInit
import com.dreamdisplays.platform.client.compat.minecraft.client.Screens
import com.dreamdisplays.platform.client.compat.minecraft.input.MouseButtons
import com.dreamdisplays.platform.client.ui.kit.NOVA_MARK_H
import com.dreamdisplays.platform.client.ui.kit.NOVA_MARK_SPRITE
import com.dreamdisplays.platform.client.ui.kit.NOVA_MARK_W
import com.dreamdisplays.platform.client.ui.kit.UiScreenBase
import com.dreamdisplays.platform.client.ui.kit.UiText
import com.dreamdisplays.platform.client.ui.kit.UiTheme
import com.dreamdisplays.platform.client.ui.kit.drawPanelSprite
import com.dreamdisplays.platform.client.ui.kit.drawScrollBar
import com.dreamdisplays.platform.client.ui.kit.requestScrollCursor
import com.dreamdisplays.platform.client.ui.widgets.TextButton
//? if <1.21.11 {
import com.dreamdisplays.platform.client.ui.enableScissorPoseAware
//?}
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.Font
//? if >=1.21.11 {
import net.minecraft.client.input.MouseButtonEvent
//?}
import net.minecraft.network.chat.CommonComponents
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * One display's details, opened by clicking its row on [AdminScreen] (#102): what it is and where,
 * what it plays, its settings and its whole queue. Read-only; Back or Escape returns to the list.
 *
 * The row's own [summary] shows at once. The rest comes from the server, which is asked again every
 * few seconds while the screen is open. An older server can't answer, and the screen says so.
 */
class AdminDetailScreen internal constructor(
    /** The listing to go back to; [AdminScreen.handle] swaps in a newer one. */
    internal var listing: AdminDisplayList,
    private val listScroll: Int,
    private val summary: AdminDisplaySummary,
) : UiScreenBase(ClientMessage.UI_ADMIN_TITLE.component()) {
    private var detail: AdminDisplayDetail? = null
    private var receivedAtMs: Long = 0
    private var requestedAtMs: Long = 0
    private var scrollOffset: Int = 0
    private var maxScroll: Int = 0
    private val scrollBar = ScrollBar()

    private val backButton = addUi(TextButton(CommonComponents.GUI_BACK) { onClose() })

    /** A label and its value; an empty [label] makes the value span the whole card. */
    private class Line(val label: String, val value: String, val color: Int = UiTheme.TEXT_PRIMARY)

    override fun minContentSize(): Pair<Int, Int> = 420 to 260

    override fun onClose() {
        Screens.setScreen(Minecraft.getInstance(), AdminScreen(listing, listScroll))
    }

    private fun requestIfDue() {
        if (!listing.hasDetails || detail?.found == false) return
        val now = System.currentTimeMillis()
        if (now - requestedAtMs < REFRESH_MS) return
        requestedAtMs = now
        DreamDisplaysInit.sendPacket(AdminDisplayDetailRequest(summary.id))
    }

    private fun accept(packet: AdminDisplayDetail) {
        if (packet.id != summary.id) return
        detail = packet
        receivedAtMs = System.currentTimeMillis()
    }

    override fun drawScreen(g: GuiGraphicsCompat, mouseX: Int, mouseY: Int, partialTick: Float) {
        requestIfDue()
        g.fill(0, 0, width, height, UiTheme.WINDOW_BG)
        val f = Minecraft.getInstance().font
        val pad = UiTheme.SCREEN_PADDING
        val panel = UiRect(pad, pad, width - pad * 2, height - pad * 2)
        g.drawPanelSprite(panel)

        val inner = panel.inset(UiTheme.PANEL_PADDING_X, UiTheme.PANEL_PADDING_Y)
        val headerH = UiTheme.CONTROL_BUTTON
        val backW = backButton.labelWidth(f)
        backButton.place(UiRect(inner.right - backW, inner.y, backW, headerH))
        val titleY = inner.y + (headerH - f.lineHeight) / 2
        g.drawPanelSprite(UiRect(inner.x, titleY + (f.lineHeight - NOVA_MARK_H) / 2 - 1, NOVA_MARK_W, NOVA_MARK_H), NOVA_MARK_SPRITE)
        val current = detail?.takeIf { it.found }?.summary ?: summary
        val titleX = inner.x + NOVA_MARK_W + 4
        g.drawText(
            f, UiText.trim(f, current.name.ifBlank { AdminScreen.locationOf(current) }, inner.right - backW - 8 - titleX),
            titleX, titleY, UiTheme.TEXT_PRIMARY, false,
        )

        val top = inner.y + headerH + 6
        val bottom = inner.bottom
        val note = when {
            !listing.hasDetails -> ClientMessage.UI_ADMIN_DETAIL_UNSUPPORTED
            detail == null -> ClientMessage.SUGGESTIONS_LOADING
            detail?.found == false -> ClientMessage.UI_ADMIN_DETAIL_GONE
            else -> null
        }

        // Side by side when there's room, else one below the other. Everything scrolls together.
        val wide = inner.w >= TWO_COLUMNS_W
        val bodyW = inner.w - ScrollBar.WIDTH - ScrollBar.GAP
        val colW = if (wide) (bodyW - UiTheme.PANEL_GAP) / 2 else bodyW
        val rightX = if (wide) inner.x + colW + UiTheme.PANEL_GAP else inner.x

        //? if >=1.21.11 {
        g.enableScissor(inner.x, top, inner.right, bottom)
        //?} else
        /*g.enableScissorPoseAware(inner.x, top, inner.right, bottom)*/
        var leftY = top - scrollOffset
        if (note != null) {
            for (line in UiText.wrap(f, note.component().string, bodyW, MAX_NOTE_LINES)) {
                g.drawText(f, line, inner.x, leftY, UiTheme.TEXT_WARNING, false)
                leftY += f.lineHeight + 1
            }
            leftY += 4
        }
        val cardsTop = leftY
        leftY = drawCard(g, f, inner.x, leftY, colW, ClientMessage.UI_SECTION_THIS_DISPLAY, displayLines(current))
        detail?.takeIf { it.found }?.let {
            leftY = drawCard(g, f, inner.x, leftY, colW, ClientMessage.UI_SECTION_AUDIO, audioLines(it))
        }
        var rightY = if (wide) cardsTop else leftY
        rightY = drawCard(g, f, rightX, rightY, colW, ClientMessage.UI_SECTION_VIDEO, videoLines(current))
        detail?.takeIf { it.found }?.let {
            rightY = drawCard(g, f, rightX, rightY, colW, ClientMessage.UI_SECTION_QUEUE, queueLines(it))
        }
        g.disableScissor()

        val viewportH = bottom - top
        val contentH = max(leftY, rightY) - UiTheme.PANEL_GAP + scrollOffset - top
        maxScroll = max(0, contentH - viewportH)
        scrollOffset = scrollOffset.coerceIn(0, maxScroll)
        scrollBar.layout(
            UiRect(inner.right - ScrollBar.WIDTH, top, ScrollBar.WIDTH, viewportH),
            viewportH, contentH, if (maxScroll > 0) scrollOffset.toDouble() / maxScroll else 0.0,
        )
        g.drawScrollBar(scrollBar)

        drawChildren(g, mouseX, mouseY, partialTick)
        g.requestScrollCursor(scrollBar, mouseX, mouseY)
    }

    private fun displayLines(s: AdminDisplaySummary): List<Line> {
        val d = detail?.takeIf { it.found }
        return listOfNotNull(
            Line(text(ClientMessage.UI_ADMIN_DETAIL_NAME), s.name.ifBlank { text(ClientMessage.UI_ADMIN_UNNAMED) }),
            Line(text(ClientMessage.UI_ADMIN_DETAIL_OWNER), s.ownerName.ifBlank { text(ClientMessage.UI_ADMIN_OWNER_UNKNOWN) }),
            Line(text(ClientMessage.UI_ADMIN_DETAIL_LOCATION), AdminScreen.locationOf(s)),
            d?.let { Line(text(ClientMessage.UI_ADMIN_DETAIL_SIZE), "${it.width} × ${it.height}, ${facingName(it.facing)}") },
            Line(text(ClientMessage.BUTTON_POWERED), onOff(s.powered)),
            Line(text(ClientMessage.BUTTON_LOOP), onOff(s.loop)),
            d?.let { Line(text(ClientMessage.BUTTON_ACCESS), accessName(it.access)) },
            Line(
                text(ClientMessage.UI_SECTION_SYNC_GROUP),
                when {
                    !s.linked -> text(ClientMessage.UI_ADMIN_NOT_LINKED)
                    s.linkedName.isBlank() -> text(ClientMessage.UI_ADMIN_LINKED)
                    else -> ClientMessage.UI_ADVANCED_LINKED_WITH.component(s.linkedName).string
                },
            ),
        )
    }

    /** The Audio range, and each speaker with who made it when the server has Nova Audio. */
    private fun audioLines(d: AdminDisplayDetail): List<Line> = buildList {
        add(Line(text(ClientMessage.BUTTON_AUDIO_RANGE), audioRangeText(d.audioRange)))
        if (!d.hasSpeakers) return@buildList
        if (d.speakers.isEmpty()) {
            add(Line(text(ClientMessage.UI_ADMIN_DETAIL_SPEAKERS), text(ClientMessage.UI_ADMIN_DETAIL_SPEAKERS_NONE)))
            return@buildList
        }
        for (speaker in d.speakers.sortedBy { it.place }) {
            val label = when (speaker.place) {
                0 -> ClientMessage.UI_ADMIN_DETAIL_SPEAKER_LEFT
                1 -> ClientMessage.UI_ADMIN_DETAIL_SPEAKER_RIGHT
                2 -> ClientMessage.UI_ADMIN_DETAIL_SPEAKER_REAR_LEFT
                3 -> ClientMessage.UI_ADMIN_DETAIL_SPEAKER_REAR_RIGHT
                else -> ClientMessage.UI_ADMIN_DETAIL_SPEAKERS
            }
            val maker = speaker.ownerName.ifBlank { text(ClientMessage.UI_ADMIN_OWNER_UNKNOWN) }
            add(Line(text(label), ClientMessage.UI_ADMIN_DETAIL_SPEAKER_BY.component("${speaker.x}, ${speaker.y}, ${speaker.z}", maker).string))
        }
        if (d.summary.linked) add(Line("", text(ClientMessage.UI_ADMIN_DETAIL_SPEAKERS_LINKED), UiTheme.TEXT_WARNING))
    }

    private fun videoLines(s: AdminDisplaySummary): List<Line> = listOfNotNull(
        VideoTitles.of(s.url)?.let { Line(text(ClientMessage.UI_ADMIN_DETAIL_TITLE), it) },
        Line(text(ClientMessage.UI_ADMIN_DETAIL_LINK), s.url.ifBlank { text(ClientMessage.UI_ADMIN_NO_VIDEO) }),
        Line(text(ClientMessage.BUTTON_SYNCHRONIZATION), AdminScreen.modeName(s.modeLabel)),
        detail?.takeIf { it.found && s.url.isNotBlank() }?.let { Line(text(ClientMessage.UI_ADMIN_DETAIL_POSITION), positionText(it)) },
    )

    private fun queueLines(d: AdminDisplayDetail): List<Line> =
        if (d.queue.isEmpty()) listOf(Line("", text(ClientMessage.UI_ADVANCED_QUEUE_EMPTY), UiTheme.TEXT_SECONDARY))
        else d.queue.mapIndexed { i, url -> Line("${i + 1}.", VideoTitles.of(url) ?: url) }

    /** The clock runs on between two replies of the server, as the display itself does. */
    private fun positionText(d: AdminDisplayDetail): String {
        if (d.positionMs < 0) return text(ClientMessage.UI_ADMIN_DETAIL_NO_CLOCK)
        val raw = if (d.paused) d.positionMs else d.positionMs + (System.currentTimeMillis() - receivedAtMs)
        val position = when {
            d.durationMs <= 0 -> raw
            d.summary.loop -> raw % d.durationMs
            else -> raw.coerceAtMost(d.durationMs)
        }
        val time = UiText.formatTime(position * NANOS_PER_MS)
        val whole = if (d.durationMs > 0) "$time / ${UiText.formatTime(d.durationMs * NANOS_PER_MS)}" else time
        return if (d.paused) "$whole (${text(ClientMessage.UI_ADMIN_DETAIL_PAUSED)})" else whole
    }

    /** Draws a card with its heading and [lines] at ([x], [y]); returns the y where the next one starts. */
    private fun drawCard(g: GuiGraphicsCompat, f: Font, x: Int, y: Int, w: Int, title: ClientMessage, lines: List<Line>): Int {
        val lh = f.lineHeight + 1
        val textX = x + CARD_PAD
        val textW = w - CARD_PAD * 2
        val labelW = (lines.maxOfOrNull { f.width(it.label) } ?: 0).coerceAtMost(textW / 2)
        val wrapped = lines.map { line ->
            line to UiText.wrapFully(f, line.value, if (line.label.isEmpty()) textW else textW - labelW - LABEL_GAP)
        }
        val h = CARD_PAD * 2 + lh + 3 + wrapped.sumOf { (_, value) -> value.size * lh + LINE_GAP } - LINE_GAP
        g.fill(x, y, x + w, y + h, UiTheme.ROW_BG)
        g.drawText(f, UiText.trim(f, text(title).uppercase(), textW), textX, y + CARD_PAD, UiTheme.ACCENT, false)
        var lineY = y + CARD_PAD + lh + 3
        for ((line, value) in wrapped) {
            g.drawText(f, UiText.trim(f, line.label, labelW), textX, lineY, UiTheme.TEXT_SECONDARY, false)
            val valueX = if (line.label.isEmpty()) textX else textX + labelW + LABEL_GAP
            for (part in value) {
                g.drawText(f, part, valueX, lineY, line.color, false)
                lineY += lh
            }
            lineY += LINE_GAP
        }
        return y + h + UiTheme.PANEL_GAP
    }

    /** Scrolls to where the bar was just moved. Returns [moved], so a missed bar passes the mouse on. */
    private fun followBar(moved: Boolean): Boolean {
        if (moved) scrollOffset = (scrollBar.position * maxScroll).roundToInt()
        return moved
    }

    //? if >=1.21.11 {
    override fun onMouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean =
        MouseButtons.isLeft(event.button()) && followBar(scrollBar.press(event.x(), event.y()))

    override fun onMouseDragged(event: MouseButtonEvent, dragX: Double, dragY: Double): Boolean =
        followBar(scrollBar.drag(event.y()))

    override fun onMouseReleased(event: MouseButtonEvent): Boolean = scrollBar.release()
    //?} else
    /*override fun onMouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean =
        button == 0 && followBar(scrollBar.press(mouseX, mouseY))

    override fun onMouseDragged(mouseX: Double, mouseY: Double, button: Int, dragX: Double, dragY: Double): Boolean =
        followBar(scrollBar.drag(mouseY))

    override fun onMouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean = scrollBar.release()*/

    override fun onMouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean {
        // drawScreen keeps the offset inside the content.
        scrollOffset = (scrollOffset - (scrollY * SCROLL_STEP).toInt()).coerceAtLeast(0)
        return true
    }

    companion object {
        private const val REFRESH_MS = 5_000L
        private const val NANOS_PER_MS = 1_000_000L
        private const val TWO_COLUMNS_W = 460
        private const val CARD_PAD = 6
        private const val LABEL_GAP = 8
        private const val LINE_GAP = 2
        private const val MAX_NOTE_LINES = 3
        private const val SCROLL_STEP = 24

        /** Shows [packet] when its display's details are still open. */
        fun handle(packet: AdminDisplayDetail) {
            (Screens.currentScreen(Minecraft.getInstance()) as? AdminDetailScreen)?.accept(packet)
        }

        private fun text(message: ClientMessage): String = message.component().string

        private fun onOff(on: Boolean): String = text(if (on) ClientMessage.MODE_POWERED_ON else ClientMessage.MODE_POWERED_OFF)

        private fun audioRangeText(blocks: Int): String =
            if (blocks < 0) text(ClientMessage.MODE_AUDIO_RANGE_AUTO)
            else ClientMessage.UI_ADMIN_DETAIL_BLOCKS.component(blocks).string

        private fun facingName(byte: Int): String = when (DisplayFacing.entries.firstOrNull { it.byte.toInt() == byte }) {
            DisplayFacing.NORTH -> text(ClientMessage.UI_ADMIN_DETAIL_FACING_NORTH)
            DisplayFacing.EAST -> text(ClientMessage.UI_ADMIN_DETAIL_FACING_EAST)
            DisplayFacing.SOUTH -> text(ClientMessage.UI_ADMIN_DETAIL_FACING_SOUTH)
            DisplayFacing.WEST -> text(ClientMessage.UI_ADMIN_DETAIL_FACING_WEST)
            DisplayFacing.UP -> text(ClientMessage.UI_ADMIN_DETAIL_FACING_UP)
            DisplayFacing.DOWN -> text(ClientMessage.UI_ADMIN_DETAIL_FACING_DOWN)
            null -> "?"
        }

        private fun accessName(wire: Int): String = when (DisplayAccess.entries.getOrNull(wire)) {
            DisplayAccess.EVERYONE -> text(ClientMessage.ACCESS_EVERYONE)
            DisplayAccess.REGION -> text(ClientMessage.ACCESS_REGION)
            DisplayAccess.LOCKED -> text(ClientMessage.ACCESS_LOCKED)
            DisplayAccess.STAFF -> text(ClientMessage.ACCESS_STAFF)
            null -> "?"
        }
    }
}
