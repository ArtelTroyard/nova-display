// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.media.audio.dsp

/**
 * Turns the room sound of a [SurroundSplit] into the sound for rear speakers. The two sides are delayed by different
 * amounts, which keeps them apart from the front and from each other.
 */
class RearAmbience(sampleRate: Float) {
    private val leftHighPass = Biquad().apply { configure(Biquad.Type.HIGH_PASS, sampleRate, LOWEST_HZ, 0.707f) }
    private val leftLowPass = Biquad().apply { configure(Biquad.Type.LOW_PASS, sampleRate, HIGHEST_HZ, 0.707f) }
    private val rightHighPass = Biquad().apply { configure(Biquad.Type.HIGH_PASS, sampleRate, LOWEST_HZ, 0.707f) }
    private val rightLowPass = Biquad().apply { configure(Biquad.Type.LOW_PASS, sampleRate, HIGHEST_HZ, 0.707f) }
    private val rearLeft = Delay((sampleRate * DELAY_LEFT_SECONDS).toInt())
    private val rearRight = Delay((sampleRate * DELAY_RIGHT_SECONDS).toInt())

    var lastL = 0f
        private set
    var lastR = 0f
        private set

    /**
     * Takes one sample of the room sound of each side and sets [lastL] and [lastR].
     */
    fun process(left: Float, right: Float) {
        lastL = rearLeft.process(leftLowPass.process(leftHighPass.process(left)))
        lastR = rearRight.process(rightLowPass.process(rightHighPass.process(right)))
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
        const val LOWEST_HZ = 100f
        const val HIGHEST_HZ = 7000f
        const val DELAY_LEFT_SECONDS = 0.012f
        const val DELAY_RIGHT_SECONDS = 0.017f
    }
}
