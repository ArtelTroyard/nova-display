package com.dreamdisplays.media.player.process

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LiveHlsSessionTest {
    private val playlistUrl = "https://live.example.com/a/live.m3u8"

    /** A live stream with one-second segments; [first]..[last] is what its playlist lists. */
    private inner class FakeStream(@Volatile var first: Long, @Volatile var last: Long) : LiveHlsSession.Fetcher {
        val requests = ConcurrentHashMap<String, Int>()
        val gates = ConcurrentHashMap<Long, CountDownLatch>()

        @Volatile
        var playlist: () -> String = {
            "#EXTM3U\n#EXT-X-TARGETDURATION:1\n#EXT-X-MEDIA-SEQUENCE:$first\n" +
                (first..last).joinToString("") { "#EXTINF:1.0,\n../seg/$it.ts?sig=x\n" }
        }

        @Volatile
        var down = false

        override fun fetch(url: String): LiveHlsSession.Fetched {
            requests.merge(url, 1, Int::plus)
            if (down) throw IOException("down")
            if (url == playlistUrl) return LiveHlsSession.Fetched(url, playlist().toByteArray())
            val seq = url.substringAfter("https://live.example.com/seg/").substringBefore(".ts").toLongOrNull()
            seq?.let { gates[it] }?.let { if (!it.await(10, TimeUnit.SECONDS)) throw IOException("never released") }
            return LiveHlsSession.Fetched(url, "data of $url".toByteArray())
        }

        fun asked(seq: Long) = requests["https://live.example.com/seg/$seq.ts?sig=x"] ?: 0
    }

    private val open = ArrayList<LiveHlsSession>()

    private fun session(stream: FakeStream) = LiveHlsSession(playlistUrl, stream, retryDelayMs = 1L).also { open += it }

    @AfterTest
    fun closeAll() = open.forEach { it.close() }

    private fun names(playlist: String) = playlist.lines().filter { it.isNotEmpty() && !it.startsWith("#") }

    private fun until(what: String, condition: () -> Boolean) {
        val deadline = System.nanoTime() + 5_000_000_000L
        while (!condition()) {
            assertTrue(System.nanoTime() < deadline, "Timed out: $what")
            Thread.sleep(10)
        }
    }

    @Test
    fun `the last three segments load before anyone asks and the first playlist lists everything`() {
        val stream = FakeStream(10, 15)
        val session = session(stream)
        assertTrue(session.start())
        until("three segments requested") { (13L..15L).all { stream.asked(it) == 1 } }
        assertEquals(0, stream.asked(12))
        val playlist = session.playlist()
        assertEquals((10L..15L).map { "$it.ts" }, names(playlist))
        assertTrue("#EXT-X-MEDIA-SEQUENCE:10" in playlist)
        assertContentEquals("data of https://live.example.com/seg/13.ts?sig=x".toByteArray(), session.read("13.ts"))
        assertEquals(1, stream.asked(13), "A segment that is already here isn't downloaded again.")
        session.read("11.ts")
        assertEquals(1, stream.asked(11), "An older one is fetched on demand.")
    }

    @Test
    fun `a new segment is listed only once it has arrived`() {
        val stream = FakeStream(10, 12)
        val session = session(stream).also { it.start() }
        val gate = CountDownLatch(1).also { stream.gates[13] = it }
        stream.last = 13
        until("the new segment is requested") { stream.asked(13) == 1 }
        assertEquals("12.ts", names(session.playlist()).last())
        gate.countDown()
        until("the new segment is listed") { names(session.playlist()).last() == "13.ts" }
    }

    @Test
    fun `init segments, keys and discontinuities survive the rewrite`() {
        val stream = FakeStream(0, 0)
        stream.playlist = {
            "#EXTM3U\n#EXT-X-TARGETDURATION:2\n#EXT-X-MAP:URI=\"init.mp4\"\n#EXTINF:2.0,\ns1\n" +
                "#EXT-X-DISCONTINUITY\n#EXT-X-KEY:METHOD=AES-128,URI=\"k.bin\"\n#EXTINF:2.0,\ns2.mp4\n"
        }
        val session = session(stream)
        assertTrue(session.start())
        val lines = session.playlist().lines()
        val init = lines.first { it.startsWith("#EXT-X-MAP") }.substringAfter('"').substringBefore('"')
        assertContentEquals("data of https://live.example.com/a/init.mp4".toByteArray(), session.read(init))
        assertTrue("#EXT-X-KEY:METHOD=AES-128,URI=\"https://live.example.com/a/k.bin\"" in lines)
        assertTrue(lines.indexOf("#EXT-X-DISCONTINUITY") in lines.indexOf("0.m4s")..lines.indexOf("1.mp4"))
    }

    @Test
    fun `anything but a plain live playlist is left alone`() {
        val stream = FakeStream(0, 3)
        for (body in listOf(
            "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=1\nlow.m3u8\n",
            "#EXTM3U\n#EXTINF:1,\n#EXT-X-BYTERANGE:10@0\na.ts\n",
            "#EXTM3U\n#EXTINF:1,\na.ts\n#EXT-X-ENDLIST\n",
            "#EXTM3U\n",
        )) {
            stream.playlist = { body }
            assertFalse(session(stream).start(), body)
        }
        stream.playlist = { "<html>" }
        assertFailsWith<IOException> { session(stream).start() }
    }

    @Test
    fun `a stream that starts over is followed`() {
        val stream = FakeStream(100, 105)
        val session = session(stream).also { it.start() }
        stream.first = 0
        stream.last = 3
        until("the new numbers are listed") { names(session.playlist()) == listOf("0.ts", "1.ts", "2.ts", "3.ts") }
    }

    @Test
    fun `a dead playlist is reported and not joined again`() {
        val stream = FakeStream(0, 3)
        val session = session(stream).also { it.start() }
        assertTrue(session.usable)
        stream.down = true
        until("the failure shows") { runCatching { session.playlist() }.isFailure }
        assertFalse(session.usable)
    }

    @Test
    fun `old segments are dropped and a closed session answers with an error`() {
        val stream = FakeStream(0, 5)
        val session = session(stream).also { it.start() }
        stream.last = 30
        until("the newest arrived") { names(session.playlist()).last() == "30.ts" }
        session.read("5.ts")
        assertEquals(2, stream.asked(5), "It was dropped, so it had to be fetched again.")
        session.close()
        assertFailsWith<IOException> { session.playlist() }
        assertFailsWith<IOException> { session.read("30.ts") }
    }

    @Test
    fun `readers of one stream share a session and get it over loopback`() {
        val stream = FakeStream(0, 5)
        val a = assertNotNull(LiveReadAhead.open(playlistUrl, stream))
        val b = assertNotNull(LiveReadAhead.open(playlistUrl, stream))
        assertEquals(a.url, b.url)

        fun get(url: String, from: Int? = null) = (URI(url).toURL().openConnection() as HttpURLConnection).apply {
            from?.let { setRequestProperty("Range", "bytes=$it-") }
        }
        assertEquals(a.playlist(), get(a.url).inputStream.readBytes().decodeToString())
        val segment = URI(a.url).resolve("5.ts").toString()
        val data = "data of https://live.example.com/seg/5.ts?sig=x"
        assertEquals(data, get(segment).inputStream.readBytes().decodeToString())
        assertContentEquals(data.toByteArray(), b.read(segment))
        val tail = get(segment, from = 8)
        assertEquals(206, tail.responseCode)
        assertEquals(data.drop(8), tail.inputStream.readBytes().decodeToString())
        assertEquals(404, get(URI(a.url).resolve("99.ts").toString()).responseCode)
        assertEquals(404, get(a.url.replace(Regex("/[0-9a-f]{32}/"), "/00/")).responseCode)
        assertNull(LiveReadAhead.open("https://live.example.com/stream.flv", stream))
    }
}
