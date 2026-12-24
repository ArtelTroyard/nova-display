// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.core.server.playlist

import com.dreamdisplays.api.media.search.YouTubeVideoId
import com.dreamdisplays.util.array
import com.dreamdisplays.util.asJsonObjectOrNull
import com.dreamdisplays.util.json.DreamJson
import com.dreamdisplays.util.net.DreamHttpClient
import com.dreamdisplays.util.obj
import com.dreamdisplays.util.optBoolean
import com.dreamdisplays.util.optString
import kotlinx.io.IOException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import java.nio.charset.StandardCharsets

/**
 * Reads which videos a public YouTube playlist holds, from the same public endpoint YouTube's own
 * playlist page uses. No account, cookie or token is involved, so private playlists can't be read.
 */
object YouTubePlaylist {
    private const val BROWSE_URL = "https://www.youtube.com/youtubei/v1/browse?prettyPrint=false"
    private const val CLIENT_VERSION = "2.20250501.00.00"
    private const val MAX_RESPONSE_BYTES = 8 * 1024 * 1024

    /**
     * The video ids on the first page of playlist [id], in playlist order. YouTube puts up to 100
     * videos on a page, more than [PlaylistQueue.MAX_VIDEOS]. Empty when the playlist is private,
     * empty, or doesn't exist. Blocks, so never call it on the server thread.
     *
     * @throws IOException when YouTube can't be reached or its answer can't be read.
     */
    @Throws(IOException::class)
    fun fetchVideoIds(id: String, url: String = BROWSE_URL): List<String> {
        val response = DreamHttpClient.executeLimited(
            url,
            MAX_RESPONSE_BYTES,
            DreamHttpClient.RequestOptions(
                method = "POST",
                body = requestBody(id).toByteArray(StandardCharsets.UTF_8),
                contentType = "application/json",
                connectTimeoutMs = 8_000,
                readTimeoutMs = 15_000,
                callTimeoutMs = 20_000,
            ),
        )
        // YouTube's answer to an id that can't exist.
        if (response.code == 400 || response.code == 404) return []
        if (!response.isSuccessful) throw IOException("The playlist request returned HTTP ${response.code}.")
        return parseVideoIds(response.bodyString(), id)
    }

    private fun requestBody(id: String): String = buildJsonObject {
        putJsonObject("context") {
            putJsonObject("client") {
                put("clientName", "WEB")
                put("clientVersion", CLIENT_VERSION)
                put("hl", "en")
            }
        }
        put("browseId", "VL$id")
    }.toString()

    /**
     * The playable videos of playlist [id] in a browse response. Live streams are left out: they
     * don't end, so the queue would never get past one.
     */
    internal fun parseVideoIds(body: String, id: String): List<String> {
        val root = runCatching { DreamJson.compact.parseToJsonElement(body) }
            .getOrElse { throw IOException("The playlist answer isn't valid JSON.", it) }
            .asJsonObjectOrNull() ?: throw IOException("The playlist answer isn't a JSON object.")
        val out = LinkedHashSet<String>()
        root.obj("contents")?.obj("twoColumnBrowseResultsRenderer")?.array("tabs")?.let { collect(it, id, out) }
        return out.toList()
    }

    private fun collect(element: JsonElement, id: String, out: MutableSet<String>) {
        when (element) {
            is JsonArray -> element.forEach { collect(it, id, out) }
            is JsonObject -> {
                val videoId = element.obj("lockupViewModel")?.let { currentLayout(it, id) }
                    ?: element.obj("playlistVideoRenderer")?.let(::olderLayout)
                if (videoId != null) out.add(videoId) else element.values.forEach { collect(it, id, out) }
            }

            else -> {}
        }
    }

    private fun currentLayout(video: JsonObject, id: String): String? {
        if (video.optString("contentType") != "LOCKUP_CONTENT_TYPE_VIDEO") return null
        // Suggested videos use the same block, but don't open inside this playlist.
        val target = video.obj("rendererContext")?.obj("commandContext")?.obj("onTap")
            ?.obj("innertubeCommand")?.obj("watchEndpoint")
        if (target?.optString("playlistId") != id) return null
        val badges = video.obj("contentImage")?.obj("thumbnailViewModel")?.array("overlays").orEmpty()
            .mapNotNull { it.asJsonObjectOrNull()?.obj("thumbnailBottomOverlayViewModel")?.array("badges") }
            .flatten()
            .mapNotNull { it.asJsonObjectOrNull()?.obj("thumbnailBadgeViewModel")?.optString("text") }
        if (badges.any { it.equals("LIVE", ignoreCase = true) || it.equals("UPCOMING", ignoreCase = true) }) return null
        return video.optString("contentId")?.takeIf(YouTubeVideoId::isValid)
    }

    /** The layout YouTube used before `lockupViewModel`, still sent to some visitors. */
    private fun olderLayout(video: JsonObject): String? {
        if (!video.optBoolean("isPlayable", default = true)) return null
        if (video.obj("lengthText") == null) return null // Live or upcoming
        return video.optString("videoId")?.takeIf(YouTubeVideoId::isValid)
    }
}
