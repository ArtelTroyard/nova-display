// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.media.audio.engine

import com.dreamdisplays.api.media.audio.SpeakerChannel
import com.dreamdisplays.api.media.audio.SpeakerSource
import com.dreamdisplays.media.audio.dsp.Biquad
import com.dreamdisplays.media.audio.dsp.ParamSmoother
import com.dreamdisplays.media.audio.math.Vec3
import com.dreamdisplays.media.audio.spatial.EmitterLayout
import com.dreamdisplays.media.audio.spatial.ParametricBinaural
import com.dreamdisplays.media.audio.spatial.StereoPanner
import java.util.*
import kotlin.math.pow

/**
 * Renders one speaker of a display: takes its [channel] from the display's own sound, so it can never
 * drift out of sync with the screen, and places it at the speaker. Audio thread only.
 */
internal class SpeakerVoice(
    private val sampleRate: Float,
    private val id: UUID,
    private val channel: SpeakerChannel,
) {
    private val gain = ParamSmoother(AudioRenderChain.GAIN_SMOOTH_SECONDS, 0f)
    private val azimuth = ParamSmoother(AudioRenderChain.AZIMUTH_SMOOTH_SECONDS, 0f)
    private val cutoff = ParamSmoother(AudioRenderChain.OCCLUSION_SMOOTH_SECONDS, AudioRenderChain.MAX_CUTOFF_HZ)
    private val filter = Biquad()
    private val binauralStage = ParametricBinaural(sampleRate)
    private val panner = StereoPanner()
    private var started = false
    private var binaural = true
    private var filtered = false
    private var angle = 0.0
    private var gainFrom = 0f
    private var gainStep = 0f

    /**
     * The speaker's latest state, or `null` once it is gone: the voice then fades out.
     */
    var source: SpeakerSource? = null

    var lastL = 0f
        private set
    var lastR = 0f
        private set

    /**
     * The last sample before it was placed around the listener, for the room echo.
     */
    var lastDry = 0f
        private set

    /**
     * Whether the voice has faded out and can be dropped.
     */
    val isDone: Boolean get() = source == null && gain.value < SILENT

    val isRear: Boolean get() = channel.isRear

    fun plays(source: SpeakerSource): Boolean = source.id == id && source.channel == channel

    /**
     * Works out the gain, direction and filter for the next [frames] samples. Without a [source], the
     * voice stays where it was.
     */
    fun prepare(
        listener: Vec3, forward: Vec3, right: Vec3,
        binaural: Boolean, advanced: Boolean, muted: Boolean, frames: Int,
    ) {
        val dt = frames / sampleRate
        val src = source
        var target = 0f
        if (src != null) {
            val rel = Vec3(src.x, src.y, src.z) - listener
            val distance = rel.length()
            val side = EmitterLayout.lateralAngle(rel, forward, right).toFloat()
            val occlusion = if (advanced) src.occlusion.coerceIn(0f, 1f) else 0f
            val dullness = minOf(
                if (advanced) AudioRenderChain.cutoffFor(occlusion, distance.toFloat()) else AudioRenderChain.MAX_CUTOFF_HZ,
                if (src.behindCue) behindCutoff(rel, distance, forward) else AudioRenderChain.MAX_CUTOFF_HZ,
            )
            if (!started) {
                // Fade in from the right place instead of sweeping there from the middle.
                started = true
                azimuth.snap(side)
                cutoff.snap(dullness)
            }
            azimuth.next(side, dt)
            cutoff.next(dullness, dt)
            val behindWalls = 1f - occlusion * (1f - AudioRenderChain.OCCLUSION_MIN_GAIN)
            filtered = advanced || src.behindCue
            if (!muted) {
                target = src.gain.coerceAtLeast(0f) * behindWalls *
                        EmitterLayout.distanceGain(distance, REFERENCE_DISTANCE).toFloat()
            }
        }
        gainFrom = gain.value
        gainStep = (gain.next(target, dt) - gainFrom) / frames
        this.binaural = binaural
        angle = azimuth.value.toDouble()
        if (binaural) binauralStage.updateParams(angle)
        if (filtered) filter.configure(Biquad.Type.LOW_PASS, sampleRate, cutoff.value, 0.707f)
    }

    /**
     * Renders sample [index] of the block into [lastL], [lastR] and [lastDry]. [left] and [right] are the
     * sound for front speakers, [rearL] and [rearR] the sound for rear ones.
     */
    fun render(left: Float, right: Float, rearL: Float, rearR: Float, makeup: Float, index: Int) {
        val raw = when (channel) {
            SpeakerChannel.LEFT -> left
            SpeakerChannel.RIGHT -> right
            SpeakerChannel.BOTH -> (left + right) * 0.5f
            SpeakerChannel.REAR_LEFT -> rearL
            SpeakerChannel.REAR_RIGHT -> rearR
        }
        val dry = (if (filtered) filter.process(raw) else raw) * makeup * (gainFrom + gainStep * (index + 1))
        lastDry = dry
        if (binaural) {
            binauralStage.renderSample(dry)
            lastL = binauralStage.lastL
            lastR = binauralStage.lastR
        } else {
            panner.pan(dry, angle)
            lastL = panner.lastL
            lastR = panner.lastR
        }
    }

    /**
     * Low-pass cutoff for the direction [rel]: open in front and at the sides, then lower towards the back,
     * the way ears shade sound from behind.
     */
    private fun behindCutoff(rel: Vec3, distance: Double, forward: Vec3): Float {
        val behind = if (distance > 1e-6) (-(rel dot forward) / distance).coerceIn(0.0, 1.0).toFloat() else 0f
        return AudioRenderChain.MAX_CUTOFF_HZ * (BEHIND_CUTOFF_HZ / AudioRenderChain.MAX_CUTOFF_HZ).pow(behind)
    }

    private companion object {
        /**
         * Cutoff straight behind the listener.
         */
        const val BEHIND_CUTOFF_HZ = 5000f

        /**
         * Full loudness up to this many blocks away, like the smallest screens.
         */
        const val REFERENCE_DISTANCE = 4.0
        const val SILENT = 1e-4f
    }
}
