// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.core.ui

import kotlin.math.roundToInt

/**
 * A vertical scroll bar's geometry and mouse handling, without any drawing.
 *
 * The owner calls [layout] every frame and forwards the mouse. After a [press] or [drag] that returns
 * `true`, it reads [position] and scrolls there. While the button is held only the mouse's height
 * counts, so the pointer may leave the bar sideways.
 */
class ScrollBar {
    /** The bar's track as of the last [layout]. */
    var track: UiRect = NO_TRACK
        private set

    var thumbLength: Int = 0
        private set

    /** Scroll position from 0 (top) to 1 (bottom). */
    var position: Double = 0.0
        private set

    var isDragging: Boolean = false
        private set

    /** Distance from the thumb's top to the spot it is held at. */
    private var heldAt = 0.0

    /** `false` while everything fits, so there is nothing to scroll. */
    val isShown: Boolean get() = track.h > thumbLength

    private val travel: Int get() = track.h - thumbLength

    val thumbY: Int get() = track.y + (position * travel).roundToInt()

    /**
     * Places the bar on [track] for [contentH] pixels of content of which [viewportH] are visible,
     * scrolled to [position]. Hides it, and lets go of it, when the content fits.
     */
    fun layout(track: UiRect, viewportH: Int, contentH: Int, position: Double) {
        if (contentH <= viewportH || track.h <= MIN_THUMB_H) {
            hide()
            return
        }
        this.track = track
        thumbLength = (track.h.toLong() * viewportH / contentH).toInt().coerceIn(MIN_THUMB_H, track.h - 1)
        this.position = position.coerceIn(0.0, 1.0)
    }

    fun hide() {
        track = NO_TRACK
        thumbLength = 0
        isDragging = false
    }

    /** Whether the mouse can grab the bar at ([x], [y]): on it, or a few pixels beside it. */
    fun isOver(x: Double, y: Double): Boolean =
        isShown && x >= track.x - GRAB_LEFT && x < track.right + GRAB_RIGHT && y >= track.y && y < track.bottom

    /**
     * Left mouse button down. The thumb is held where it was grabbed; on the empty track it first
     * comes to the mouse. Returns `false` when the press missed the bar.
     */
    fun press(x: Double, y: Double): Boolean {
        if (!isOver(x, y)) return false
        isDragging = true
        val onThumb = y - thumbY
        if (onThumb >= 0 && onThumb < thumbLength) {
            // Measured from the exact position, not the drawn pixel, so grabbing never nudges it.
            heldAt = y - track.y - position * travel
        } else {
            heldAt = thumbLength / 2.0
            drag(y)
        }
        return true
    }

    /** Mouse moved to height [y] with the button held. Returns `false` when the bar isn't held. */
    fun drag(y: Double): Boolean {
        if (!isDragging) return false
        position = ((y - heldAt - track.y) / travel).coerceIn(0.0, 1.0)
        return true
    }

    /** Mouse button up. Returns `true` if the bar was held. */
    fun release(): Boolean = isDragging.also { isDragging = false }

    /** The step nearest to [position], for content that scrolls in [steps] steps instead of by pixels. */
    fun stepAt(steps: Int): Int = (position * steps).roundToInt()

    /**
     * Position to lay the bar out at while the content is on [step] of [steps]. A bar dragged to somewhere
     * between two steps stays there, so the thumb moves evenly while the content snaps.
     */
    fun positionAt(step: Int, steps: Int): Double = when {
        steps <= 0 -> 0.0
        stepAt(steps) == step -> position
        else -> step.toDouble() / steps
    }

    companion object {
        /** Width of the drawn bar. */
        const val WIDTH = 5

        /** Room between the content and the bar; counts as part of the bar for the mouse. */
        const val GAP = 3

        private const val GRAB_LEFT = GAP
        private const val GRAB_RIGHT = 4
        private const val MIN_THUMB_H = 20
        private val NO_TRACK = UiRect(0, 0, 0, 0)
    }
}
