// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.media.player.managers

import com.dreamdisplays.api.media.model.FramePixelFormat
import com.dreamdisplays.api.media.player.FrameUploader
import com.dreamdisplays.api.media.player.GpuTextureRef
import com.dreamdisplays.api.media.player.RenderExecutor
import com.dreamdisplays.api.media.stream.MediaStream
import com.dreamdisplays.api.media.stream.MediaStreamType
import com.dreamdisplays.media.player.events.PlayerEvents
import com.dreamdisplays.media.player.pipeline.PlaybackClock
import com.dreamdisplays.media.player.process.FFmpegBinary
import com.dreamdisplays.media.player.process.HwAccelBackend
import com.dreamdisplays.media.player.stream.ActiveStreams
import org.junit.jupiter.api.condition.DisabledOnOs
import org.junit.jupiter.api.condition.OS
import java.io.File
import java.nio.ByteBuffer
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The end of a video has to reach the player after a quality switch too. A shell script stands in for `FFmpeg`
 * and writes small frames: many for a URL with `long` in it, 1.5 seconds' worth for any other.
 */
@DisabledOnOs(OS.WINDOWS)
class QualitySwitchEndTest {
    private val ends = AtomicInteger()
    private val ended = CountDownLatch(1)
    private val aborted = CountDownLatch(1)
    private val firstFrame = CountDownLatch(1)
    private val terminated = AtomicBoolean()
    private val texture = object : GpuTextureRef {}

    private val script = File.createTempFile("fake-ffmpeg", ".sh").apply {
        writeText(
            """
            #!/bin/sh
            case "${'$'}*" in *s16le*) exit 0 ;; *long*) n=3000 ;; *) n=45 ;; esac
            pixels=${'$'}(printf '%0${SIZE * SIZE * 3}d' 0)
            while [ "${'$'}n" -gt 0 ]; do printf 'P6\n$SIZE $SIZE\n255\n%s' "${'$'}pixels"; n=${'$'}((n-1)); done
            """.trimIndent() + "\n",
        )
        setExecutable(true)
    }
    private val cachedPath = FFmpegBinary::class.java.getDeclaredField("cachedPath").apply { isAccessible = true }
    private val previousPath = cachedPath.get(FFmpegBinary)

    private val sessions = PlaybackSessionManager(
        debugLabel = "test",
        clock = PlaybackClock(),
        events = PlayerEvents(onError = {}, onSeek = {}, onLoopRestart = {}),
        terminated = terminated,
        getTextureSize = { SIZE to SIZE },
        getBrightness = { 1.0 },
        onStreamEnd = { _, _ -> ends.incrementAndGet(); ended.countDown() },
        onQualitySwitchAborted = { aborted.countDown() },
        renderExecutor = RenderExecutor { it() },
        uploaderFactory = { Uploader() },
        gpuYuvActive = false,
    )

    @BeforeTest
    fun useScript() = cachedPath.set(FFmpegBinary, script.path)

    @AfterTest
    fun cleanUp() {
        terminated.set(true)
        sessions.stop()
        sessions.cleanup()
        cachedPath.set(FFmpegBinary, previousPath)
        script.delete()
    }

    @Test
    fun `a video that ends after a quality switch reports its end once`() {
        switchQuality()

        val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5)
        while (!sessions.updateIncomingFrame(texture, SIZE, SIZE)) {
            assertTrue(System.nanoTime() < deadline, "The new quality never showed a picture.")
            Thread.sleep(5)
        }
        assertTrue(sessions.promoteIncoming())

        assertTrue(ended.await(5, TimeUnit.SECONDS), "The video ended, but the player was never told.")
        Thread.sleep(200)
        assertEquals(1, ends.get())
        assertEquals(1L, aborted.count, "The switch had worked, so it must not be undone.")
    }

    @Test
    fun `a new quality that ends before it is shown only cancels the switch`() {
        switchQuality()

        assertTrue(aborted.await(5, TimeUnit.SECONDS), "The switch should be cancelled.")
        assertEquals(0, ends.get(), "The picture on screen is still playing.")
    }

    private fun switchQuality() {
        sessions.start(streams("long"), 0L, 0, HwAccelBackend.NONE, onFirstFrame = { firstFrame.countDown() })
        assertTrue(firstFrame.await(5, TimeUnit.SECONDS))
        sessions.beginQualitySwitch(streams("short"), 0L, 0, HwAccelBackend.NONE)
    }

    // A public address that isn't http, so nothing is looked up or opened on the network.
    private fun streams(name: String): ActiveStreams {
        val video = stream("rtmp://8.8.8.8/$name", MediaStreamType.VIDEO)
        val audio = stream("rtmp://8.8.8.8/audio", MediaStreamType.AUDIO)
        return ActiveStreams([video], [audio], video, audio)
    }

    private fun stream(url: String, type: MediaStreamType) = MediaStream(
        url = url, type = type, codec = null, width = SIZE, height = SIZE, fps = 30.0, bitrate = null,
        audioTrackName = null, audioTrackLang = null,
    )

    private class Uploader : FrameUploader {
        override fun canUpload() = true
        override fun uploadInterleaved(target: GpuTextureRef, src: ByteBuffer, format: FramePixelFormat) = true
        override fun uploadPlanar(y: GpuTextureRef, u: GpuTextureRef, v: GpuTextureRef, src: ByteBuffer) = true
        override fun cleanup() = Unit
    }

    private companion object {
        const val SIZE = 16
    }
}
