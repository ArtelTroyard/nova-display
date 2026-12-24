package com.dreamdisplays.api.media.audio

import com.dreamdisplays.api.Experimental

/**
 * Latest known geometry and mix state for one registered source, published every game tick.
 *
 * @since 1.9.x
 */
@Experimental
data class SourceAcousticState(
    /**
     * Source plane
     */
    val plane: SourcePlane,

    /**
     * User volume.
     */
    val userVolume: Float,

    /**
     * Muted?
     */
    val muted: Boolean,

    /**
     * True while played through a popout / fullscreen window, where distance no longer applies.
     */
    val bypassSpatial: Boolean,

    /**
     * Higher-priority sources keep the full DSP chain first when the render budget is exceeded.
     */
    val priority: Int = 0,

    /**
     * Per-display opt-out; false forces the [AcousticQuality.OFF] legacy path for this source.
     */
    val acousticsEnabled: Boolean = true,

    /**
     * Latest raytraced acoustic space (occlusion + reverb); defaults to OPEN_AIR.
     */
    val environment: AcousticEnvironment = AcousticEnvironment.OPEN_AIR,

    /**
     * Speakers that play this source as well. Empty = all sound comes from the screen.
     */
    val speakers: List<SpeakerSource> = [],

    /**
     * Extra gain for the screen itself, to make room for its [speakers].
     */
    val screenGain: Float = 1f,

    /**
     * How far the screen's two channels are blended into one: 0 = normal stereo, 1 = both the same.
     */
    val screenMono: Float = 0f,
)
