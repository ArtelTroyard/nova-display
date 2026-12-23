package com.dreamdisplays.api.media.player

import com.dreamdisplays.api.media.model.DreamMediaException
import com.dreamdisplays.api.media.model.VideoQuality
import com.dreamdisplays.api.playback.model.PlaybackMode
import java.util.*

/**
 * Display abstraction for media player; platform-side implementation.
 *
 * @since 1.8.x
 */
interface PlaybackHost {
    /**
     * Stable identifier of this display, used for log labels.
     */
    val uuid: UUID

    /**
     * Viewer-selected target quality used to seed stream resolution.
     */
    val quality: VideoQuality

    /**
     * Current GPU texture width (the pending one during a quality handoff).
     */
    val textureWidth: Int

    /**
     * Current GPU texture height (the pending one during a quality handoff).
     */
    val textureHeight: Int

    /**
     * True while the viewer has the display paused.
     */
    val isPaused: Boolean

    /**
     * Effective playback mode (Watch Party overrides the display's own mode).
     */
    val effectiveMode: PlaybackMode

    /**
     * False when a non-looping fullscreen mode should stop at the end of the VOD instead of
     * restarting it; true everywhere else.
     */
    val shouldLoopOnEnd: Boolean

    /**
     * Content aspect ratio of the resolved video; the player updates this on (re)resolve.
     */
    var videoContentAspect: Double

    /**
     * Last fatal/recoverable media error; the player sets this to surface failures to the UI.
     */
    var mediaError: DreamMediaException?

    /**
     * Invoked after a seek so the host can react (e.g. clear stale frames).
     */
    fun afterSeek()

    /**
     * Called when a looping video started over by itself at its end, as opposed to a viewer's seek.
     */
    fun afterLoopRestart() = afterSeek()

    /**
     * Where and when a looping video that just ended starts over; right away at 0 unless the host
     * keeps it in step with other displays.
     */
    fun nextLoopStart(): LoopStart = LoopStart.NOW

    /**
     * Begins a dual-texture quality handoff (stage a pending texture).
     */
    fun beginQualityHandoff()

    /**
     * Cancels an in-flight quality handoff and drops the staged texture.
     */
    fun cancelQualityHandoff()

    /**
     * Recreates the display texture at the current dimensions.
     */
    fun reloadTexture()

    /**
     * Signals that non-looping VOD playback reached its end at [positionNanos].
     */
    fun onPlaybackEnded(positionNanos: Long)
}

/**
 * How a looping video starts over: after [waitMs], at [positionMs].
 */
data class LoopStart(val waitMs: Long, val positionMs: Long) {
    companion object {
        val NOW = LoopStart(waitMs = 0L, positionMs = 0L)
    }
}
