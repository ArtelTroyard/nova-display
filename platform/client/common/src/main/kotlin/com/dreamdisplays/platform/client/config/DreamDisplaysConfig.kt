@file:OptIn(Experimental::class)

package com.dreamdisplays.platform.client.config

import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.media.audio.AcousticQuality
import com.dreamdisplays.api.media.model.VideoQuality
import com.dreamdisplays.media.source.youtube.cookie.CookieSource
import org.slf4j.LoggerFactory
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt

/**
 * Which speakers in the world 3D audio plays on, besides the display itself.
 */
enum class SpeakerLevel {
    /** None: all sound comes from the display. */
    STANDARD,

    /** The front left and front right speaker. */
    ENHANCED,

    /** The rear speakers too. */
    ADVANCED,
}

/**
 * Client configuration.
 */
class DreamDisplaysConfig(private val baseDir: File) {
    private val file = File(baseDir, "config.yml")

    var muteOnAltTab: Boolean = false
    var defaultDistance: Int = 96
    var defaultDisplayVolume: Double = 0.5
    var displaysEnabled: Boolean = true
    var ytdlpCookieSource: CookieSource = CookieSource.NONE
    var ytdlpProxy: String = ""
    var ytdlpJsRuntime: String = "auto"
    var useHwAccel: Boolean = true
    var unshadedDisplays: Boolean = true
    var audioAcoustics: AcousticQuality = AcousticQuality.ADVANCED

    /**
     * Which speakers in the world 3D audio plays on. Has no effect without an add-on that has them. Saved as
     * `audio-level`. The `audio-enhanced` key of 1.0.2-beta.2 is ignored: that version wrote `true` into every
     * file, so it can't tell who chose it.
     */
    var audioLevel: SpeakerLevel = SpeakerLevel.STANDARD
    var audioBinauralOutput: Boolean = true
    var audioNormalization: Boolean = true
    var newDisplayVolume: Double = DEFAULT_NEW_DISPLAY_VOLUME
    var newDisplayQuality: String = DEFAULT_NEW_DISPLAY_QUALITY
    var displayDistanceChunks: Int = 0
    var maxActiveDisplays: Int = 0

    init {
        load()
    }

    /**
     * Re-reads values from disk, replacing any in-memory state.
     */
    fun reload() = load()

    /**
     * Persists the current configuration values to disk.
     */
    fun save() {
        baseDir.mkdirs()
        file.writeText(settings().joinToString("") { (key, value) -> "$key: $value\n" })
    }

    /** Every setting with its current value, as written to the file. */
    private fun settings(): List<Pair<String, String>> = [
        "mute-on-alt-tab" to muteOnAltTab.toString(),
        "default-render-distance" to defaultDistance.toString(),
        "default-default-display-volume" to defaultDisplayVolume.toString(),
        "displays-enabled" to displaysEnabled.toString(),
        "ytdlp-cookies-from-browser" to ytdlpCookieSource.configToken.yamlQuoted(),
        "ytdlp-proxy" to ytdlpProxy.yamlQuoted(),
        "ytdlp-js-runtime" to ytdlpJsRuntime.yamlQuoted(),
        "use-hw-accel" to useHwAccel.toString(),
        "unshaded-displays" to unshadedDisplays.toString(),
        "audio-acoustics" to audioAcoustics.name.lowercase(),
        "audio-level" to audioLevel.name.lowercase(),
        "audio-output-profile" to (if (audioBinauralOutput) "headphones" else "speakers"),
        "audio-normalization" to audioNormalization.toString(),
        "new-display-volume" to newDisplayVolume.toString(),
        "new-display-quality" to newDisplayQuality,
        "display-distance-chunks" to displayDistanceChunks.toString(),
        "max-active-displays" to maxActiveDisplays.toString(),
    ]

    /**
     * Adds the settings a newer version brought to the end of the file, so they can be found there. Everything already
     * in it stays. Without them the defaults apply, so a file that can't be written is only worth a line in the log.
     */
    private fun addMissingSettings(text: String, known: Set<String>) {
        val missing = settings().filter { (key, _) -> key !in known }
        if (missing.isEmpty()) return
        val start = if (text.isEmpty() || text.endsWith("\n")) "" else "\n"
        try {
            file.appendText(missing.joinToString("", prefix = start) { (key, value) -> "$key: $value\n" })
        } catch (e: IOException) {
            logger.warn("Could not add the new settings to {}: {}.", file, e.message)
        }
    }

    private fun load() {
        if (!file.exists()) {
            save(); return
        }
        val text = file.readText()
        val data = text.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith('#') }
            .mapNotNull { line ->
                val colon = line.indexOf(':')
                if (colon < 0) null
                else line.substring(0, colon).trim() to
                        line.substring(colon + 1).trim().removeSurrounding("'").removeSurrounding("\"")
            }
            .toMap()

        muteOnAltTab = data["mute-on-alt-tab"]?.toBooleanStrictOrNull() ?: muteOnAltTab
        val rawDistance = data["default-render-distance"]?.toIntOrNull() ?: defaultDistance
        defaultDistance = ((rawDistance / 16.0).roundToInt().coerceIn(2, 12)) * 16
        defaultDisplayVolume = data["default-default-display-volume"]?.toDoubleOrNull() ?: defaultDisplayVolume
        displaysEnabled = data["displays-enabled"]?.toBooleanStrictOrNull() ?: displaysEnabled
        ytdlpCookieSource = data["ytdlp-cookies-from-browser"]
            ?.let { CookieSource.fromConfig(it) }
            ?: ytdlpCookieSource
        ytdlpProxy = data["ytdlp-proxy"] ?: ytdlpProxy
        ytdlpJsRuntime = data["ytdlp-js-runtime"]?.ifBlank { null } ?: ytdlpJsRuntime
        useHwAccel = data["use-hw-accel"]?.toBooleanStrictOrNull() ?: useHwAccel
        unshadedDisplays = data["unshaded-displays"]?.toBooleanStrictOrNull() ?: unshadedDisplays
        audioAcoustics = data["audio-acoustics"]?.let { token ->
            AcousticQuality.entries.firstOrNull { it.name.equals(token, ignoreCase = true) }
        } ?: audioAcoustics
        audioLevel = data["audio-level"]?.let { token ->
            SpeakerLevel.entries.firstOrNull { it.name.equals(token, ignoreCase = true) }
        } ?: audioLevel
        audioNormalization = data["audio-normalization"]?.toBooleanStrictOrNull() ?: audioNormalization
        newDisplayVolume = data["new-display-volume"]?.toDoubleOrNull()?.coerceIn(0.0, 1.0) ?: newDisplayVolume
        newDisplayQuality = data["new-display-quality"]?.let { VideoQuality.parse(it).limited().serialize() } ?: newDisplayQuality
        displayDistanceChunks = data["display-distance-chunks"]?.toIntOrNull()?.coerceIn(0, MAX_DISTANCE_CHUNKS)
            ?: displayDistanceChunks
        maxActiveDisplays = data["max-active-displays"]?.toIntOrNull()?.coerceIn(0, MAX_ACTIVE_DISPLAYS)
            ?: maxActiveDisplays
        audioBinauralOutput = when (data["audio-output-profile"]?.lowercase()) {
            "speakers" -> false
            "headphones", "auto" -> true
            else -> audioBinauralOutput
        }
        addMissingSettings(text, data.keys)
    }

    companion object {
        private val logger = LoggerFactory.getLogger(DreamDisplaysConfig::class.java)
        const val DEFAULT_NEW_DISPLAY_QUALITY = "1080"
        const val DEFAULT_NEW_DISPLAY_VOLUME = 0.25
        const val MAX_DISTANCE_CHUNKS = 32
        const val MAX_ACTIVE_DISPLAYS = 16

        init {
            System.setProperty("file.encoding", "UTF-8")
        }

        private fun String.yamlQuoted(): String =
            if (isEmpty() || any { it in ":#{}[]|>&!*'\",\n\r\t" })
                "'${replace("'", "''")}'"
            else this
    }
}
