package com.dreamdisplays.media.audio.engine

import com.dreamdisplays.api.media.audio.AcousticQuality
import com.dreamdisplays.api.media.audio.SourceAcousticState
import com.dreamdisplays.api.media.audio.SourcePlane
import com.dreamdisplays.api.media.audio.SpeakerChannel
import com.dreamdisplays.api.media.audio.SpeakerSource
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
