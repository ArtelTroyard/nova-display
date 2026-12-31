// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.media.player.pipeline

import com.dreamdisplays.api.media.model.FramePixelFormat
import com.dreamdisplays.api.media.player.FrameUploader
import com.dreamdisplays.api.media.player.GpuTextureRef
import java.nio.ByteBuffer
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What a paused display shows (#180, #181). Each frame is one byte: its number. */
class FramePrebufferParkedTest {
    private object Texture : GpuTextureRef

    private val onDisplay = CopyOnWriteArrayList<Int>()
    private val onPreview = CopyOnWriteArrayList<Int>()
    private val parked = AtomicBoolean(true)
    private val surface = FrameSurface("test", {
        object : FrameUploader {
            override fun canUpload() = true
            override fun uploadInterleaved(target: GpuTextureRef, src: ByteBuffer, format: FramePixelFormat): Boolean =
                onDisplay.add(src.get(0).toInt())

            override fun uploadPlanar(y: GpuTextureRef, u: GpuTextureRef, v: GpuTextureRef, src: ByteBuffer) = false
            override fun cleanup() {}
        }
    })

    @Volatile
    private var clockNanos = -1L
    private var started = false
    private val prebuffer = FramePrebuffer.create(
        surface, FRAME_NS, { clockNanos }, { started = true }, AtomicBoolean(), AtomicBoolean(), "test", parkFlag = parked,
    ).also { it.onPresent = { buf -> onPreview.add(buf.get(0).toInt()) } }

    @AfterTest
    fun stop() = prebuffer.abort()

    private fun submit(number: Int) {
        val frame = surface.allocateFrameBuffer(1).put(0, number.toByte())
        prebuffer.submit(frame, number * FRAME_NS, 1)
    }

    /** Lets the render thread's upload run for [millis] ms. */
    private fun render(millis: Long = 200L) {
        val end = System.nanoTime() + millis * 1_000_000L
        while (System.nanoTime() < end) {
            surface.updateFrame(Texture, 1, 1, 1, 1)
            Thread.sleep(2)
        }
    }

    @Test
    fun aSeekWhilePausedShowsExactlyOneFrame() {
        prebuffer.showOneFrameWhileParked()
        assertTrue(prebuffer.needsParkedFrame())
        submit(1)
        submit(2)
        render()

        assertEquals(listOf(1), onDisplay.toList())
        assertEquals(listOf(1), onPreview.toList())
        assertFalse(prebuffer.needsParkedFrame())
        assertFalse(started, "playback must not start while paused")
    }

    @Test
    fun aPausedDisplayWithoutASeekShowsNothingNew() {
        submit(1)
        render()

        assertEquals(emptyList(), onDisplay.toList())
        assertEquals(emptyList(), onPreview.toList())
    }

    /** The numbers a menu preview starts from when it is opened now. */
    private fun shown(): List<Int> = buildList { surface.readShown { add(it.get(0).toInt()) } }

    @Test
    fun aPreviewOpenedLaterStartsFromThePictureOnTheDisplay() {
        assertEquals(emptyList(), shown(), "nothing was shown yet")

        // No preview is open while these two reach the display, a few milliseconds apart.
        for (number in 5..6) {
            surface.present(surface.allocateFrameBuffer(1).put(0, number.toByte()))
            surface.updateFrame(Texture, 1, 1, 1, 1)
        }
        assertEquals(listOf(6), shown())
        // Handed over but not on the display yet, and the shown frame's buffer isn't given out for reuse.
        surface.present(surface.takeOrAllocate(1).put(0, 7))
        assertEquals(listOf(6), shown())

        surface.updateFrame(Texture, 1, 1, 1, 1)
        assertEquals(listOf(7), shown())
        surface.clear()
        assertEquals(emptyList(), shown())
    }

    @Test
    fun aDisplayPausedBeforeItsFirstPictureShowsThatOne() {
        prebuffer.showFirstFrameWhileParked()
        assertTrue(prebuffer.needsParkedFrame())
        submit(1)
        submit(2)
        render()

        assertEquals(listOf(1), onDisplay.toList())
        assertFalse(started, "playback must not start while paused")
    }

    @Test
    fun aDisplayPausedAfterItsFirstPictureKeepsIt() {
        parked.set(false)
        submit(1)
        render()
        parked.set(true)
        prebuffer.showFirstFrameWhileParked()
        assertFalse(prebuffer.needsParkedFrame())
        submit(2)
        render()

        assertEquals(listOf(1), onDisplay.toList())
    }

    @Test
    fun displayCatchesUpWithThePreviewWhenPaused() {
        // Three frames were handed over and shown in the preview, but the clock stopped before they were due.
        clockNanos = 0L
        for (number in 5..7) surface.present(surface.allocateFrameBuffer(1).put(0, number.toByte()), number * FRAME_NS)
        render(50L)

        assertEquals(7, onDisplay.last())
    }

    private companion object {
        const val FRAME_NS = 33_000_000L
    }
}
