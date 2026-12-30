// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.client.ui.menu

import com.dreamdisplays.core.ui.ScrollBar
import com.dreamdisplays.core.ui.UiRect
import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat
import com.dreamdisplays.platform.client.ui.kit.drawScrollBar
import kotlin.math.roundToInt

/**
 * A vertical list of blocks (section headings, setting cards, the video preview...) that scrolls
 * one whole block at a time.
 *
 * Only blocks that fit completely inside the area are drawn, so nothing is ever half-drawn over
 * the tab strip or the footer and no clipping is needed on any Minecraft version. A block that is
 * scrolled out of view, or filtered away, is told to hide its widgets through [Item.hide].
 */
class ScrollColumn {
    /**
     * One block.
     *
     * @param measure height in pixels for a given width.
     * @param draw draws the block and places its widgets into the given rect.
     * @param hide hides the block's widgets (called whenever the block isn't drawn this frame).
     * @param visible `false` drops the block from the list entirely (filtered, or hidden by state).
     */
    class Item(
        val measure: (width: Int) -> Int,
        val draw: (g: GuiGraphicsCompat, rect: UiRect) -> Unit,
        val hide: () -> Unit = {},
        val visible: () -> Boolean = { true },
    )

    var items: List<Item> = emptyList()

    private var first = 0

    /** The bar at the right edge; the menu forwards the mouse to it through [press], [drag] and [release]. */
    val scrollBar = ScrollBar()

    /** Position in the visible blocks of the furthest start the last frame allowed; 0 when all of them fit. */
    private var maxStart = 0

    /** Where the bar was dragged to. The thumb stays there while the list itself snaps to whole blocks. */
    private var draggedTo = 0.0

    /** Part of a wheel notch not scrolled yet: touchpads and fine wheels report less than 1 at a time. */
    private var wheelRest = 0.0

    /** Index (in [items]) of the topmost block drawn last frame, or -1 when nothing was drawn. */
    var firstDrawn: Int = -1
        private set

    /** Whether the last frame had blocks below the visible area. */
    var hasMoreBelow: Boolean = false
        private set

    private var lastArea: UiRect? = null

    /** The visible block indexes as of the last frame; [Item.visible] can't be re-read between frames. */
    private var lastShown: List<Int> = emptyList()

    /**
     * Whether every block fits into [area] at once, so there is nothing to scroll. Counts filtered
     * blocks too: the answer must not change while someone types in the settings search.
     */
    fun fitsWithoutScrolling(area: UiRect): Boolean {
        val contentW = area.w - ScrollBar.WIDTH - ScrollBar.GAP
        return items.sumOf { it.measure(contentW) + GAP } - GAP <= area.h
    }

    /** Draws as many whole blocks as fit into [area], starting at the scroll position. */
    fun render(g: GuiGraphicsCompat, area: UiRect) {
        lastArea = area
        val contentW = area.w - ScrollBar.WIDTH - ScrollBar.GAP
        // Read every block's visibility before any block hides its widgets: a hidden control would
        // otherwise make its own card look filtered away.
        val shown = items.indices.filter { items[it].visible() }
        lastShown = shown
        items.indices.filter { it !in shown }.forEach { items[it].hide() }
        if (shown.isEmpty()) {
            firstDrawn = -1
            hasMoreBelow = false
            scrollBar.hide()
            return
        }

        // Never scroll so far that the area ends up half empty: find the last start position from
        // which the remaining blocks still fill the area.
        val heights = shown.associateWith { items[it].measure(contentW) }
        maxStart = shown.size - 1
        var fill = 0
        for (pos in shown.indices.reversed()) {
            fill += heights.getValue(shown[pos]) + GAP
            if (fill - GAP > area.h) break
            maxStart = pos
        }
        var startPos = shown.indexOfFirst { it >= first }.let { if (it < 0) shown.size - 1 else it }
        startPos = startPos.coerceAtMost(maxStart)
        first = shown[startPos]

        var y = area.y
        var lastDrawnPos = startPos - 1
        // Once a block doesn't fit, everything after it waits for the next scroll step too: drawing a
        // smaller later block in its place would silently skip the big one (the video search strip
        // vanished this way on short windows).
        var full = false
        for ((pos, index) in shown.withIndex()) {
            val item = items[index]
            val h = heights.getValue(index)
            if (pos < startPos || full || y + h > area.bottom) {
                // A first block taller than the whole area is skipped as before, so the column
                // never ends up empty.
                if (pos > startPos && !full && y + h > area.bottom) full = true
                item.hide()
                continue
            }
            item.draw(g, UiRect(area.x, y, contentW, h))
            y += h + GAP
            lastDrawnPos = pos
        }
        firstDrawn = if (lastDrawnPos >= startPos) shown[startPos] else -1
        hasMoreBelow = lastDrawnPos < shown.size - 1

        val barPosition = when {
            maxStart == 0 -> 0.0
            (draggedTo * maxStart).roundToInt() == startPos -> draggedTo
            else -> startPos.toDouble() / maxStart
        }
        draggedTo = barPosition
        scrollBar.layout(
            UiRect(area.right - ScrollBar.WIDTH, area.y, ScrollBar.WIDTH, area.h),
            area.h, if (maxStart == 0) 0 else heights.values.sumOf { it + GAP } - GAP, barPosition,
        )
        g.drawScrollBar(scrollBar)
    }

    /** Left mouse button down. Returns false when it missed the scroll bar. */
    fun press(mouseX: Double, mouseY: Double): Boolean = scrollBar.press(mouseX, mouseY).also { if (it) followBar() }

    /** Mouse moved with the button held. Returns false when the scroll bar isn't held. */
    fun drag(mouseY: Double): Boolean = scrollBar.drag(mouseY).also { if (it) followBar() }

    /** Mouse button up. Returns true if the scroll bar was held. */
    fun release(): Boolean = scrollBar.release()

    private fun followBar() {
        draggedTo = scrollBar.position
        first = lastShown[(draggedTo * maxStart).roundToInt()]
    }

    /**
     * Scrolls by [notches] of the mouse wheel, one block each (positive = down). Returns false if the
     * mouse isn't over the column.
     */
    fun scroll(mouseX: Int, mouseY: Int, notches: Double): Boolean {
        val area = lastArea ?: return false
        if (!area.contains(mouseX, mouseY)) return false
        val shown = lastShown
        if (shown.isEmpty()) return true
        if (wheelRest * notches < 0) wheelRest = 0.0
        wheelRest += notches
        val steps = wheelRest.toInt()
        wheelRest -= steps
        if (steps == 0) return true
        val pos = shown.indexOfFirst { it >= first }.let { if (it < 0) 0 else it }
        val target = (pos + steps).coerceIn(0, shown.size - 1)
        // Scrolling down stops once the last block is on screen (render clamps the same way).
        if (steps > 0 && !hasMoreBelow) return true
        first = shown[target]
        return true
    }

    /** Scrolls so the block at [index] is the topmost one (as far as the list allows). */
    fun scrollTo(index: Int) {
        first = index.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    }

    /** Jumps back to the top (e.g. when the settings search text changes). */
    fun reset() {
        first = 0
    }

    companion object {
        /** Vertical gap between blocks. */
        const val GAP = 6
    }
}
