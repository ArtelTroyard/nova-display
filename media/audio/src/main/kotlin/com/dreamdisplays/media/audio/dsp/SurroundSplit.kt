// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.media.audio.dsp

import kotlin.math.exp
import kotlin.math.sqrt

/**
 * Takes a stereo mix apart for a screen with speakers around it, one pitch range at a time:
 *
 * - [center]: what left and right share, such as voices. Left minus [center] and right minus [center] are what is left
 *   for the sides, so the parts always add up to the original sound.
 * - [ambientLeft] and [ambientRight]: sound that is on both sides but different on each, such as room echo, crowds and
 *   wide effects. A sound on one side only isn't room sound, so it stays in front. A mono video has none.
 */
class SurroundSplit(sampleRate: Float) {
    private val splitLeft = BandSplit(sampleRate)
    private val splitRight = BandSplit(sampleRate)
    private val splitMiddle = ExactSplit(sampleRate)
    private val energyLeft = FloatArray(BANDS)
    private val energyRight = FloatArray(BANDS)
    private val shared = FloatArray(BANDS)
    private val follow = 1f - exp(-1f / (sampleRate * FOLLOW_SECONDS))

    var center = 0f
        private set
    var ambientLeft = 0f
        private set
    var ambientRight = 0f
        private set

    /**
     * Takes one sample of the display's stereo sound.
     */
    fun process(left: Float, right: Float) {
        splitLeft.process(left)
        splitRight.process(right)
        splitMiddle.process((left + right) * 0.5f)
        center = 0f
        ambientLeft = 0f
        ambientRight = 0f
        val wholeLeft = energyLeft.sum() * LEAK
        val wholeRight = energyRight.sum() * LEAK
        val wholeShared = shared.sum() * LEAK
        for (band in 0 until BANDS) {
            val l = splitLeft.bands[band]
            val r = splitRight.bands[band]
            energyLeft[band] += (l * l - energyLeft[band]) * follow
            energyRight[band] += (r * r - energyRight[band]) * follow
            shared[band] += (l * r - shared[band]) * follow
            // A range that is almost silent goes along with the whole sound.
            val inLeft = energyLeft[band] + wholeLeft
            val inRight = energyRight[band] + wholeRight
            val louder = maxOf(inLeft, inRight) + FLOOR
            val quieter = minOf(inLeft, inRight)
            val alike = (shared[band] + wholeShared).coerceAtLeast(0f)
            // 1 when both sides are the same, 0 when only one side plays or the two have nothing in common.
            center += splitMiddle.bands[band] * (alike / louder).coerceAtMost(1f)
            val different = 1f - (alike / (sqrt(louder * quieter) + FLOOR)).coerceAtMost(1f)
            val difference = (l - r) * AMBIENT_LEVEL * sqrt(quieter / louder) * different
            val total = inLeft + inRight + FLOOR
            ambientLeft += difference * sqrt(2f * inLeft / total).coerceAtMost(1f)
            ambientRight += difference * sqrt(2f * inRight / total).coerceAtMost(1f)
        }
    }

    /**
     * Splits one channel into [BANDS] clearly separated pitch ranges, lowest first (fourth-order Linkwitz-Riley
     * crossovers).
     */
    private class BandSplit(sampleRate: Float) {
        val bands = FloatArray(BANDS)
        private val lows = filters(Biquad.Type.LOW_PASS, sampleRate)
        private val highs = filters(Biquad.Type.HIGH_PASS, sampleRate)

        fun process(sample: Float) {
            var rest = sample
            for (i in SPLITS_HZ.indices) {
                bands[i] = lows[2 * i + 1].process(lows[2 * i].process(rest))
                rest = highs[2 * i + 1].process(highs[2 * i].process(rest))
            }
            bands[BANDS - 1] = rest
        }
    }

    /**
     * Splits one channel into the same ranges with softer edges, but so that they add up to exactly the original.
     */
    private class ExactSplit(sampleRate: Float) {
        val bands = FloatArray(BANDS)
        private val lows = filters(Biquad.Type.LOW_PASS, sampleRate)

        fun process(sample: Float) {
            var rest = sample
            for (i in SPLITS_HZ.indices) {
                bands[i] = lows[2 * i + 1].process(lows[2 * i].process(rest))
                rest -= bands[i]
            }
            bands[BANDS - 1] = rest
        }
    }

    private companion object {
        /**
         * Keeps the rear speakers below the front ones.
         */
        const val AMBIENT_LEVEL = 0.7f
        const val FOLLOW_SECONDS = 0.1f
        val SPLITS_HZ = floatArrayOf(300f, 700f, 2000f)
        const val BANDS = 4

        /**
         * Keeps silence silent.
         */
        const val FLOOR = 1e-10f

        /**
         * How much of the whole sound counts in each range. The soft edges of [ExactSplit] let about this much through.
         */
        const val LEAK = 1e-3f

        fun filters(type: Biquad.Type, sampleRate: Float) =
            Array(2 * SPLITS_HZ.size) { Biquad().apply { configure(type, sampleRate, SPLITS_HZ[it / 2], 0.707f) } }
    }
}
