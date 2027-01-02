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

    /**
     * Whether the [speakers] stand all around the viewer. Each one then plays its own part only: the front ones the
     * sides, the rear ones what belongs behind, and the screen the center and everything no speaker in range plays.
     */
    val allAround: Boolean = false,

    /**
     * With speakers [allAround]: how much of the sound on the left the screen still plays itself. 1 = all of it, 0 = none,
     * because one of the [speakers] does. What left and right share always comes from the screen.
     */
    val screenLeft: Float = 1f,

    /**
     * The same for the sound on the right.
     */
    val screenRight: Float = 1f,

    /**
     * How much of what left and right share the [speakers] leave to the screen: 0 = they play it too, 1 = it only
     * comes from the screen.
     */
    val centerToScreen: Float = 0f,
)
