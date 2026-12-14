package com.dreamdisplays.shared.playback

/**
 * Gain that enforces a display's audio range when 3D audio is on.
 *
 * The 3D audio path has its own distance falloff, so the range is applied as a cap rather than a
 * second falloff: full gain up to [FADE_START] of the range, then a smooth fade to silence at the
 * range edge. Without it, the Audio range slider (and the viewer's own max audible radius) had no
 * effect while 3D audio was set to Basic or Advanced.
 */
object AudioRangeGain {
    /**
     * Fraction of the range at which the fade-out begins.
     */
    const val FADE_START = 0.75

    /**
     * Returns 1.0 inside the range, 0.0 at or beyond [maxRadius], and a smoothstep fade in between.
     * A non-finite or non-positive [maxRadius] means "no cap" and returns 1.0.
     */
    fun of(distance: Double, maxRadius: Double): Double {
        if (!maxRadius.isFinite() || maxRadius <= 0.0) return 1.0
        if (distance.isNaN()) return 1.0
        val fadeStart = maxRadius * FADE_START
        if (distance <= fadeStart) return 1.0
        if (distance >= maxRadius) return 0.0
        val t = 1.0 - (distance - fadeStart) / (maxRadius - fadeStart)
        return t * t * (3.0 - 2.0 * t)
    }
}
