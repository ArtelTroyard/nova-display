package com.dreamdisplays.api.media.source.url

import com.dreamdisplays.api.media.source.YouTubeUrls
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class YouTubeUrlsTest {
    @Test
    fun bareVideoIdIsAccepted() {
        assertEquals(VIDEO_ID, YouTubeUrls.extractVideoId(" $VIDEO_ID "))
    }

    @Test
    fun watchUrlQueryIsParsedByParameterName() {
        assertEquals(
            VIDEO_ID,
            YouTubeUrls.extractVideoId("https://www.youtube.com/watch?feature=share&v=$VIDEO_ID&t=43")
        )
    }

    @Test
    fun schemelessShortsEmbedAndLiveUrlsAreAccepted() {
        assertEquals(VIDEO_ID, YouTubeUrls.extractVideoId("youtube.com/shorts/$VIDEO_ID?feature=share"))
        assertEquals(VIDEO_ID, YouTubeUrls.extractVideoId("www.youtube.com/embed/$VIDEO_ID"))
        assertEquals(VIDEO_ID, YouTubeUrls.extractVideoId("m.youtube.com/live/$VIDEO_ID"))
    }

    @Test
    fun shortUrlIsParsedByHostAndPathSegment() {
        assertEquals(VIDEO_ID, YouTubeUrls.extractVideoId("https://youtu.be/$VIDEO_ID?si=abc"))
    }

    @Test
    fun lookalikeHostsAreRejected() {
        assertNull(YouTubeUrls.extractVideoId("https://notyoutube.com/watch?v=$VIDEO_ID"))
        assertNull(YouTubeUrls.extractVideoId("https://youtube.com.evil.example/watch?v=$VIDEO_ID"))
    }

    @Test
    fun buildersRequireValidatedIds() {
        assertEquals("https://www.youtube.com/watch?v=$VIDEO_ID", YouTubeUrls.watchUrl(VIDEO_ID))
        assertEquals("https://i.ytimg.com/vi/$VIDEO_ID/hqdefault.jpg", YouTubeUrls.thumbnailUrl(VIDEO_ID))
        assertFailsWith<IllegalArgumentException> { YouTubeUrls.watchUrl("not-a-video-id") }
    }

    @Test
    fun playlistLinksGiveTheirId() {
        for (link in listOf(
            "https://www.youtube.com/playlist?list=$PLAYLIST_ID",
            "youtube.com/playlist?list=$PLAYLIST_ID&si=abc",
            "https://music.youtube.com/playlist?list=$PLAYLIST_ID",
            "https://www.youtube.com/watch?list=$PLAYLIST_ID",
        )) assertEquals(PLAYLIST_ID, YouTubeUrls.extractPlaylistId(link), link)
    }

    @Test
    fun aVideoOpenedFromAPlaylistIsStillOneVideo() {
        assertNull(YouTubeUrls.extractPlaylistId("https://www.youtube.com/watch?v=$VIDEO_ID&list=$PLAYLIST_ID&index=2"))
        assertNull(YouTubeUrls.extractPlaylistId("https://youtu.be/$VIDEO_ID?list=$PLAYLIST_ID"))
        assertEquals(VIDEO_ID, YouTubeUrls.extractVideoId("https://www.youtube.com/watch?list=$PLAYLIST_ID&v=$VIDEO_ID"))
    }

    @Test
    fun otherLinksAreNotPlaylists() {
        for (link in listOf(
            null, "", VIDEO_ID, "https://www.youtube.com/playlist", "https://www.youtube.com/playlist?list=",
            "https://www.youtube.com/playlist?list=a%22%2Fb", "https://notyoutube.com/playlist?list=$PLAYLIST_ID",
            "https://youtube.com.evil.example/playlist?list=$PLAYLIST_ID", "https://example.com/list.m3u8?list=$PLAYLIST_ID",
        )) assertNull(YouTubeUrls.extractPlaylistId(link), "$link")
    }

    private companion object {
        const val PLAYLIST_ID = "PLZHQObOWTQDPD3MizzM2xVFitgF8hE_ab"
        const val VIDEO_ID = "dQw4w9WgXcQ"
    }
}
