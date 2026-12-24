// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.core.server.playlist

import com.dreamdisplays.api.playback.model.QueueEntry
import com.dreamdisplays.core.server.storage.QueueCodec
import kotlinx.io.IOException
import kotlin.test.*

class PlaylistTest {
    private fun ids(count: Int) = (1..count).map { "video%06d".format(it) }

    private fun plan(count: Int, startNow: Boolean = false, queued: Int = 0, max: Int = 25) =
        PlaylistQueue.plan(LIST, ids(count), "en", startNow, queued, max)

    @Test
    fun `a long playlist stops at the cap`() {
        val plan = assertNotNull(plan(100))
        assertEquals(PlaylistQueue.MAX_VIDEOS, plan.size)
        assertTrue(plan.cut)
        assertNull(plan.playNow)
        assertEquals(QueueEntry("https://www.youtube.com/watch?v=video000001", "en", LIST), plan.queued.first())
    }

    @Test
    fun `starting now counts the first video toward the cap`() {
        val plan = assertNotNull(plan(100, startNow = true))
        assertEquals(20, plan.size)
        assertEquals("https://www.youtube.com/watch?v=video000001", plan.playNow?.url)
        assertEquals("https://www.youtube.com/watch?v=video000002", plan.queued.first().url)
    }

    @Test
    fun `the server's queue limit still holds`() {
        assertEquals(3, plan(10, queued = 22)?.size)
        assertEquals(true, plan(10, queued = 22)?.cut)
        assertNull(plan(10, queued = 25))
        assertNull(plan(10, queued = 30))
        assertEquals(1, plan(10, startNow = true, max = 0)?.size)
    }

    @Test
    fun `a short playlist fits whole`() {
        assertEquals(false, plan(4)?.cut)
        assertEquals(false, plan(20)?.cut)
        assertEquals(1, plan(1, startNow = true)?.size)
    }

    @Test
    fun `only playlist videos hold the display and saving keeps the mark`() {
        val single = QueueEntry("https://youtu.be/dQw4w9WgXcQ")
        assertFalse(PlaylistQueue.holdsPlaylist([]))
        assertFalse(PlaylistQueue.holdsPlaylist([single]))
        val mixed = listOf(single) + assertNotNull(plan(2)).queued
        assertTrue(PlaylistQueue.holdsPlaylist(mixed))
        assertEquals<List<QueueEntry>>(mixed, QueueCodec.decode(QueueCodec.encode(mixed)))
    }

    @Test
    fun `queues saved by older versions still load`() {
        val old = """[{"url":"https://youtu.be/dQw4w9WgXcQ","lang":"en"},{"url":"https://youtu.be/dQw4w9WgXcQ"}]"""
        assertEquals(2, QueueCodec.decode(old).size)
        assertFalse(PlaylistQueue.holdsPlaylist(QueueCodec.decode(old)))
    }

    private fun video(id: String, list: String = LIST, badge: String = "3:21", type: String = "LOCKUP_CONTENT_TYPE_VIDEO") =
        """{"lockupViewModel":{"contentId":"$id","contentType":"$type","contentImage":{"thumbnailViewModel":{"overlays":[
        {"thumbnailBottomOverlayViewModel":{"badges":[{"thumbnailBadgeViewModel":{"text":"$badge"}}]}}]}},"rendererContext":
        {"commandContext":{"onTap":{"innertubeCommand":{"watchEndpoint":{"videoId":"$id","playlistId":"$list"}}}}}}}"""

    private fun page(vararg items: String) =
        """{"contents":{"twoColumnBrowseResultsRenderer":{"tabs":[{"tabRenderer":{"content":{"sectionListRenderer":
        {"contents":[{"itemSectionRenderer":{"contents":[${items.joinToString(",")}]}}]}}}}]}}}"""

    @Test
    fun `playlist videos are read in order without live streams, repeats or suggestions`() {
        val body = page(
            video("bbbbbbbbbbb"), video("aaaaaaaaaaa"), video("livelivelive".take(11), badge = "LIVE"),
            video("bbbbbbbbbbb"), video("suggestion1", list = "PLother"), video(LIST, type = "LOCKUP_CONTENT_TYPE_PLAYLIST"),
        )
        assertEquals(listOf("bbbbbbbbbbb", "aaaaaaaaaaa"), YouTubePlaylist.parseVideoIds(body, LIST))
    }

    @Test
    fun `the older page layout is read too`() {
        val body = page(
            """{"playlistVideoRenderer":{"videoId":"aaaaaaaaaaa","isPlayable":true,"lengthText":{"simpleText":"1:00"}}}""",
            """{"playlistVideoRenderer":{"videoId":"bbbbbbbbbbb","isPlayable":false,"lengthText":{"simpleText":"1:00"}}}""",
            """{"playlistVideoRenderer":{"videoId":"ccccccccccc","isPlayable":true}}""",
        )
        assertEquals(listOf("aaaaaaaaaaa"), YouTubePlaylist.parseVideoIds(body, LIST))
    }

    @Test
    fun `a private playlist gives nothing and a broken answer fails`() {
        assertEquals([], YouTubePlaylist.parseVideoIds("""{"alerts":[]}""", LIST))
        assertFailsWith<IOException> { YouTubePlaylist.parseVideoIds("<html>", LIST) }
        assertFailsWith<IOException> { YouTubePlaylist.parseVideoIds("[]", LIST) }
    }

    private companion object {
        const val LIST = "PLZHQObOWTQDPD3MizzM2xVFitgF8hE_ab"
    }
}
