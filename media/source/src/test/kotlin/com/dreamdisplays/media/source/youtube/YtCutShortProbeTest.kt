// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.media.source.youtube

import com.dreamdisplays.media.source.youtube.model.YtStream
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class YtCutShortProbeTest {
    private val asked = mutableListOf<Triple<String, Long, Long>>()

    private fun stream(app: String, itag: Int, length: Long?, seconds: Long = 200L, live: Boolean = false) = YtStream(
        url = "https://rr1---sn-abc.googlevideo.com/videoplayback?itag=$itag&c=$app" + (length?.let { "&clen=$it" } ?: ""),
        mimeType = "video/mp4", container = "mp4", protocol = "https", resolution = "720p", width = 1280, height = 720,
        audioTrackId = null, audioTrackName = null, vcodec = "avc1", acodec = "mp4a", fps = 30.0, tbrKbps = 100.0,
        hasVideo = true, hasAudio = true, isLive = live, isSeekable = !live, durationNanos = seconds * 1_000_000_000L,
    )

    private fun probe(status: (url: String) -> Int) = YtCutShortProbe { url, from, to ->
        asked += Triple(url, from, to)
        status(url)
    }

    @Test
    fun `streams of an app YouTube cuts off are dropped and the rest kept`() {
        val visionOs = listOf(stream("VISIONOS", 137, 9_000_000L), stream("VISIONOS", 140, 3_000_000L))
        val tv = listOf(stream("TVHTML5", 137, 9_000_000L))
        val kept = probe { if ("c=VISIONOS" in it) 403 else 206 }.withoutCutShort(visionOs + tv)
        assertEquals(tv, kept)
        assertEquals(2, asked.size, "One request per app.")
        assertTrue("itag=140" in asked[0].first, "The smallest stream is asked.")
        assertEquals(2_999_999L, asked[0].third, "The very end is what gets refused.")
    }

    @Test
    fun `streams that play in full are left alone`() {
        val streams = listOf(stream("VISIONOS", 137, 9_000_000L))
        assertEquals(streams, probe { 206 }.withoutCutShort(streams))
    }

    @Test
    fun `live and short videos are not asked about`() {
        val streams = listOf(
            stream("VISIONOS", 137, 9_000L, live = true), stream("VISIONOS", 137, 9_000L, seconds = 10L),
            stream("VISIONOS", 18, length = null),
        )
        assertEquals(streams, probe { 403 }.withoutCutShort(streams))
        assertTrue(asked.isEmpty())
    }

    @Test
    fun `a failed check never costs a playable stream`() {
        val streams = listOf(stream("VISIONOS", 137, 9_000_000L))
        assertEquals(streams, YtCutShortProbe { _, _, _ -> throw IOException("timeout") }.withoutCutShort(streams))
    }
}
