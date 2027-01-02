// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.api.media.audio

import com.dreamdisplays.api.Experimental

/**
 * The separate channels of a surround track, next to its normal stereo sound. Each array holds one value per sample of
 * the stereo block, from -1 to 1, at the loudness the channel has in that stereo sound.
 *
 * The stereo sound already contains [center] on both sides, and [rearLeft] and [rearRight] on their own side at
 * [REAR_IN_STEREO] of their full level. It doesn't contain [bass].
 */
@Experimental
class SurroundSamples(size: Int) {
    val center = FloatArray(size)
    val rearLeft = FloatArray(size)
    val rearRight = FloatArray(size)
    val bass = FloatArray(size)

    companion object {
        /**
         * How loud the center and rear channels are in the stereo sound, next to the front ones (-3 dB).
         */
        const val REAR_IN_STEREO = 0.70710677f
    }
}
