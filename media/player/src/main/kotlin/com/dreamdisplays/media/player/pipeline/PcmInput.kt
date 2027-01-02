// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
@file:OptIn(Experimental::class)

package com.dreamdisplays.media.player.pipeline

import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.media.audio.SurroundSamples
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

/**
 * Reads the sound that `FFmpeg` sends, always as 16-bit stereo. Without a WAV header, the bytes already are that and
 * pass through untouched. With one (see `MediaProcess.buildAudio`), the track may have more channels: they are folded
 * down the same way `FFmpeg` does it, and kept apart in [surround].
 *
 * The header is only read with the first sample, so opening this never waits for `FFmpeg`.
 */
internal class PcmInput(private val input: InputStream) : InputStream() {
    private var opened = false
    private var start = ByteArray(0)
    private var startAt = 0
    private var layout: Layout? = null
    private var raw = ByteArray(0)
    private var samples: SurroundSamples? = null

    /**
     * The separate channels of the last [read], or `null` when the track has none.
     */
    val surround: SurroundSamples? get() = samples

    override fun read(): Int {
        val frame = ByteArray(1)
        return if (read(frame, 0, 1) < 1) -1 else frame[0].toInt() and 0xFF
    }

    /**
     * Fills [buf] with as much as there is. For a surround track, [len] has to be whole stereo samples.
     */
    override fun read(buf: ByteArray, off: Int, len: Int): Int {
        if (len == 0) return 0
        if (!opened) open()
        val channels = layout ?: return readPlain(buf, off, len)
        val frames = len / STEREO_BYTES
        if (frames == 0) throw IOException("Surround sound can only be read in whole samples.")
        val wanted = frames * channels.count * SAMPLE_BYTES
        if (raw.size < wanted) raw = ByteArray(wanted)
        val got = input.readNBytes(raw, 0, wanted) / (channels.count * SAMPLE_BYTES)
        if (got == 0) return -1
        val out = samples?.takeIf { it.center.size >= got } ?: SurroundSamples(frames).also { samples = it }
        channels.fold(raw, got, buf, off, out)
        return got * STEREO_BYTES
    }

    override fun available(): Int = input.available()

    override fun close() = input.close()

    private fun readPlain(buf: ByteArray, off: Int, len: Int): Int {
        if (startAt == start.size) return input.read(buf, off, len)
        val n = minOf(len, start.size - startAt)
        start.copyInto(buf, off, startAt, startAt + n)
        startAt += n
        return n
    }

    private fun open() {
        opened = true
        val head = input.readNBytes(RIFF_BYTES)
        if (head.size < RIFF_BYTES || tag(head, 0) != "RIFF" || tag(head, 8) != "WAVE") {
            start = head
            return
        }
        var format: ByteBuffer? = null
        while (true) {
            val chunk = input.readNBytes(CHUNK_HEAD_BYTES)
            if (chunk.size < CHUNK_HEAD_BYTES) return // FFmpeg gave up before any sound
            if (tag(chunk, 0) == "data") break
            val size = ByteBuffer.wrap(chunk).order(ByteOrder.LITTLE_ENDIAN).getInt(4)
            if (size !in 0..MAX_CHUNK_BYTES) throw IOException("Broken sound header from FFmpeg.")
            val body = input.readNBytes(size + (size and 1))
            if (tag(chunk, 0) == "fmt ") format = ByteBuffer.wrap(body).order(ByteOrder.LITTLE_ENDIAN)
        }
        val fmt = format ?: throw IOException("Sound header from FFmpeg has no format.")
        val count = fmt.getShort(2).toInt()
        if (count == 2) return
        val mask = if (fmt.capacity() >= EXTENSIBLE_BYTES) fmt.getInt(MASK_AT) else 0
        layout = Layout.of(mask)?.takeIf { it.count == count }
            ?: throw IOException("Unknown sound layout from FFmpeg: $count channels, mask $mask.")
    }

    private fun tag(bytes: ByteArray, at: Int) = String(bytes, at, 4, Charsets.ISO_8859_1)

    /**
     * Where each channel sits in a sample, or -1 for one the track doesn't have.
     */
    private class Layout(
        val count: Int, private val center: Int, private val bass: Int,
        private val backLeft: Int, private val backRight: Int, private val sideLeft: Int, private val sideRight: Int,
    ) {
        /**
         * Turns everything down so that even all channels at full level together can't clip, like `FFmpeg`.
         */
        private val level = 1f / (1f + FOLD * listOf(center, backLeft, sideLeft).count { it >= 0 })

        fun fold(raw: ByteArray, frames: Int, stereo: ByteArray, off: Int, out: SurroundSamples) {
            val pcm = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN)
            val target = ByteBuffer.wrap(stereo).order(ByteOrder.LITTLE_ENDIAN)
            for (i in 0 until frames) {
                val at = i * count
                val mid = sample(pcm, at, center) * FOLD * level
                val rearLeft = (sample(pcm, at, backLeft) + sample(pcm, at, sideLeft)) * level
                val rearRight = (sample(pcm, at, backRight) + sample(pcm, at, sideRight)) * level
                val left = sample(pcm, at, 0) * level + mid + rearLeft * FOLD
                val right = sample(pcm, at, 1) * level + mid + rearRight * FOLD
                target.putShort(off + i * STEREO_BYTES, toShort(left))
                target.putShort(off + i * STEREO_BYTES + SAMPLE_BYTES, toShort(right))
                out.center[i] = mid / FULL_SCALE
                out.rearLeft[i] = rearLeft / FULL_SCALE
                out.rearRight[i] = rearRight / FULL_SCALE
                out.bass[i] = sample(pcm, at, bass) * level / FULL_SCALE
            }
        }

        private fun sample(pcm: ByteBuffer, at: Int, channel: Int): Float =
            if (channel < 0) 0f else pcm.getShort((at + channel) * SAMPLE_BYTES).toFloat()

        private fun toShort(value: Float): Short = value.roundToInt().coerceIn(-32768, 32767).toShort()

        companion object {
            private const val FOLD = SurroundSamples.REAR_IN_STEREO
            private const val FULL_SCALE = 32768f

            // The speaker bits of a WAV header. Channels come in this order.
            private const val FRONT = 0x3
            private const val CENTER = 0x4
            private const val BASS = 0x8
            private const val BACK_LEFT = 0x10
            private const val BACK_RIGHT = 0x20
            private const val SIDE_LEFT = 0x200
            private const val SIDE_RIGHT = 0x400
            private const val KNOWN = FRONT or CENTER or BASS or BACK_LEFT or BACK_RIGHT or SIDE_LEFT or SIDE_RIGHT

            fun of(mask: Int): Layout? {
                if (mask and FRONT != FRONT || mask and KNOWN.inv() != 0) return null
                fun place(bit: Int) = if (mask and bit == 0) -1 else Integer.bitCount(mask and (bit - 1))
                return Layout(
                    Integer.bitCount(mask), place(CENTER), place(BASS),
                    place(BACK_LEFT), place(BACK_RIGHT), place(SIDE_LEFT), place(SIDE_RIGHT),
                )
            }
        }
    }

    private companion object {
        const val SAMPLE_BYTES = 2
        const val STEREO_BYTES = 4
        const val RIFF_BYTES = 12
        const val CHUNK_HEAD_BYTES = 8
        const val MAX_CHUNK_BYTES = 1 shl 20

        /**
         * Size of the long format chunk that names the speakers, and where it does.
         */
        const val EXTENSIBLE_BYTES = 40
        const val MASK_AT = 20
    }
}
