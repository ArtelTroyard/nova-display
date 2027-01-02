// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.media.player.pipeline

import com.dreamdisplays.media.player.process.MediaProcess
import java.io.ByteArrayInputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PcmInputTest {
    private fun shorts(vararg values: Int): ByteArray =
        ByteBuffer.allocate(values.size * 2).order(ByteOrder.LITTLE_ENDIAN).apply { values.forEach { putShort(it.toShort()) } }.array()

    /** What FFmpeg writes to a pipe: no sizes, a LIST chunk, and the long format chunk for more than two channels. */
    private fun wav(channels: Int, mask: Int, vararg samples: Int): ByteArray {
        val format = if (channels > 2) 40 else 16
        val head = ByteBuffer.allocate(12 + 8 + format + 8 + 4 + 8).order(ByteOrder.LITTLE_ENDIAN)
        head.put("RIFF".toByteArray()).putInt(-1).put("WAVE".toByteArray())
        head.put("fmt ".toByteArray()).putInt(format)
        val at = head.position()
        head.putShort(at, if (channels > 2) -2 else 1).putShort(at + 2, channels.toShort())
        if (channels > 2) head.putInt(at + 20, mask)
        head.position(at + format)
        head.put("LIST".toByteArray()).putInt(4).put("INFO".toByteArray()).put("data".toByteArray()).putInt(-1)
        return head.array() + shorts(*samples)
    }

    private fun PcmInput.stereo(bytes: Int): List<Int> {
        val buf = ByteArray(bytes)
        val n = read(buf, 0, bytes)
        val pcm = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN)
        return (0 until n / 2).map { pcm.getShort(it * 2).toInt() }
    }

    @Test
    fun `raw stereo passes through untouched`() {
        val raw = ByteArray(1000) { (it * 7).toByte() }
        val input = PcmInput(ByteArrayInputStream(raw))
        assertContentEquals(raw, input.readAllBytes())
        assertNull(input.surround)
    }

    @Test
    fun `a stereo WAV gives exactly its samples`() {
        val input = PcmInput(ByteArrayInputStream(wav(2, 3, 100, -200, 300, -400)))
        assertEquals(listOf(100, -200, 300, -400), input.stereo(8))
        assertNull(input.surround)
    }

    @Test
    fun `a 5_1 track is folded down like FFmpeg does it, and kept apart`() {
        // Front left, front right, center, bass, back left, back right
        val input = PcmInput(ByteArrayInputStream(wav(6, 0x3F, 10000, 0, 0, 20000, 0, 0, 0, 0, 10000, 0, 0, 10000)))
        // FFmpeg: 1, 0.7071 and 0.7071, divided by their sum
        assertEquals(listOf(4142, 0, 2929, 2929 * 2), input.stereo(8))
        val channels = assertNotNull(input.surround)
        assertEquals(20000 * 0.41421 / 32768, channels.bass[0].toDouble(), 1e-4)
        assertEquals(2929.0 / 32768, channels.center[1].toDouble(), 1e-4)
        assertEquals(4142.0 / 32768, channels.rearRight[1].toDouble(), 1e-4)
        assertEquals(0f, channels.rearLeft[1])
    }

    @Test
    fun `a 7_1 track has its back and side channels behind`() {
        val input = PcmInput(ByteArrayInputStream(wav(8, 0x63F, 0, 0, 0, 0, 10000, 0, 10000, 0)))
        assertEquals(listOf(4531, 0), input.stereo(4))
        assertEquals(20000 * 0.32037 / 32768, assertNotNull(input.surround).rearLeft[0].toDouble(), 1e-4)
    }

    @Test
    fun `an ending inside a sample or a header is an ending`() {
        assertEquals(listOf(4142, 0), PcmInput(ByteArrayInputStream(wav(6, 0x3F, 10000, 0, 0, 0, 0, 0, 5, 5))).stereo(16))
        assertEquals(-1, PcmInput(ByteArrayInputStream(ByteArray(0))).read(ByteArray(8), 0, 8))
        assertEquals(-1, PcmInput(ByteArrayInputStream(wav(6, 0x3F).copyOf(30))).read(ByteArray(8), 0, 8))
    }

    @Test
    fun `an unknown layout is an error, not noise`() {
        val input = PcmInput(ByteArrayInputStream(wav(5, 0x107, 1, 2, 3, 4, 5)))
        assertFailsWith<IOException> { input.read(ByteArray(4), 0, 4) }
    }

    @Test
    fun `without speakers, FFmpeg gets the same arguments as always`() {
        assertEquals(listOf("-vn", "-f", "s16le", "-ar", "44100", "-ac", "2", "-"), MediaProcess.audioOutputArgs(44100, false))
        assertTrue("wav" in MediaProcess.audioOutputArgs(44100, true))
    }
}
