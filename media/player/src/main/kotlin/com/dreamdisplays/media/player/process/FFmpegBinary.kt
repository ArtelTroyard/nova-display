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

    // A month's last BtbN build, which BtbN keeps for two years (until about November 2028). The `latest` release
    // is replaced every day and is missing while that happens, so it is only the second choice. To move to a newer
    // build, change both values and every checksum (from that release's checksums.sha256), and BTBN_FFMPEG_TAG in
    // .github/workflows/_build.yml.
    private const val BTBN_PINNED_TAG = "autobuild-2026-11-30-12-45"
    private const val BTBN_PINNED_BUILD = "n9.1-7-gb19b76de55"

    internal const val FFMPEG_VERSION = "9.1"

    @Volatile
    private var cachedPath: String? = null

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
        val cacheDir = File("$CACHE_ROOT/${p.key}-$FFMPEG_VERSION")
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
                deleteStaleBuilds(p.key)
                binary.absolutePath
            }.onFailure { e ->
                logger.warn("Download from $url failed.", e)
                SupportFiles.reportFailed("FFmpeg")
            }.onSuccess { SupportFiles.reportCurrent("FFmpeg") }.getOrNull()
            if (downloaded != null) return downloaded
        }
        logger.error("All FFmpeg downloads failed, falling back to system ffmpeg.")
        return findSystemFfmpeg()
    }

    private fun deleteStaleBuilds(platformKey: String) {
        val current = "$platformKey-$FFMPEG_VERSION"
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
                btbn("win64", "zip", "9eed0a1d7afe36f2ecb44c03104a545c62ef87cc017f7d862ea18bffe0204a14"),
                "ffmpeg.exe",
                "/bin/ffmpeg.exe",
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
                btbn("linuxarm64", "tar.xz", "4d1269102e02fc809d6564c8c914b955e8210c7cda4a0ae6abaa8601a6388c0f"),
                "ffmpeg",
                "/bin/ffmpeg",
            )
            else -> Platform(
                "linux-x64",
                btbn("linux64", "tar.xz", "1baa4ab43583a6c9882e7c7e61ed3bf16f8f09254c9a4265d616c30fe1fdf173"),
                "ffmpeg",
                "/bin/ffmpeg",
            )
        }
    }

    private class Platform(
        val key: String,
        val downloads: List<Pair<String, String?>>,
        val binaryName: String,
        val entrySuffix: String,
    )
}
