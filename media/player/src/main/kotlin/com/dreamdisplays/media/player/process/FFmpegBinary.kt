package com.dreamdisplays.media.player.process

import com.dreamdisplays.media.player.util.daemon
import com.dreamdisplays.util.LegacyIdMigration
import com.dreamdisplays.media.runtime.download.SourceLoader
import com.dreamdisplays.media.runtime.download.SupportFiles
import com.dreamdisplays.util.OsInfo
import org.slf4j.LoggerFactory
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.util.concurrent.TimeUnit

/**
 * `FFmpeg` binary downloader. *
 */
object FFmpegBinary {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val CACHE_ROOT: String = LegacyIdMigration.modFolder(File(".")).path + "/ffmpeg"
    private const val BTBN_RELEASES = "https://github.com/BtbN/FFmpeg-Builds/releases/download"

    // A month's last BtbN build, which BtbN keeps for two years (until about December 2028). The `latest` release
    // is replaced every day and is missing while that happens, so it is only the second choice. To move to a newer
    // build, change both values and every checksum (from that release's checksums.sha256), and BTBN_FFMPEG_TAG in
    // .github/workflows/_build.yml.
    private const val BTBN_PINNED_TAG = "autobuild-2026-12-31-12-43"
    internal const val BTBN_PINNED_BUILD = "n9.1-70-g8012bd6348"

    internal const val FFMPEG_VERSION = "9.1"

    @Volatile
    private var cachedPath: String? = null

    /** `true` when an older build is in use, because the current one couldn't be downloaded. */
    @Volatile
    var usesOlderBuild: Boolean = false
        private set

    /**
     * Returns the path to a usable `FFmpeg` binary, resolving and caching
     * it on the first call.
     */
    fun getPath(): String? {
        cachedPath?.let { return it }
        synchronized(this) {
            cachedPath?.let { return it }
            cachedPath = resolve()
            return cachedPath
        }
    }

    /**
     * Resolves the `FFmpeg` binary in the background.
     */
    fun prewarmAsync() {
        daemon({
            runCatching {
                val path = getPath()
                if (path != null) FFmpegCapabilities.hasFilter(path, "scale_vt")
                HwAccelBackend.detectDefault()
            }.onFailure { e -> logger.warn("Prewarm failed", e) }
        }, "FFmpeg-prewarm").start()
    }

    private fun resolve(): String? {
        val p = detectPlatform() ?: run {
            logger.warn("No bundled binary URL for this OS / arch; trying system FFmpeg.")
            return findSystemFfmpeg()
        }
        val cacheDir = File(CACHE_ROOT, "${p.key}-${p.build}")
        val binary = File(cacheDir, p.binaryName)
        if (binary.isFile && binary.length() > 0 && binary.canExecute()) {
            logger.info("Using binary: ${binary.absolutePath}.")
            return binary.absolutePath
        }
        for ((url, sha256) in p.downloads) {
            val downloaded = runCatching {
                SourceLoader.downloadAndExtract(url, cacheDir.toPath(), "FFmpeg", sha256) { name ->
                    p.binaryName.takeIf { name.endsWith(p.entrySuffix) && "__MACOSX" !in name }
                }
                if (!binary.isFile || binary.length() == 0L) throw IOException("Extracted binary is missing or empty.")
                SourceLoader.makeExecutable(binary.toPath())
                deleteStaleBuilds(p.key, cacheDir.name)
                binary.absolutePath
            }.onFailure { e ->
                logger.warn("Download from $url failed.", e)
                SupportFiles.reportFailed("FFmpeg")
            }.onSuccess { SupportFiles.reportCurrent("FFmpeg") }.getOrNull()
            if (downloaded != null) return downloaded
        }
        olderBuild(File(CACHE_ROOT), p.key, p.binaryName)?.let { older ->
            usesOlderBuild = true
            logger.warn("All FFmpeg downloads failed, so the older build stays in use: ${older.absolutePath}.")
            return older.absolutePath
        }
        logger.error("All FFmpeg downloads failed, falling back to system ffmpeg.")
        return findSystemFfmpeg()
    }

    /** The newest usable binary of an earlier build in [root], for when the current one can't be downloaded. */
    internal fun olderBuild(root: File, platformKey: String, binaryName: String): File? = root.listFiles().orEmpty()
        .filter { it.isDirectory && it.name.startsWith("$platformKey-") }
        .map { File(it, binaryName) }
        .filter { it.isFile && it.length() > 0 && it.canExecute() }
        .maxByOrNull { it.lastModified() }

    private fun deleteStaleBuilds(platformKey: String, current: String) {
        File(CACHE_ROOT).listFiles()
            ?.filter { it.isDirectory && it.name != current && (it.name == platformKey || it.name.startsWith("$platformKey-")) }
            ?.forEach { stale ->
                if (stale.deleteRecursively()) logger.info("Removed stale FFmpeg build: ${stale.name}.")
            }
    }

    private fun findSystemFfmpeg(): String? {
        val candidates = ["ffmpeg", "/opt/homebrew/bin/ffmpeg", "/usr/local/bin/ffmpeg", "/usr/bin/ffmpeg"]
        for (candidate in candidates) {
            runCatching {
                val p = ProcessBuilder(candidate, "-version").redirectErrorStream(true).start()
                daemon({ runCatching { p.inputStream.transferTo(OutputStream.nullOutputStream()) } }, "FFmpeg-version-drain")
                    .start()
                if (p.waitFor(3, TimeUnit.SECONDS) && p.exitValue() == 0) {
                    logger.info("Using system ffmpeg: $candidate...")
                    return candidate
                }
                p.destroyForcibly()
            }
        }
        logger.error("FFmpeg not found (no download succeeded, no system binary).")
        return null
    }

    /**
     * Where to get BtbN's [variant] build (such as `win64-gpl`), best first: the pinned build, checked against
     * [pinnedSha256], then the newest build of the same `FFmpeg` version, which has no fixed checksum.
     */
    internal fun btbnDownloads(variant: String, ext: String, pinnedSha256: String): List<Pair<String, String?>> = [
        "$BTBN_RELEASES/$BTBN_PINNED_TAG/ffmpeg-$BTBN_PINNED_BUILD-$variant-$FFMPEG_VERSION.$ext" to pinnedSha256,
        "$BTBN_RELEASES/latest/ffmpeg-n$FFMPEG_VERSION-latest-$variant-$FFMPEG_VERSION.$ext" to null,
    ]

    private fun detectPlatform(): Platform? {
        val btbn = { arch: String, ext: String, pinnedSha256: String ->
            btbnDownloads("$arch-gpl", ext, pinnedSha256) +
                    ("$BTBN_RELEASES/latest/ffmpeg-master-latest-$arch-gpl.$ext" to null)
        }
        return when {
            OsInfo.isWindows -> if (OsInfo.isArm) null else Platform(
                "windows-x64",
                btbn("win64", "zip", "ba936c68e91db64e31774f1f01d91d205dbeb9f9832efd32d587ff6d71af009c"),
                "ffmpeg.exe",
                "/bin/ffmpeg.exe",
                BTBN_PINNED_BUILD,
            )
            OsInfo.isMac -> if (OsInfo.isArm) {
                Platform(
                    "macos-aarch64",
                    [
                        "https://ffmpeg.martin-riedl.de/download/macos/arm64/1795207104_9.1/ffmpeg.zip" to
                                "1f66e9a690a7f1c9e60b012379f8869c11818d1797f45b21dbb2f2564ba61ae1",
                        "https://ffmpeg.martin-riedl.de/redirect/latest/macos/arm64/release/ffmpeg.zip" to null,
                    ],
                    "ffmpeg",
                    "ffmpeg",
                )
            } else {
                Platform(
                    "macos-x64",
                    [
                        "https://evermeet.cx/ffmpeg/ffmpeg-9.0.2.zip" to
                                "4acc0be580f9b2788029eb7bd4d645ff87968911b0a62aeeb3940d42d54558d5",
                    ],
                    "ffmpeg",
                    "ffmpeg",
                )
            }
            OsInfo.isArm -> Platform(
                "linux-aarch64",
                btbn("linuxarm64", "tar.xz", "90db90eeb38bb8b73bf41649ad4fa115882515e9ae2a7901d6bb6c32da9fdf27"),
                "ffmpeg",
                "/bin/ffmpeg",
                BTBN_PINNED_BUILD,
            )
            else -> Platform(
                "linux-x64",
                btbn("linux64", "tar.xz", "ccf33a202987e869a76ae369baf12e5d98d4f585086f460f8980ce51e51e9943"),
                "ffmpeg",
                "/bin/ffmpeg",
                BTBN_PINNED_BUILD,
            )
        }
    }

    private class Platform(
        val key: String,
        val downloads: List<Pair<String, String?>>,
        val binaryName: String,
        val entrySuffix: String,
        val build: String = FFMPEG_VERSION,
    )
}
