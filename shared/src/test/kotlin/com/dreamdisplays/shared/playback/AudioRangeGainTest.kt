package com.dreamdisplays.shared.playback

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AudioRangeGainTest {
    @Test
    fun `full gain well inside the range`() {
        assertEquals(1.0, AudioRangeGain.of(0.0, 16.0))
        assertEquals(1.0, AudioRangeGain.of(12.0, 16.0))
    }

    @Test
    fun `silent at and beyond the range edge`() {
        assertEquals(0.0, AudioRangeGain.of(16.0, 16.0))
        assertEquals(0.0, AudioRangeGain.of(40.0, 16.0))
    }

    @Test
    fun `fades smoothly and monotonically near the edge`() {
        var previous = 1.0
        var d = 12.0
        while (d <= 16.0) {
            val g = AudioRangeGain.of(d, 16.0)
            assertTrue(g in 0.0..previous, "gain $g at $d should not rise above $previous")
            previous = g
            d += 0.25
        }
        assertEquals(0.5, AudioRangeGain.of(14.0, 16.0), 1e-9)
    }

    @Test
    fun `no cap when the radius is unbounded or invalid`() {
        assertEquals(1.0, AudioRangeGain.of(1000.0, Double.MAX_VALUE))
        assertEquals(1.0, AudioRangeGain.of(1000.0, Double.POSITIVE_INFINITY))
        assertEquals(1.0, AudioRangeGain.of(5.0, 0.0))
        assertEquals(1.0, AudioRangeGain.of(Double.NaN, 16.0))
    }
}
