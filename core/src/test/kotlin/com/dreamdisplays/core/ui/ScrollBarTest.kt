package com.dreamdisplays.core.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScrollBarTest {
    /** A 5x100 track at (200, 50) with a 20 px thumb, so the thumb travels 80 px. */
    private fun bar(position: Double = 0.0) = ScrollBar().apply { layout(UiRect(200, 50, 5, 100), 100, 500, position) }

    @Test
    fun `the thumb shows how much of the content is visible`() {
        assertEquals(20, bar().thumbLength)
        assertEquals(50, bar().thumbY)
        assertEquals(130, bar(1.0).thumbY)
        assertEquals(20, ScrollBar().apply { layout(UiRect(0, 0, 5, 100), 100, 100_000, 0.0) }.thumbLength)
    }

    @Test
    fun `grabbing the thumb anywhere does not move it`() {
        for (y in listOf(90.0, 95.0, 109.0)) {
            val bar = bar(0.5)
            assertTrue(bar.press(202.0, y))
            assertEquals(0.5, bar.position)
            bar.drag(y)
            assertEquals(0.5, bar.position, 1e-9)
        }
    }

    @Test
    fun `the thumb follows the mouse and stops at the ends`() {
        val bar = bar()
        bar.press(202.0, 55.0)
        assertTrue(bar.drag(95.0))
        assertEquals(0.5, bar.position, 1e-9)
        bar.drag(5000.0)
        assertEquals(1.0, bar.position)
        bar.drag(-5000.0)
        assertEquals(0.0, bar.position)
        // Back over the thumb after overshooting: it is held at the same spot as before.
        bar.drag(95.0)
        assertEquals(0.5, bar.position, 1e-9)
    }

    @Test
    fun `pressing the empty track brings the thumb to the mouse and keeps hold of it`() {
        val bar = bar()
        assertTrue(bar.press(202.0, 100.0))
        assertEquals(0.5, bar.position, 1e-9)
        bar.drag(140.0)
        assertEquals(1.0, bar.position, 1e-9)
    }

    @Test
    fun `the bar can be grabbed a little beside it but not further away`() {
        assertTrue(bar().press(197.0, 60.0))
        assertTrue(bar().press(208.0, 60.0))
        assertFalse(bar().press(196.0, 60.0))
        assertFalse(bar().press(209.0, 60.0))
        assertFalse(bar().press(202.0, 49.0))
        assertFalse(bar().press(202.0, 150.0))
    }

    @Test
    fun `with steps the thumb moves evenly while the content snaps`() {
        val bar = bar()
        bar.press(202.0, 55.0)
        bar.drag(75.0) // a quarter of the way, between steps 0 and 1 of 3
        assertEquals(1, bar.stepAt(3))
        assertEquals(0.25, bar.positionAt(1, 3), 1e-9)
        // The wheel moved on to step 2: the thumb goes to that step.
        assertEquals(2.0 / 3, bar.positionAt(2, 3), 1e-9)
        assertEquals(0.0, bar.positionAt(0, 0))
    }

    @Test
    fun `releasing ends the drag`() {
        val bar = bar()
        assertFalse(bar.drag(100.0))
        assertFalse(bar.release())
        bar.press(202.0, 55.0)
        assertTrue(bar.release())
        assertFalse(bar.drag(100.0))
        assertEquals(0.0, bar.position)
    }

    @Test
    fun `content that fits has no bar and ends a drag`() {
        val bar = bar()
        bar.press(202.0, 55.0)
        bar.layout(UiRect(200, 50, 5, 100), 100, 100, 0.0)
        assertFalse(bar.isShown)
        assertFalse(bar.isDragging)
        assertFalse(bar.press(202.0, 55.0))
    }

    @Test
    fun `content growing during a drag does not move the thumb under a still mouse`() {
        val bar = bar(0.5)
        bar.press(202.0, 95.0)
        bar.layout(UiRect(200, 50, 5, 100), 100, 520, 0.5)
        bar.drag(95.0)
        assertEquals(0.5, bar.position, 0.02)
    }
}
