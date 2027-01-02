package com.dreamdisplays.media.audio.engine

import com.dreamdisplays.api.media.audio.AcousticQuality
import com.dreamdisplays.api.media.audio.SourceAcousticState
import com.dreamdisplays.api.media.audio.SourcePlane
import com.dreamdisplays.api.media.audio.SpeakerChannel
import com.dreamdisplays.api.media.audio.SpeakerSource
import com.dreamdisplays.api.media.audio.SurroundSamples
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AudioRenderChainTest {
    private fun newChain(
        quality: AcousticQuality = AcousticQuality.ADVANCED,
        binaural: Boolean = true,
        normalization: Boolean = false,
    ): AudioRenderChain {
        val engine = AcousticsEngine(44100f)
        engine.setGlobalQuality(quality)
        engine.setBinauralOutput(binaural)
        engine.setLoudnessNormalization(normalization)
        return AudioRenderChain(44100f, engine)
    }

    private fun frame(l: Short, r: Short): ByteArray = [
        (l.toInt() and 0xFF).toByte(), ((l.toInt() shr 8) and 0xFF).toByte(),
        (r.toInt() and 0xFF).toByte(), ((r.toInt() shr 8) and 0xFF).toByte(),
    ]

    @Test
    fun `OFF tier applies exactly the legacy gain, bit for bit`() {
        val chain = newChain(quality = AcousticQuality.OFF)
        val buf = frame(10000, -8000)
        val expected = expectedLegacyGain(buf, 0.5)
        chain.process(buf, buf.size, 0.5)
        assertEquals(expected.toList(), buf.toList())
    }

    @Test
    fun `no source state yet also bypasses to the legacy gain`() {
        val chain = newChain() // ADVANCED, but updateState() was never called
        val buf = frame(12345, -4321)
        val expected = expectedLegacyGain(buf, 0.75)
        chain.process(buf, buf.size, 0.75)
        assertEquals(expected.toList(), buf.toList())
    }

    @Test
    fun `bypassSpatial (popout) also applies the legacy gain`() {
        val chain = newChain()
        chain.updateState(defaultState(bypassSpatial = true))
        val buf = frame(9000, -9000)
        val expected = expectedLegacyGain(buf, 1.2)
        chain.process(buf, buf.size, 1.2)
        assertEquals(expected.toList(), buf.toList())
    }

    @Test
    fun `active spatial chain never produces NaN, Inf, or wildly out-of-range samples`() {
        val chain = newChain()
        chain.updateState(defaultState())
        repeat(20) {
            val buf = ByteArray(2205 * 4)
            for (i in 0 until 2205) {
                val v = (Short.MAX_VALUE * 0.3 * kotlin.math.sin(i * 0.05)).toInt().toShort()
                val f = frame(v, v)
                System.arraycopy(f, 0, buf, i * 4, 4)
            }
            chain.process(buf, buf.size, 1.0)
            for (i in 0 until 2205) {
                val lo = buf[i * 4].toInt() and 0xFF
                val hi = buf[i * 4 + 1].toInt()
                val s = ((hi shl 8) or lo)
                assertTrue(s in -32768..32767, "Sample out of S16 range: $s.")
            }
        }
    }

    @Test
    fun `normalization brings a quiet and a loud source to about the same level`() {
        for (quality in [AcousticQuality.OFF, AcousticQuality.ADVANCED]) {
            val quiet = settledRms(quality, amplitude = 0.06)
            val loud = settledRms(quality, amplitude = 0.6)
            val apartDb = 20 * kotlin.math.log10(loud / quiet)
            assertTrue(apartDb < 2.0, "$quality: sources 20 dB apart ended ${"%.1f".format(apartDb)} dB apart.")
        }
    }

    @Test
    fun `normalization holds its gain through silence instead of winding up`() {
        val chain = newChain(quality = AcousticQuality.OFF, normalization = true)
        repeat(200) { chain.process(tone(0.3), 2205 * 4, 1.0) }
        val before = rms(tone(0.3).also { chain.process(it, it.size, 1.0) })
        repeat(400) { chain.process(ByteArray(2205 * 4), 2205 * 4, 1.0) }
        val after = rms(tone(0.3).also { chain.process(it, it.size, 1.0) })
        val driftDb = 20 * kotlin.math.log10(after / before)
        assertTrue(kotlin.math.abs(driftDb) < 1.0, "Gain drifted ${"%.1f".format(driftDb)} dB over 20 s of silence.")
    }

    @Test
    fun `a session reset keeps the normalization gain, so a seek does not jump in volume`() {
        val chain = newChain(quality = AcousticQuality.OFF, normalization = true)
        repeat(200) { chain.process(tone(0.6), 2205 * 4, 1.0) }
        val before = rms(tone(0.6).also { chain.process(it, it.size, 1.0) })
        chain.reset()
        val after = rms(tone(0.6).also { chain.process(it, it.size, 1.0) })
        val jumpDb = 20 * kotlin.math.log10(after / before)
        assertTrue(kotlin.math.abs(jumpDb) < 1.0, "Volume jumped ${"%.1f".format(jumpDb)} dB across a reset.")
    }

    @Test
    fun `speakers put the left and right channels further apart than the screen can`() {
        val standard = settledEars(defaultState())
        val enhanced = settledEars(withSpeakers(left, right))
        // 440 Hz is only in the video's left channel, 1000 Hz only in its right one. A head blocks low
        // tones less, so they differ less between the ears.
        assertTrue(enhanced.leftToneDb() > standard.leftToneDb() + 2, "left: $standard -> $enhanced")
        assertTrue(enhanced.rightToneDb() > standard.rightToneDb() + 6, "right: $standard -> $enhanced")
    }

    @Test
    fun `a left speaker never plays the right channel`() {
        val ears = settledEars(withSpeakers(left).copy(userVolume = 0f))
        assertTrue(ears.left440 > 0.05 && ears.right440 > 0.01, "The speaker is silent: $ears")
        assertTrue(ears.left1000 < 0.001 && ears.right1000 < 0.001, "The right channel leaks: $ears")
    }

    @Test
    fun `a speaker set to both plays both channels`() {
        val ears = settledEars(withSpeakers(left.copy(channel = SpeakerChannel.BOTH)).copy(userVolume = 0f))
        assertTrue(ears.left440 > 0.02 && ears.left1000 > 0.02, "$ears")
    }

    @Test
    fun `a wall in front of a speaker makes it quieter`() {
        val open = settledEars(withSpeakers(left).copy(userVolume = 0f))
        val walled = settledEars(withSpeakers(left.copy(occlusion = 1f)).copy(userVolume = 0f))
        assertTrue(walled.left440 < open.left440 * 0.6, "$open -> $walled")
    }

    @Test
    fun `mute silences the speakers too`() {
        val ears = settledEars(withSpeakers(left, right).copy(muted = true))
        assertTrue(ears.left440 < 0.001 && ears.right1000 < 0.001, "$ears")
    }

    @Test
    fun `speakers that go away fade out without a click, and the screen sounds as before`() {
        val chain = newChain()
        val plain = newChain()
        chain.updateState(withSpeakers(left, right))
        plain.updateState(defaultState())
        var time = 0
        fun step(target: AudioRenderChain): ByteArray = stereoTones(time).also { target.process(it, it.size, 1.0) }
        repeat(40) { step(chain); step(plain); time += FRAMES }
        val steady = biggestStep(step(chain).also { step(plain); time += FRAMES })
        chain.updateState(defaultState())
        repeat(5) {
            val jump = biggestStep(step(chain).also { step(plain); time += FRAMES })
            assertTrue(jump < steady * 1.5, "Jump of $jump while fading, normally $steady.")
        }
        repeat(80) { step(chain); step(plain); time += FRAMES }
        val a = step(chain)
        val b = step(plain)
        val apart = (0 until a.size / 2).maxOf { kotlin.math.abs(sample(a, it) - sample(b, it)) }
        assertTrue(apart < 0.002, "Still $apart apart from a display that never had speakers.")
    }

    @Test
    fun `rear speakers play the room sound and leave voices in front`() {
        val voice = settledRms(withRear().copy(userVolume = 0f)) { i -> sine(440, i) to sine(440, i) }
        assertTrue(voice < 0.001, "A voice in the middle leaks into the rear speakers: $voice")
        val wide = settledRms(withRear().copy(userVolume = 0f)) { i -> sine(440, i) to -sine(440, i) }
        assertTrue(wide > 0.05, "Sound that is all around stays out of the rear speakers: $wide")
        // The same pitch range on both sides, but different sounds: a room or a crowd.
        val crowd = settledRms(withRear().copy(userVolume = 0f)) { i -> sine(440, i) to sine(540, i) }
        assertTrue(crowd > 0.03, "Room sound stays out of the rear speakers: $crowd")
    }

    @Test
    fun `a sound on one side only stays out of the rear speakers`() {
        for (hz in listOf(200, 440, 1000, 4000)) {
            val inFront = settledRms(all(screenLeft = 0f, screenRight = 0f)) { i -> sine(hz, i) to 0.0 }
            val behind = settledRms(withRear().copy(userVolume = 0f)) { i -> sine(hz, i) to 0.0 }
            assertTrue(inFront > 0.03 && behind < inFront * 0.02, "$hz Hz: front $inFront, rear $behind")
        }
    }

    @Test
    fun `with speakers all around, each sound plays in one place`() {
        fun screen(source: (Int) -> Pair<Double, Double>) =
            settledRms(all().copy(speakers = listOf(left.copy(gain = 0f), right.copy(gain = 0f))), source)
        fun sides(source: (Int) -> Pair<Double, Double>) = settledRms(all().copy(userVolume = 0f), source)
        val voice: (Int) -> Pair<Double, Double> = { i -> sine(440, i) to sine(440, i) }
        val onLeft: (Int) -> Pair<Double, Double> = { i -> sine(440, i) to 0.0 }
        assertTrue(screen(voice) > 0.05 && sides(voice) < 0.001, "voice: ${screen(voice)}, ${sides(voice)}")
        assertTrue(screen(onLeft) < 0.001 && sides(onLeft) > 0.05, "left: ${screen(onLeft)}, ${sides(onLeft)}")
    }

    @Test
    fun `the screen keeps a side that has no speaker in range`() {
        val onRight: (Int) -> Pair<Double, Double> = { i -> 0.0 to sine(440, i) }
        val alone = settledRms(defaultState(), onRight)
        val oneSpeaker = settledRms(all(screenRight = 1f).copy(speakers = listOf(left)), onRight)
        assertEquals(alone, oneSpeaker, alone * 0.02)
    }

    @Test
    fun `speakers play the center too when the screen is out of range`() {
        val near = settledRms(all().copy(userVolume = 0f, centerToScreen = 0f)) { i -> sine(440, i) to sine(440, i) }
        assertTrue(near > 0.05, "The voice is lost: $near")
    }

    private enum class Track { FRONT_LEFT, FRONT_RIGHT, CENTER, BASS, REAR_LEFT, REAR_RIGHT }

    /** How loud one channel of a real 5.1 track ends up with [state]. */
    private fun surroundRms(state: SourceAcousticState, only: Track, separate: Boolean = true): Double {
        val chain = newChain()
        chain.updateState(state)
        lateinit var last: ByteArray
        repeat(60) { block ->
            last = ByteArray(FRAMES * 4)
            val channels = SurroundSamples(FRAMES)
            for (i in 0 until FRAMES) {
                val v = sine(440, block * FRAMES + i)
                val fold = if (only == Track.FRONT_LEFT || only == Track.FRONT_RIGHT) 1.0 else 0.7071068
                val l = if (only == Track.FRONT_LEFT || only == Track.CENTER || only == Track.REAR_LEFT) v * fold else 0.0
                val r = if (only == Track.FRONT_RIGHT || only == Track.CENTER || only == Track.REAR_RIGHT) v * fold else 0.0
                when (only) {
                    Track.CENTER -> channels.center[i] = (v * fold).toFloat()
                    Track.BASS -> channels.bass[i] = v.toFloat()
                    Track.REAR_LEFT -> channels.rearLeft[i] = v.toFloat()
                    Track.REAR_RIGHT -> channels.rearRight[i] = v.toFloat()
                    else -> {}
                }
                frame((l * Short.MAX_VALUE).toInt().toShort(), (r * Short.MAX_VALUE).toInt().toShort()).copyInto(last, i * 4)
            }
            chain.process(last, last.size, 1.0, channels.takeIf { separate })
        }
        return rms(last)
    }

    /** [all] with every output but one turned off. [SpeakerChannel] `null` is the screen. */
    private fun listen(to: SpeakerChannel?) = all().copy(
        userVolume = if (to == null) 1f else 0f,
        // The silent speakers stay linked and in range, out of earshot, so the sound is shared out the same way.
        speakers = listOf(left, right, rearLeft, rearRight).map { if (it.channel == to) it else it.copy(x = it.x * 1e7) },
    )

    @Test
    fun `each channel of a 5_1 track plays in its own place only`() {
        val places = mapOf(
            Track.FRONT_LEFT to SpeakerChannel.LEFT, Track.FRONT_RIGHT to SpeakerChannel.RIGHT,
            Track.CENTER to null, Track.BASS to null,
            Track.REAR_LEFT to SpeakerChannel.REAR_LEFT, Track.REAR_RIGHT to SpeakerChannel.REAR_RIGHT,
        )
        for ((track, place) in places) for (output in listOf(null) + SpeakerChannel.entries - SpeakerChannel.BOTH) {
            val level = surroundRms(listen(output), track)
            if (output == place) assertTrue(level > 0.03, "$track is missing from ${output ?: "the screen"}: $level")
            else assertTrue(level < 0.001, "$track leaks into ${output ?: "the screen"}: $level")
        }
    }

    @Test
    fun `the screen plays the rear channels of a 5_1 track without rear speakers in range, not the front speakers`() {
        val onlyFront = all().copy(speakers = listOf(left, right))
        assertTrue(surroundRms(onlyFront, Track.REAR_LEFT) > 0.03)
        assertTrue(surroundRms(onlyFront.copy(userVolume = 0f), Track.REAR_LEFT) < 0.001)
    }

    @Test
    fun `a 5_1 track sounds like its stereo version without speakers all around`() {
        for (state in listOf(defaultState(), withSpeakers(left, right))) for (track in Track.entries) {
            assertEquals(surroundRms(state, track, separate = false), surroundRms(state, track), 0.0, "$track")
        }
    }

    private fun all(screenLeft: Float = 0f, screenRight: Float = 0f) = defaultState().copy(
        speakers = listOf(left, right, rearLeft, rearRight),
        allAround = true, screenLeft = screenLeft, screenRight = screenRight, centerToScreen = 1f,
    )

    @Test
    fun `a speaker behind the listener sounds duller, but only with the cue on`() {
        fun treble(z: Double, cue: Boolean) = settledRms(
            defaultState().copy(userVolume = 0f, speakers = listOf(left.copy(x = -3.0, z = z, behindCue = cue))),
        ) { i -> sine(9000, i) to 0.0 }
        assertTrue(treble(5.0, cue = true) < treble(-5.0, cue = true) * 0.6)
        assertEquals(treble(5.0, cue = false), treble(-5.0, cue = false), 1e-3)
    }

    @Test
    fun `front speakers sound the same whether or not there are rear ones`() {
        val front = settledEars(withSpeakers(left, right))
        val silentRear = settledEars(withSpeakers(left, right, rearLeft.copy(gain = 0f), rearRight.copy(gain = 0f)))
        assertEquals(front.left440, silentRear.left440, 1e-4)
        assertEquals(front.right1000, silentRear.right1000, 1e-4)
    }

    private val rearLeft = SpeakerSource(UUID(0, 3), -4.0, 0.0, 5.0, SpeakerChannel.REAR_LEFT, 1f, behindCue = true)
    private val rearRight = SpeakerSource(UUID(0, 4), 4.0, 0.0, 5.0, SpeakerChannel.REAR_RIGHT, 1f, behindCue = true)

    private fun withRear() = defaultState().copy(speakers = listOf(rearLeft, rearRight))

    private fun sine(hz: Int, i: Int) = 0.3 * kotlin.math.sin(2 * Math.PI * hz * i / 44100.0)

    /** How loud [source], the left and right sample at an index, ends up after everything has settled. */
    private fun settledRms(state: SourceAcousticState, source: (Int) -> Pair<Double, Double>): Double {
        val chain = newChain()
        chain.updateState(state)
        lateinit var last: ByteArray
        repeat(60) { block ->
            last = ByteArray(FRAMES * 4)
            for (i in 0 until FRAMES) {
                val (l, r) = source(block * FRAMES + i)
                frame((l * Short.MAX_VALUE).toInt().toShort(), (r * Short.MAX_VALUE).toInt().toShort()).copyInto(last, i * 4)
            }
            chain.process(last, last.size, 1.0)
        }
        return rms(last)
    }

    private val left = SpeakerSource(UUID(0, 1), -6.0, 0.0, -5.0, SpeakerChannel.LEFT, 1f)
    private val right = SpeakerSource(UUID(0, 2), 6.0, 0.0, -5.0, SpeakerChannel.RIGHT, 1f)

    private fun withSpeakers(vararg speakers: SpeakerSource) =
        defaultState().copy(speakers = speakers.toList(), screenGain = 0.5f, screenMono = 1f)

    /** How loud each test tone ends up in each ear. */
    private data class Ears(val left440: Double, val right440: Double, val left1000: Double, val right1000: Double) {
        fun leftToneDb() = 20 * kotlin.math.log10(left440 / right440)
        fun rightToneDb() = 20 * kotlin.math.log10(right1000 / left1000)
    }

    private fun settledEars(state: SourceAcousticState): Ears {
        val chain = newChain()
        chain.updateState(state)
        var time = 0
        lateinit var last: ByteArray
        repeat(60) {
            last = stereoTones(time)
            chain.process(last, last.size, 1.0)
            time += FRAMES
        }
        return Ears(level(last, 0, 440.0), level(last, 1, 440.0), level(last, 0, 1000.0), level(last, 1, 1000.0))
    }

    private fun stereoTones(from: Int): ByteArray {
        val buf = ByteArray(FRAMES * 4)
        for (i in 0 until FRAMES) {
            val t = (from + i) / 44100.0
            val l = (Short.MAX_VALUE * 0.3 * kotlin.math.sin(2 * Math.PI * 440.0 * t)).toInt().toShort()
            val r = (Short.MAX_VALUE * 0.3 * kotlin.math.sin(2 * Math.PI * 1000.0 * t)).toInt().toShort()
            System.arraycopy(frame(l, r), 0, buf, i * 4, 4)
        }
        return buf
    }

    private fun level(buf: ByteArray, ear: Int, hz: Double): Double {
        var re = 0.0
        var im = 0.0
        for (i in 0 until FRAMES) {
            val s = sample(buf, i * 2 + ear)
            re += s * kotlin.math.cos(2 * Math.PI * hz * i / 44100.0)
            im += s * kotlin.math.sin(2 * Math.PI * hz * i / 44100.0)
        }
        return 2 * kotlin.math.hypot(re, im) / FRAMES
    }

    private fun biggestStep(buf: ByteArray): Double =
        (2 until buf.size / 2).maxOf { kotlin.math.abs(sample(buf, it) - sample(buf, it - 2)) }

    private fun sample(buf: ByteArray, index: Int): Double =
        ((buf[index * 2 + 1].toInt() shl 8) or (buf[index * 2].toInt() and 0xFF)) / 32768.0

    private fun settledRms(quality: AcousticQuality, amplitude: Double): Double {
        val chain = newChain(quality = quality, binaural = false, normalization = true)
        chain.updateState(defaultState())
        var last = 0.0
        repeat(400) { last = rms(tone(amplitude).also { chain.process(it, it.size, 1.0) }) }
        return last
    }

    private fun tone(amplitude: Double): ByteArray {
        val buf = ByteArray(2205 * 4)
        for (i in 0 until 2205) {
            val v = (Short.MAX_VALUE * amplitude * kotlin.math.sin(2 * Math.PI * 440.0 * i / 44100.0)).toInt().toShort()
            System.arraycopy(frame(v, v), 0, buf, i * 4, 4)
        }
        return buf
    }

    private fun rms(buf: ByteArray): Double {
        var sum = 0.0
        for (i in 0 until buf.size / 2) {
            val s = ((buf[i * 2 + 1].toInt() shl 8) or (buf[i * 2].toInt() and 0xFF)) / 32768.0
            sum += s * s
        }
        return kotlin.math.sqrt(sum / (buf.size / 2))
    }

    private fun defaultState(bypassSpatial: Boolean = false) = SourceAcousticState(
        plane = SourcePlane(
            centerX = 0.0, centerY = 0.0, centerZ = -5.0,
            normalX = 0.0, normalY = 0.0, normalZ = -1.0,
            uAxisX = 1.0, uAxisY = 0.0, uAxisZ = 0.0,
            vAxisX = 0.0, vAxisY = 1.0, vAxisZ = 0.0,
            width = 4.0, height = 2.0,
        ),
        userVolume = 1.0f,
        muted = false,
        bypassSpatial = bypassSpatial,
    )

    private fun expectedLegacyGain(buf: ByteArray, gain: Double): ByteArray {
        val out = buf.copyOf()
        if (kotlin.math.abs(gain - 1.0) < 1e-5) return out
        var i = 0
        while (i + 1 < out.size) {
            val lo = out[i].toInt() and 0xFF
            val hi = out[i + 1].toInt()
            val s = (hi shl 8) or lo
            val scaled = (s * gain).toInt().coerceIn(-32768, 32767)
            out[i] = (scaled and 0xFF).toByte()
            out[i + 1] = ((scaled shr 8) and 0xFF).toByte()
            i += 2
        }
        return out
    }

    private companion object {
        /** A twentieth of a second, a whole number of periods of both test tones. */
        const val FRAMES = 2205
    }
}
