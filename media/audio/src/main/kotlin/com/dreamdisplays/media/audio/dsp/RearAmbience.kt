// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.media.audio.dsp

import kotlin.math.exp
import kotlin.math.sqrt

/**
 * Makes the sound for rear speakers out of a stereo mix: only what differs between left and right, such as
 * room echo, crowds and wide effects. Voices and everything else in the middle cancel out, so they stay in
 * front. The two sides are delayed by different amounts, which keeps them apart from the front and from
 * each other. A mono video leaves the rear speakers silent.
 *
 * Every pitch range finds its own side, so a guitar on the left and a flute on the right stay on their sides
 * even when they play together.
 */
class RearAmbience(sampleRate: Float) {
    private val leftHighPass = Biquad().apply { configure(Biquad.Type.HIGH_PASS, sampleRate, LOWEST_HZ, 0.707f) }
    private val leftLowPass = Biquad().apply { configure(Biquad.Type.LOW_PASS, sampleRate, HIGHEST_HZ, 0.707f) }
    private val rightHighPass = Biquad().apply { configure(Biquad.Type.HIGH_PASS, sampleRate, LOWEST_HZ, 0.707f) }
    private val rightLowPass = Biquad().apply { configure(Biquad.Type.LOW_PASS, sampleRate, HIGHEST_HZ, 0.707f) }
    private val splitLeft = BandSplit(sampleRate)
    private val splitRight = BandSplit(sampleRate)
    private val energyLeft = FloatArray(BANDS)
    private val energyRight = FloatArray(BANDS)
    private val follow = 1f - exp(-1f / (sampleRate * FOLLOW_SECONDS))
    private val rearLeft = Delay((sampleRate * DELAY_LEFT_SECONDS).toInt())
    private val rearRight = Delay((sampleRate * DELAY_RIGHT_SECONDS).toInt())

    var lastL = 0f
        private set
    var lastR = 0f
        private set

    /**
     * Takes one sample of the display's stereo sound and sets [lastL] and [lastR].
     */
    fun process(left: Float, right: Float) {
        splitLeft.process(left)
        splitRight.process(right)
        var behindLeft = 0f
        var behindRight = 0f
        for (band in 0 until BANDS) {
            val l = splitLeft.bands[band]
            val r = splitRight.bands[band]
            energyLeft[band] += (l * l - energyLeft[band]) * follow
            energyRight[band] += (r * r - energyRight[band]) * follow
            // A sound that is only on the left goes behind on the left, not on both sides. That side isn't
            // raised for it, so the front speaker stays the louder one.
            val total = energyLeft[band] + energyRight[band] + FLOOR
            val difference = (l - r) * LEVEL
            behindLeft += difference * sqrt(2f * (energyLeft[band] + FLOOR / 2) / total).coerceAtMost(1f)
            behindRight += difference * sqrt(2f * (energyRight[band] + FLOOR / 2) / total).coerceAtMost(1f)
        }
        lastL = rearLeft.process(leftLowPass.process(leftHighPass.process(behindLeft)))
        lastR = rearRight.process(rightLowPass.process(rightHighPass.process(behindRight)))
    }

    /**
     * Splits one channel into [BANDS] pitch ranges, lowest first (fourth-order Linkwitz-Riley crossovers).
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

        private fun filters(type: Biquad.Type, sampleRate: Float) =
            Array(2 * SPLITS_HZ.size) { Biquad().apply { configure(type, sampleRate, SPLITS_HZ[it / 2], 0.707f) } }
    }

    private class Delay(samples: Int) {
        private val history = FloatArray(samples)
        private var at = 0

        fun process(sample: Float): Float {
            val delayed = history[at]
            history[at] = sample
            at = (at + 1) % history.size
            return delayed
        }
    }

    private companion object {
        /**
         * 3 dB below the front for a sound that is only on one side.
         */
        const val LEVEL = 0.7f
        const val LOWEST_HZ = 100f
        const val HIGHEST_HZ = 7000f
        const val DELAY_LEFT_SECONDS = 0.012f
        const val DELAY_RIGHT_SECONDS = 0.017f
        const val FOLLOW_SECONDS = 0.1f
        val SPLITS_HZ = floatArrayOf(300f, 700f, 2000f)
        const val BANDS = 4

        /**
         * Keeps silence in the middle.
         */
        const val FLOOR = 1e-8f
    }
}
