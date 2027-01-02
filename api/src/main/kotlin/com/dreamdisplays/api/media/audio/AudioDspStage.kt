package com.dreamdisplays.api.media.audio

import com.dreamdisplays.api.Experimental

/**
 * Per-source audio DSP stage applied to S16LE PCM in place; one per
 * playback source.
 *
 * @since 1.9.x
 */
@Experimental
interface AudioDspStage : AutoCloseable {
    /**
     * Processes [len] bytes of S16LE stereo PCM in [buf] in place;
     * [legacyGain] = distance / volume.
     */
    fun process(buf: ByteArray, len: Int, legacyGain: Double)

    /**
     * The same for a track with separate [surround] channels, or `null` when it only has stereo sound. A stage that
     * doesn't use them plays the stereo sound.
     */
    fun process(buf: ByteArray, len: Int, legacyGain: Double, surround: SurroundSamples?) = process(buf, len, legacyGain)

    /**
     * Resets internal filter / delay-line state; called at the start of
     * every fresh playback session.
     */
    fun reset()

    override fun close() {}
}
