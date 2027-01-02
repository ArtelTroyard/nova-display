package com.dreamdisplays.media.audio.engine

import com.dreamdisplays.api.media.audio.AcousticQuality
import com.dreamdisplays.api.media.audio.AudioDspStage
import com.dreamdisplays.api.media.audio.SourceAcousticState
import com.dreamdisplays.api.media.audio.SpeakerChannel
import com.dreamdisplays.api.media.audio.SpeakerSource
import com.dreamdisplays.api.media.audio.SurroundSamples
import com.dreamdisplays.media.audio.dsp.*
import com.dreamdisplays.media.audio.math.Vec3
import com.dreamdisplays.media.audio.spatial.EmitterLayout
import com.dreamdisplays.media.audio.spatial.ParametricBinaural
import com.dreamdisplays.media.audio.spatial.StereoPanner
import kotlin.math.*

/**
 * Per-display DSP graph.
 */
internal class AudioRenderChain(
    private val sampleRate: Float,
    private val engine: AcousticsEngine,
) : AudioDspStage {
    @Volatile
    private var state: SourceAcousticState? = null

    private val loudness = LoudnessMeter(sampleRate)
    private val limiter = Limiter(sampleRate)
    private val leftBinaural = ParametricBinaural(sampleRate)
    private val rightBinaural = ParametricBinaural(sampleRate)
    private val leftPanner = StereoPanner()
    private val rightPanner = StereoPanner()
    private val distanceGainL = ParamSmoother(GAIN_SMOOTH_SECONDS, 1f)
    private val distanceGainR = ParamSmoother(GAIN_SMOOTH_SECONDS, 1f)
    private val directivitySmoother = ParamSmoother(GAIN_SMOOTH_SECONDS, 1f)
    private val azimuthL = ParamSmoother(AZIMUTH_SMOOTH_SECONDS, 0f)
    private val azimuthR = ParamSmoother(AZIMUTH_SMOOTH_SECONDS, 0f)
    private val occlusionFilterL = Biquad()
    private val occlusionFilterR = Biquad()
    private val reverb = Reverb(sampleRate)
    private val occlusionCutoff = ParamSmoother(OCCLUSION_SMOOTH_SECONDS, MAX_CUTOFF_HZ)
    private val occlusionGain = ParamSmoother(GAIN_SMOOTH_SECONDS, 1f)
    private val reverbWet = ParamSmoother(REVERB_SMOOTH_SECONDS, 0f)
    private var floatL = FloatArray(0)
    private var floatR = FloatArray(0)
    private var lastMakeup = 1f
    private val screenGain = ParamSmoother(GAIN_SMOOTH_SECONDS, 1f)
    private val screenMono = ParamSmoother(GAIN_SMOOTH_SECONDS, 0f)
    private val screenLeft = ParamSmoother(GAIN_SMOOTH_SECONDS, 1f)
    private val screenRight = ParamSmoother(GAIN_SMOOTH_SECONDS, 1f)
    private val centerToScreen = ParamSmoother(GAIN_SMOOTH_SECONDS, 0f)
    private val apart = ParamSmoother(GAIN_SMOOTH_SECONDS, 0f)
    private val rearLeft = ParamSmoother(GAIN_SMOOTH_SECONDS, 0f)
    private val rearRight = ParamSmoother(GAIN_SMOOTH_SECONDS, 0f)

    // Replaced as a whole, never changed in place: reset() runs on another thread than process().
    @Volatile
    private var speakers: List<SpeakerVoice> = []

    /**
     * Takes the sound apart for the screen and its speakers, or `null` while there are none all around.
     */
    @Volatile
    private var stereoSplit: SurroundSplit? = null

    /**
     * The sound for rear speakers, or `null` while there are none.
     */
    @Volatile
    private var ambience: RearAmbience? = null

    /**
     * Publishes the latest geometry / mix state; called from the game thread.
     */
    fun updateState(newState: SourceAcousticState) {
        state = newState
    }

    override fun process(buf: ByteArray, len: Int, legacyGain: Double) = process(buf, len, legacyGain, null)

    override fun process(buf: ByteArray, len: Int, legacyGain: Double, surround: SurroundSamples?) {
        val st = state
        val tier = engine.currentQuality()
        val normalize = engine.currentNormalization()
        if (tier == AcousticQuality.OFF || st == null || st.bypassSpatial || !st.acousticsEnabled) {
            speakers = []
            stereoSplit = null
            ambience = null
            if (normalize) applyNormalizedGain(buf, len, legacyGain) else applyLegacyGain(buf, len, legacyGain)
            return
        }

        val frames = len / 4
        if (frames <= 0) return
        ensureCapacity(frames)
        decode(buf, frames)

        val listener = engine.currentListener()
        val plane = st.plane
        val center = Vec3(plane.centerX, plane.centerY, plane.centerZ)
        val normal = Vec3(plane.normalX, plane.normalY, plane.normalZ)
        val uAxis = Vec3(plane.uAxisX, plane.uAxisY, plane.uAxisZ)
        val listenerPos = Vec3(listener.x, listener.y, listener.z)
        val listenerForward = Vec3(listener.forwardX, listener.forwardY, listener.forwardZ)
        val listenerUp = Vec3(listener.upX, listener.upY, listener.upZ)
        val listenerRight = (listenerForward cross listenerUp).normalized()

        val dtBlock = frames / sampleRate
        val refDistance = max(4.0, sqrt(plane.width * plane.height) * 0.5)
        val toCenterDir = (listenerPos - center).normalized()
        val directivity = directivitySmoother.next(
            EmitterLayout.directivityGain(normal, toCenterDir).toFloat(), dtBlock,
        )

        val leftEmitter = EmitterLayout.leftEmitter(center, uAxis, plane.width)
        val rightEmitter = EmitterLayout.rightEmitter(center, uAxis, plane.width)

        val gL = distanceGainL.next(
            EmitterLayout.distanceGain((listenerPos - leftEmitter).length(), refDistance).toFloat(), dtBlock,
        ) * directivity
        val gR = distanceGainR.next(
            EmitterLayout.distanceGain((listenerPos - rightEmitter).length(), refDistance).toFloat(), dtBlock,
        ) * directivity

        val azL = azimuthL.next(azimuthOf(leftEmitter, listenerPos, listenerForward, listenerRight), dtBlock)
        val azR = azimuthR.next(azimuthOf(rightEmitter, listenerPos, listenerForward, listenerRight), dtBlock)

        val binaural = engine.currentBinaural() && tier != AcousticQuality.BASIC
        if (binaural) {
            leftBinaural.updateParams(azL.toDouble())
            rightBinaural.updateParams(azR.toDouble())
        }

        val advanced = tier == AcousticQuality.ADVANCED || tier == AcousticQuality.ULTRA
        val userGain = if (st.muted) 0f else st.userVolume
        val makeupFrom = lastMakeup
        val makeupStep = (nextMakeup(normalize, dtBlock) - makeupFrom) / frames
        val voices = nextVoices(st.speakers)
        for (voice in voices) {
            voice.prepare(listenerPos, listenerForward, listenerRight, binaural, advanced, st.muted, frames)
        }
        val screenGainFrom = screenGain.value
        val screenGainStep = (screenGain.next(st.screenGain, dtBlock) - screenGainFrom) / frames
        val screenMonoFrom = screenMono.value
        val screenMonoStep = (screenMono.next(st.screenMono, dtBlock) - screenMonoFrom) / frames
        val screenLeftFrom = screenLeft.value
        val screenLeftStep = (screenLeft.next(st.screenLeft, dtBlock) - screenLeftFrom) / frames
        val screenRightFrom = screenRight.value
        val screenRightStep = (screenRight.next(st.screenRight, dtBlock) - screenRightFrom) / frames
        val centerFrom = centerToScreen.value
        val centerStep = (centerToScreen.next(st.centerToScreen, dtBlock) - centerFrom) / frames
        val hasRear = voices.any { it.isRear }
        val apartFrom = apart.value
        val apartStep = (apart.next(if (st.allAround) 1f else 0f, dtBlock) - apartFrom) / frames
        val isApart = st.allAround || hasRear || maxOf(apartFrom, 1f - screenLeft.value, 1f - screenRight.value, centerToScreen.value) > SILENT
        // A track with its own center and rear channels plays those. Any other one is taken apart instead.
        val track = if (isApart) surround else null
        val split = if (isApart && track == null) stereoSplit ?: SurroundSplit(sampleRate) else null
        stereoSplit = split
        val rear = if (hasRear && split != null) ambience ?: RearAmbience(sampleRate) else null
        ambience = rear
        // How much of the rear channels the rear speakers play. The screen plays the rest, not the front speakers.
        val rearLeftFrom = rearLeft.value
        val rearLeftStep = (rearLeft.next(loudest(st, SpeakerChannel.REAR_LEFT), dtBlock) - rearLeftFrom) / frames
        val rearRightFrom = rearRight.value
        val rearRightStep = (rearRight.next(loudest(st, SpeakerChannel.REAR_RIGHT), dtBlock) - rearRightFrom) / frames
        val limit = advanced || normalize || voices.isNotEmpty()

        val env = st.environment
        val occ = env.occlusion.coerceIn(0f, 1f)
        val cutoffTarget = if (advanced) {
            cutoffFor(occ, (listenerPos - center).length().toFloat())
        } else MAX_CUTOFF_HZ
        val cutoff = occlusionCutoff.next(cutoffTarget, dtBlock)
        occlusionFilterL.configure(Biquad.Type.LOW_PASS, sampleRate, cutoff, 0.707f)
        occlusionFilterR.configure(Biquad.Type.LOW_PASS, sampleRate, cutoff, 0.707f)
        val occGain = occlusionGain.next(if (advanced) 1f - occ * (1f - OCCLUSION_MIN_GAIN) else 1f, dtBlock)

        val reverbTargetWet = if (advanced) env.reverbWetGain.coerceIn(0f, 1f) else 0f
        val wetGain = reverbWet.next(reverbTargetWet, dtBlock)
        val reverbActive = wetGain > 1e-3f || reverbTargetWet > 1e-3f // -60 dB threshold
        if (reverbActive) {
            reverb.updateParams((env.reverbDecaySeconds / REVERB_MAX_DECAY_SECONDS).coerceIn(0f, 1f), env.reverbDamping)
        }

        val dtSample = 1f / sampleRate
        for (i in 0 until frames) {
            val rawL = floatL[i]
            val rawR = floatR[i]
            loudness.observe(rawL, rawR, dtSample)

            // With speakers all around, the screen plays the center, and of each side only what no speaker plays for it.
            split?.process(rawL, rawR)
            val center = track?.center?.get(i) ?: split?.center ?: 0f
            var frontL = rawL
            var frontR = rawR
            var extraL = 0f
            var extraR = 0f
            val onScreenLeft = screenLeftFrom + screenLeftStep * (i + 1)
            val onScreenRight = screenRightFrom + screenRightStep * (i + 1)
            if (track != null) {
                val behindLeft = rearLeftFrom + rearLeftStep * (i + 1)
                val behindRight = rearRightFrom + rearRightStep * (i + 1)
                val apartNow = apartFrom + apartStep * (i + 1)
                val foldedLeft = track.rearLeft[i] * SurroundSamples.REAR_IN_STEREO * apartNow
                val foldedRight = track.rearRight[i] * SurroundSamples.REAR_IN_STEREO * apartNow
                frontL -= foldedLeft
                frontR -= foldedRight
                // Stereo sound leaves the bass channel out, so it fades in here.
                extraL = foldedLeft * (1f - behindLeft) + track.bass[i] * apartNow
                extraR = foldedRight * (1f - behindRight) + track.bass[i] * apartNow
            }
            val ownL = if (isApart) center + (frontL - center) * onScreenLeft + extraL else rawL
            val ownR = if (isApart) center + (frontR - center) * onScreenRight + extraR else rawR
            val toMono = (ownR - ownL) * 0.5f * (screenMonoFrom + screenMonoStep * (i + 1))
            val screenL = ownL + toMono
            val screenR = ownR - toMono
            val srcL = if (advanced) occlusionFilterL.process(screenL) else screenL
            val srcR = if (advanced) occlusionFilterR.process(screenR) else screenR
            val makeup = makeupFrom + makeupStep * (i + 1)
            val screen = screenGainFrom + screenGainStep * (i + 1)
            val l = srcL * gL * userGain * makeup * occGain * screen
            val r = srcR * gR * userGain * makeup * occGain * screen

            var speakerL = 0f
            var speakerR = 0f
            var speakerDry = 0f
            val onScreen = center * (centerFrom + centerStep * (i + 1))
            if (split != null) rear?.process(split.ambientLeft, split.ambientRight)
            val rearL = track?.rearLeft?.get(i) ?: rear?.lastL ?: 0f
            val rearR = track?.rearRight?.get(i) ?: rear?.lastR ?: 0f
            for (v in voices.indices) {
                val voice = voices[v]
                voice.render(frontL - onScreen, frontR - onScreen, rearL, rearR, makeup, i)
                speakerL += voice.lastL
                speakerR += voice.lastR
                speakerDry += voice.lastDry
            }

            if (binaural) {
                leftBinaural.renderSample(l)
                rightBinaural.renderSample(r)
                var outL = leftBinaural.lastL + rightBinaural.lastL + speakerL
                var outR = leftBinaural.lastR + rightBinaural.lastR + speakerR

                if (reverbActive) {
                    reverb.process((l + r + speakerDry) * 0.5f)
                    outL += reverb.lastL * wetGain
                    outR += reverb.lastR * wetGain
                }

                if (limit) {
                    limiter.process(outL, outR)
                    outL = limiter.lastL
                    outR = limiter.lastR
                }
                floatL[i] = outL
                floatR[i] = outR
            } else {
                leftPanner.pan(l, azL.toDouble())
                rightPanner.pan(r, azR.toDouble())
                var outL = leftPanner.lastL + rightPanner.lastL + speakerL
                var outR = leftPanner.lastR + rightPanner.lastR + speakerR

                if (reverbActive) {
                    reverb.process((l + r + speakerDry) * 0.5f)
                    outL += reverb.lastL * wetGain
                    outR += reverb.lastR * wetGain
                }

                if (limit) {
                    limiter.process(outL, outR)
                    outL = limiter.lastL
                    outR = limiter.lastR
                }
                floatL[i] = outL
                floatR[i] = outR
            }
        }

        encode(buf, frames)
    }

    override fun reset() {
        loudness.restart()
        limiter.reset()
        leftBinaural.reset()
        rightBinaural.reset()
        distanceGainL.snap(1f); distanceGainR.snap(1f)
        directivitySmoother.snap(1f)
        azimuthL.snap(0f); azimuthR.snap(0f)
        occlusionFilterL.reset(); occlusionFilterR.reset()
        reverb.reset()
        occlusionCutoff.snap(MAX_CUTOFF_HZ)
        occlusionGain.snap(1f)
        reverbWet.snap(0f)
        screenGain.snap(1f)
        screenMono.snap(0f)
        screenLeft.snap(1f)
        screenRight.snap(1f)
        centerToScreen.snap(0f)
        apart.snap(0f)
        rearLeft.snap(0f)
        rearRight.snap(0f)
        speakers = []
        stereoSplit = null
        ambience = null
    }

    /**
     * The voices for this block: one per speaker in [sources], plus those of speakers that just went
     * away and still fade out. A speaker that changes its channel gets a new voice, so the two crossfade.
     */
    private fun nextVoices(sources: List<SpeakerSource>): List<SpeakerVoice> {
        val current = speakers
        if (current.isEmpty() && sources.isEmpty()) return current
        for (voice in current) voice.source = null
        val next = ArrayList<SpeakerVoice>(current)
        for (source in sources) {
            val voice = current.firstOrNull { it.plays(source) } ?: run {
                if (next.size >= MAX_SPEAKER_VOICES) return@run null
                SpeakerVoice(sampleRate, source.id, source.channel).also { next += it }
            }
            voice?.source = source
        }
        next.removeAll { it.isDone }
        return next.also { speakers = it }
    }

    private fun nextMakeup(normalize: Boolean, dtBlock: Float): Float {
        val makeup = if (normalize) {
            loudness.makeupGain(
                TARGET_LUFS,
                MAX_LOUDNESS_BOOST_DB,
                MAX_LOUDNESS_CUT_DB,
                MAX_LOUDNESS_SLEW_DB_PER_SEC,
                dtBlock
            )
        } else 1f
        lastMakeup = makeup
        return makeup
    }

    private fun applyNormalizedGain(buf: ByteArray, len: Int, gain: Double) {
        val frames = len / 4
        if (frames <= 0) return
        ensureCapacity(frames)
        decode(buf, frames)

        val makeupFrom = lastMakeup
        val makeupStep = (nextMakeup(true, frames / sampleRate) - makeupFrom) / frames
        val dtSample = 1f / sampleRate
        val volume = gain.toFloat()
        for (i in 0 until frames) {
            val rawL = floatL[i]
            val rawR = floatR[i]
            loudness.observe(rawL, rawR, dtSample)
            val scale = volume * (makeupFrom + makeupStep * (i + 1))
            limiter.process(rawL * scale, rawR * scale)
            floatL[i] = limiter.lastL
            floatR[i] = limiter.lastR
        }
        encode(buf, frames)
    }

    private fun ensureCapacity(frames: Int) {
        if (floatL.size < frames) {
            floatL = FloatArray(frames)
            floatR = FloatArray(frames)
        }
    }

    private fun decode(buf: ByteArray, frames: Int) {
        var idx = 0
        for (i in 0 until frames) {
            val lLo = buf[idx].toInt() and 0xFF
            val lHi = buf[idx + 1].toInt()
            val rLo = buf[idx + 2].toInt() and 0xFF
            val rHi = buf[idx + 3].toInt()
            floatL[i] = ((lHi shl 8) or lLo) / 32768f
            floatR[i] = ((rHi shl 8) or rLo) / 32768f
            idx += 4
        }
    }

    private fun encode(buf: ByteArray, frames: Int) {
        var idx = 0
        for (i in 0 until frames) {
            val l = (floatL[i] * 32768f).toInt().coerceIn(-32768, 32767)
            val r = (floatR[i] * 32768f).toInt().coerceIn(-32768, 32767)
            buf[idx] = (l and 0xFF).toByte(); buf[idx + 1] = ((l shr 8) and 0xFF).toByte()
            buf[idx + 2] = (r and 0xFF).toByte(); buf[idx + 3] = ((r shr 8) and 0xFF).toByte()
            idx += 4
        }
    }

    private fun azimuthOf(emitter: Vec3, listenerPos: Vec3, forward: Vec3, right: Vec3): Float {
        return EmitterLayout.lateralAngle(emitter - listenerPos, forward, right).toFloat()
    }

    private fun applyLegacyGain(buf: ByteArray, len: Int, gain: Double) {
        if (abs(gain - 1.0) < 1e-5) return
        var i = 0
        while (i + 1 < len) {
            val lo = buf[i].toInt() and 0xFF
            val hi = buf[i + 1].toInt()
            val s = (hi shl 8) or lo
            val scaled = (s * gain).toInt().coerceIn(-32768, 32767)
            buf[i] = (scaled and 0xFF).toByte()
            buf[i + 1] = ((scaled shr 8) and 0xFF).toByte()
            i += 2
        }
    }

    internal companion object {
        /**
         * Less than this can't be heard.
         */
        private const val SILENT = 1e-4f

        /**
         * The gain of the loudest speaker that plays [channel], from 0 to 1.
         */
        private fun loudest(state: SourceAcousticState, channel: SpeakerChannel): Float =
            state.speakers.filter { it.channel == channel }.maxOfOrNull { it.gain }?.coerceIn(0f, 1f) ?: 0f

        /**
         * Low-pass cutoff for a source behind [occlusion] (0 to 1) at [distance]: walls and air both dull the sound.
         */
        fun cutoffFor(occlusion: Float, distance: Float): Float {
            val occCutoff = MAX_CUTOFF_HZ * (MIN_OCCLUSION_CUTOFF_HZ / MAX_CUTOFF_HZ).pow(occlusion)
            val dist = max(AIR_ABSORPTION_REF_DISTANCE, distance)
            val airCutoff = max(AIR_ABSORPTION_MIN_CUTOFF_HZ, MAX_CUTOFF_HZ * (AIR_ABSORPTION_REF_DISTANCE / dist))
            return min(occCutoff, airCutoff)
        }

        // Two front and two rear speakers, plus room for the ones that fade out while they are swapped.
        const val MAX_SPEAKER_VOICES = 8
        const val TARGET_LUFS = -16f
        const val MAX_LOUDNESS_BOOST_DB = 12f
        const val MAX_LOUDNESS_CUT_DB = 12f
        const val MAX_LOUDNESS_SLEW_DB_PER_SEC = 1f
        const val GAIN_SMOOTH_SECONDS = 0.08f
        const val AZIMUTH_SMOOTH_SECONDS = 0.06f
        const val OCCLUSION_SMOOTH_SECONDS = 0.10f
        const val REVERB_SMOOTH_SECONDS = 0.15f
        const val MAX_CUTOFF_HZ = 18000f
        const val MIN_OCCLUSION_CUTOFF_HZ = 550f
        const val OCCLUSION_MIN_GAIN = 0.5f
        const val AIR_ABSORPTION_REF_DISTANCE = 16f
        const val AIR_ABSORPTION_MIN_CUTOFF_HZ = 6000f
        const val REVERB_MAX_DECAY_SECONDS = 3.0f
    }
}
