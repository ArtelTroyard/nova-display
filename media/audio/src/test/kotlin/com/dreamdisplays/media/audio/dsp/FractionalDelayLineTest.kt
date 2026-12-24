// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.media.audio.dsp

import kotlin.test.Test
import kotlin.test.assertEquals

class FractionalDelayLineTest {
    @Test
    fun aTinyDelayNeverReadsPastTheBuffer() {
        val line = FractionalDelayLine(64)
        for (i in 1..200) {
            line.push(i.toFloat())
            assertEquals(i.toFloat(), line.read(1e-9f), 1e-3f)
        }
    }
}
