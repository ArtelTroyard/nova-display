// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.media.audio.dsp

import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue

class SurroundSplitTest {
    private class Levels(val center: Double, val left: Double, val right: Double, val ambient: Double)

    private fun settled(source: (Int) -> Pair<Float, Float>): Levels {
        val split = SurroundSplit(48000f)
        val sums = DoubleArray(4)
        for (i in 0 until 96000) {
            val (l, r) = source(i)
            split.process(l, r)
            if (i < 48000) continue
            sums[0] += split.center.toDouble().let { it * it }
            sums[1] += (l - split.center).toDouble().let { it * it }
            sums[2] += (r - split.center).toDouble().let { it * it }
            sums[3] += split.ambientLeft.toDouble().let { it * it } + split.ambientRight.toDouble().let { it * it }
        }
        return sums.map { sqrt(it / 48000) }.let { Levels(it[0], it[1], it[2], it[3]) }
    }

    private fun tone(hz: Int, i: Int) = (0.3 * sin(2 * PI * hz * i / 48000)).toFloat()

    @Test
    fun `the same sound on both sides is all center`() {
        val random = Random(1)
        val levels = settled { random.nextFloat().let { it * 0.4f - 0.2f }.let { it to it } }
        assertTrue(levels.center > 0.1 && levels.left < 1e-3 && levels.ambient < 1e-3, "${levels.left} ${levels.ambient}")
    }

    @Test
    fun `a sound on one side has no center and no room sound`() {
        val random = Random(1)
        val levels = settled { random.nextFloat() * 0.4f - 0.2f to 0f }
        assertTrue(levels.left > 0.1 && levels.center < 1e-3 && levels.ambient < 1e-3, "${levels.center} ${levels.ambient}")
    }

    @Test
    fun `different noise on both sides is room sound`() {
        val random = Random(1)
        val levels = settled { random.nextFloat() * 0.4f - 0.2f to random.nextFloat() * 0.4f - 0.2f }
        assertTrue(levels.ambient > 0.05 && levels.center < levels.left * 0.2, "${levels.ambient} ${levels.center}")
    }

    @Test
    fun `a sound partly to the left never turns up on the far side reversed`() {
        val levels = settled { i -> tone(440, i) to tone(440, i) * 0.5f }
        // Twice as loud on the left: the right side has less left over than it started with.
        assertTrue(levels.right < 0.212 * 0.5 && levels.left > levels.right, "${levels.left} ${levels.right}")
        assertTrue(levels.ambient < 0.212 * 0.1, "${levels.ambient}")
    }
}
