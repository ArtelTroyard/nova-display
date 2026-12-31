// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.media.player

import com.dreamdisplays.api.media.model.DreamMediaException
import com.dreamdisplays.api.media.model.VideoQuality
import com.dreamdisplays.api.media.player.CacheInvalidator
import com.dreamdisplays.api.media.player.FrameUploaderFactory
import com.dreamdisplays.api.media.player.PlaybackConfig
import com.dreamdisplays.api.media.player.PlaybackEnvironment
import com.dreamdisplays.api.media.player.PlaybackHost
import com.dreamdisplays.api.media.player.RenderExecutor
import com.dreamdisplays.api.media.source.MediaMetadata
import com.dreamdisplays.api.media.source.MediaResolverRegistry
import com.dreamdisplays.api.media.source.MediaResolverService
import com.dreamdisplays.api.media.source.MediaSource
import com.dreamdisplays.api.media.source.ResolvedMedia
import com.dreamdisplays.api.media.stream.MediaStream
import com.dreamdisplays.api.media.stream.MediaStreamType
import com.dreamdisplays.api.media.stream.StreamPreferences
import com.dreamdisplays.api.media.stream.StreamSelector
import com.dreamdisplays.api.media.stream.StreamSet
import com.dreamdisplays.api.playback.model.PlaybackMode
import com.dreamdisplays.media.player.process.GoogleVideoRangeProxy
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * YouTube refuses a video while its display is still paused, and Play arrives during the new lookup. No stream
 * is ever opened here: [Host.cancelQualityHandoff] is the last step before that, and the test stops there.
 */
class MediaPlayerRefusalTest {
    private val streamUrl = "https://rr1.googlevideo.com/videoplayback?id=test&itag=137&clen=1000"
    private val lookupStarted = Semaphore(0)
    private val finishLookup = Semaphore(0)
    private val refusalHandled = CountDownLatch(1)
    private val startAttempted = CountDownLatch(1)

    private val player = MediaPlayer("https://youtu.be/test", "", Host(), Environment())

    @AfterTest
    fun stopPlayer() {
        finishLookup.release(10)
        player.stop()
    }

    @Test
    fun `play during the lookup after a refused video starts it`() {
        refuseWhilePaused()

        player.play()
        finishLookup.release()

        assertTrue(startAttempted.await(3, TimeUnit.SECONDS), "Play was lost, so the video never starts.")
    }

    @Test
    fun `a video refused while paused stays paused after the lookup`() {
        refuseWhilePaused()

        finishLookup.release()

        assertFalse(startAttempted.await(500, TimeUnit.MILLISECONDS), "Nobody pressed Play.")
    }

    @Test
    fun `pause after play during the lookup keeps it paused`() {
        refuseWhilePaused()

        player.play()
        player.pause()
        finishLookup.release()

        assertFalse(startAttempted.await(500, TimeUnit.MILLISECONDS), "The last button pressed was Pause.")
    }

    /** Leaves the player looking the video up again, with that lookup waiting for [finishLookup]. */
    private fun refuseWhilePaused() {
        assertTrue(lookupStarted.tryAcquire(3, TimeUnit.SECONDS))
        player.pause()
        finishLookup.release()
        val initialized = CountDownLatch(1)
        player.whenInitialized { initialized.countDown() }
        assertTrue(initialized.await(3, TimeUnit.SECONDS))

        // The player ignores the report until its control thread has settled on Paused.
        val deadline = System.nanoTime() + 3_000_000_000L
        while (refusalHandled.count > 0L && System.nanoTime() < deadline) {
            GoogleVideoRangeProxy.notifyRefusing(streamUrl)
            refusalHandled.await(20, TimeUnit.MILLISECONDS)
        }
        assertTrue(lookupStarted.tryAcquire(3, TimeUnit.SECONDS), "The refusal should start a new lookup.")
    }

    private inner class Host : PlaybackHost {
        override val uuid: UUID = UUID(0L, 0L)
        override val quality = VideoQuality.Fixed(1080)
        override val textureWidth = 16
        override val textureHeight = 16
        override val isPaused = false
        override val effectiveMode = PlaybackMode.SYNCED
        override val shouldLoopOnEnd = false
        override var videoContentAspect = 0.0
        override var mediaError: DreamMediaException? = null
        override fun afterSeek() = Unit
        override fun beginQualityHandoff() = Unit
        override fun reloadTexture() = Unit
        override fun onPlaybackEnded(positionNanos: Long) = Unit

        override fun cancelQualityHandoff() {
            startAttempted.countDown()
            throw IllegalStateException("The test stops before a stream is opened.")
        }
    }

    private inner class Environment : PlaybackEnvironment {
        override val config = object : PlaybackConfig {
            override val defaultDisplayVolume = 1.0
            override val useHwAccel = false
            override val isPremium = false
            override val gpuYuvActive = false
        }
        override val renderExecutor = RenderExecutor { it() }
        override val uploaderFactory = FrameUploaderFactory { error("No picture is uploaded in this test.") }
        override val cacheInvalidator = CacheInvalidator { refusalHandled.countDown() }

        override fun resolverChain() = object : MediaResolverRegistry {
            override val resolvers: List<MediaResolverService> = []
            override fun register(resolver: MediaResolverService) = Unit
            override fun unregister(resolver: MediaResolverService) = Unit
            override fun prefetch(source: MediaSource) = Unit
            override fun resolve(source: MediaSource): ResolvedMedia {
                lookupStarted.release()
                finishLookup.acquire()
                return ResolvedMedia(
                    streams = [stream(MediaStreamType.VIDEO), stream(MediaStreamType.AUDIO)],
                    metadata = MediaMetadata.UNKNOWN.copy(durationMs = 63_000L),
                    isLive = false,
                    isSeekable = true,
                )
            }
        }

        override fun streamSelector() = object : StreamSelector {
            override fun select(streams: List<MediaStream>, preferences: StreamPreferences) =
                StreamSet(streams[0], streams[1], streams)
        }
    }

    private fun stream(type: MediaStreamType) = MediaStream(
        url = streamUrl, type = type, codec = null, width = 1920, height = 1080, fps = 30.0, bitrate = null,
        audioTrackName = null, audioTrackLang = null,
    )
}
