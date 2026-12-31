package com.dreamdisplays.media.player.process

import com.dreamdisplays.media.player.util.daemon
import com.dreamdisplays.media.runtime.security.MediaHostGuard
import com.dreamdisplays.shared.policy.MediaHosts
import com.dreamdisplays.util.net.DreamHttpClient
import org.slf4j.LoggerFactory
import java.io.BufferedInputStream
import java.io.IOException
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import java.util.HexFormat

/**
 * Loads live HLS streams ahead of the picture.
 *
 * A live stream comes in segments of a few seconds, and some hosts need about a second before each one starts to
 * arrive. The decoder only asks for a segment when it needs it and has 0.4 s of picture in reserve, so the picture
 * froze at every segment. Here each segment is downloaded as soon as the stream lists it, and the decoder gets it
 * from a loopback address without waiting.
 *
 * The video and audio of a session share one [LiveHlsSession] when they use the same playlist. A session ends by
 * itself once nothing has read from it for [LiveHlsSession.IDLE_NANOS].
 */
internal object LiveReadAhead {
    private const val LOOPBACK_HOST = "127.0.0.1"
    private const val BACKLOG = 64
    private const val TOKEN_BYTES = 16
    private const val CLIENT_READ_TIMEOUT_MS = 30_000

    private val logger = LoggerFactory.getLogger(javaClass)
    private val random = SecureRandom()

    private class Entry(val upstreamUrl: String, val token: String, val session: LiveHlsSession)

    private val entries = HashMap<String, Entry>()
    private var server: ServerSocket? = null

    /** One live stream as its readers see it. */
    class Stream internal constructor(val url: String, private val session: LiveHlsSession) {
        /** The current playlist; its addresses are relative to [url]. */
        @Throws(IOException::class)
        fun playlist(): String = session.playlist()

        /** The bytes behind [resolvedUrl], an address from [playlist] resolved against [url]. */
        @Throws(IOException::class)
        fun read(resolvedUrl: String): ByteArray = session.read(resolvedUrl.substringAfterLast('/'))
    }

    /**
     * Starts loading the live playlist at [url] ahead, or joins the session that already does.
     *
     * Blocks for one playlist request.
     *
     * @return `null` when the stream has to be read directly: not a plain live HLS media playlist, or unreachable.
     */
    fun open(url: String): Stream? = open(url, ::fetch)

    internal fun open(url: String, fetcher: LiveHlsSession.Fetcher): Stream? {
        if (!HlsAudioFeeder.supports(url)) return null
        joined(url)?.let { return it }
        val port = ensureStarted() ?: return null
        val session = LiveHlsSession(url, fetcher, ::forget)
        val started = runCatching { session.start() }.getOrElse { e ->
            if (e !is IOException) throw e
            logger.debug("Live stream can't be loaded ahead: ${e.message}.")
            false
        }
        if (!started) return null
        // Another reader may have opened the same stream while this one waited for the playlist.
        synchronized(entries) {
            val entry = entries.values.firstOrNull { it.upstreamUrl == url && it.session.usable }?.also { session.close() }
                ?: Entry(url, HexFormat.of().formatHex(ByteArray(TOKEN_BYTES).also(random::nextBytes)), session)
                    .also { entries[it.token] = it }
            return stream(port, entry)
        }
    }

    private fun joined(url: String): Stream? = synchronized(entries) {
        val port = server?.takeIf { !it.isClosed }?.localPort ?: return null
        entries.values.firstOrNull { it.upstreamUrl == url && it.session.usable }?.let { stream(port, it) }
    }

    private fun stream(port: Int, entry: Entry): Stream {
        entry.session.touch()
        return Stream("http://$LOOPBACK_HOST:$port/${entry.token}/live.m3u8", entry.session)
    }

    private fun forget(session: LiveHlsSession) {
        synchronized(entries) { entries.values.removeIf { it.session === session } }
    }

    private fun fetch(url: String): LiveHlsSession.Fetched {
        MediaHostGuard.requireAllowed(url)
        val headers = buildMap {
            put("User-Agent", [MediaProcess.userAgentFor(url)])
            MediaHosts.refererFor(url)?.let { put("Referer", [it]) }
        }
        val response = DreamHttpClient.execute(
            url,
            DreamHttpClient.RequestOptions(
                headers = headers, connectTimeoutMs = 5_000L, readTimeoutMs = 10_000L, callTimeoutMs = 15_000L,
            ),
        )
        if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
        return LiveHlsSession.Fetched(response.finalUrl, response.body)
    }

    private fun ensureStarted(): Int? = synchronized(entries) {
        server?.takeIf { !it.isClosed }?.let { return it.localPort }
        try {
            val socket = ServerSocket(0, BACKLOG, InetAddress.getByName(LOOPBACK_HOST))
            server = socket
            daemon({ acceptLoop(socket) }, "MediaPlayer-live-ahead").start()
            socket.localPort
        } catch (e: IOException) {
            logger.warn("Live streams can't be loaded ahead, they will be read directly: ${e.message}.")
            null
        }
    }

    private fun acceptLoop(socket: ServerSocket) {
        while (!socket.isClosed) {
            val client = try {
                socket.accept()
            } catch (_: IOException) {
                break
            }
            daemon({ serve(client) }, "MediaPlayer-live-ahead-conn").start()
        }
    }

    private fun serve(client: Socket) {
        try {
            client.use { s ->
                s.soTimeout = CLIENT_READ_TIMEOUT_MS
                s.tcpNoDelay = true
                val input = BufferedInputStream(s.getInputStream())
                val out = s.getOutputStream()
                val request = (RangeProxyServer.readLine(input) ?: return).split(' ')
                var range: String? = null
                while (true) {
                    val line = RangeProxyServer.readLine(input) ?: return
                    if (line.isEmpty()) break
                    if (line.startsWith("Range:", ignoreCase = true)) range = line.substringAfter(':').trim()
                }
                if (request.firstOrNull() != "GET") return respond(out, "405 Method Not Allowed")
                val path = request.getOrNull(1)?.removePrefix("/")?.split('/') ?: return
                val session = synchronized(entries) { entries[path.first()]?.session }
                val name = path.getOrNull(1)
                if (session == null || name == null) return respond(out, "404 Not Found")
                val body = try {
                    if (name == "live.m3u8") session.playlist().toByteArray() else session.read(name)
                } catch (e: IOException) {
                    logger.debug("Live stream part $name is not available: ${e.message}.")
                    return respond(out, "404 Not Found")
                }
                val from = RangeProxyServer.parseRange(range)?.first ?: 0L
                respond(out, body, from, contentType(name))
            }
        } catch (e: IOException) {
            logger.debug("Live read-ahead connection ended: ${e.message}.")
        }
    }

    private fun contentType(name: String): String = when (name.substringAfterLast('.')) {
        "m3u8" -> "application/vnd.apple.mpegurl"
        "ts" -> "video/mp2t"
        "aac" -> "audio/aac"
        else -> "video/mp4"
    }

    private fun respond(out: OutputStream, body: ByteArray, from: Long, type: String) {
        if (from > 0 && from >= body.size) return respond(out, "416 Range Not Satisfiable", "Content-Range: bytes */${body.size}\r\n")
        val head = if (from == 0L) "HTTP/1.1 200 OK\r\n"
        else "HTTP/1.1 206 Partial Content\r\nContent-Range: bytes $from-${body.size - 1}/${body.size}\r\n"
        val length = body.size - from.toInt()
        out.write("${head}Content-Type: $type\r\nContent-Length: $length\r\nConnection: close\r\n\r\n".toByteArray(Charsets.US_ASCII))
        out.write(body, from.toInt(), length)
        out.flush()
    }

    private fun respond(out: OutputStream, status: String, extraHeaders: String = "") {
        out.write("HTTP/1.1 $status\r\n${extraHeaders}Content-Length: 0\r\nConnection: close\r\n\r\n".toByteArray(Charsets.US_ASCII))
        out.flush()
    }
}
