package com.dreamdisplays.media.source

import com.dreamdisplays.api.media.stream.MediaStream
import com.dreamdisplays.api.media.stream.MediaStreamType
import com.dreamdisplays.api.media.stream.StreamPreferences
import kotlin.test.Test
import kotlin.test.assertEquals

class DefaultStreamSelectorTest {
    private val selector = DefaultStreamSelector()

    private fun stream(
        url: String,
        type: MediaStreamType,
        height: Int? = null,
        fps: Double? = null,
        bitrate: Int? = null,
        width: Int? = height?.let { it * 16 / 9 },
    ) = MediaStream(
        url = url, type = type, codec = "avc1.4D401F",
        width = width, height = height, fps = fps, bitrate = bitrate,
        audioTrackName = null, audioTrackLang = null,
    )

    @Test
    fun muxedHlsVideoUsesDedicatedAudioOnlyRendition() {
        val v720 = stream(
            "https://euc12.playlist.ttvnw.net/v1/playlist/v720",
            MediaStreamType.VIDEO_AUDIO,
            720,
            60.0,
            3_400_000
        )
        val v1080 = stream(
            "https://euc12.playlist.ttvnw.net/v1/playlist/v1080",
            MediaStreamType.VIDEO_AUDIO,
            1080,
            60.0,
            6_800_000
        )
        val audioOnly =
            stream("https://euc12.playlist.ttvnw.net/v1/playlist/audio", MediaStreamType.AUDIO, bitrate = 160_000)

        val set = selector.select([v1080, v720, audioOnly], StreamPreferences(720, false, null, null, false))

        assertEquals(v720.url, set.videoStream?.url)
        assertEquals(audioOnly.url, set.audioStream?.url)
    }

    @Test
    fun tallVideoGoesByItsShorterSide() {
        val tall = [360, 480, 720, 1080, 2160].map { stream("tall-$it", MediaStreamType.VIDEO_AUDIO, it * 16 / 9, 30.0, width = it) }

        fun picked(target: Int) = selector.select(tall, StreamPreferences(target, false, null, null, false)).videoStream?.url

        // By height, 1080 only allowed the 480 x 853 one.
        assertEquals("tall-1080", picked(1080))
        assertEquals("tall-720", picked(720))
    }

    @Test
    fun muxedProgressiveVideoKeepsSameUrlAudio() {
        val muxed =
            stream("https://rr1.googlevideo.com/videoplayback?itag=18", MediaStreamType.VIDEO_AUDIO, 360, 30.0, 700_000)
        val adaptive =
            stream("https://rr1.googlevideo.com/videoplayback?itag=140", MediaStreamType.AUDIO, bitrate = 128_000)

        val set = selector.select([muxed, adaptive], StreamPreferences(720, false, null, null, false))

        assertEquals(muxed.url, set.videoStream?.url)
        assertEquals(muxed.url, set.audioStream?.url)
    }
}
