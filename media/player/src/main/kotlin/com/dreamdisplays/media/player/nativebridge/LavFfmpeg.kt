package com.dreamdisplays.media.player.nativebridge

import com.dreamdisplays.media.player.process.FFmpegBinary
import com.dreamdisplays.media.runtime.download.SourceLoader
import com.dreamdisplays.util.OsInfo
import org.slf4j.LoggerFactory
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/**
 * Downloads and unpacks `FFmpeg` shared libraries from BtbN for the
 * in-process libav backend.
 */
object LavFfmpeg {
    private val logger = LoggerFactory.getLogger(javaClass)

    private class Source(val arch: String, val extension: String, val libDir: String, val pinnedSha256: String)

    private const val STAGING_DIR = "ffmpeg-new"
    private const val BACKUP_DIR = "ffmpeg-old"
    private val LIBRARY_KINDS = ["avutil", "swresample", "swscale", "avcodec", "avformat", "avfilter", "avdevice"]

    // The closing zero byte matters: avutil also holds the sentence "Update your FFmpeg version to the newest one".
    private val VERSION_MARK = Regex("FFmpeg version ([!-~]+)\\x00")

    /** `true` when the last [ensure] had to keep libraries of another version, because replacing them failed. */
    @Volatile
    var keptOldLibraries: Boolean = false
        private set

    /**
     * Ensures [dir] contains `FFmpeg` libraries of the version the mod is built for, downloading and unpacking them on
     * the first run. Libraries of another version, such as those an older Dream Displays left in the folder, are
     * replaced; if that fails, they stay in use.
     */
    fun ensure(dir: File): Boolean = if (OsInfo.isMac) hasFfmpeg(dir) else ensure(dir, ::download)

    /** [fetch] puts the libraries into the folder it is given, or throws. */
    internal fun ensure(dir: File, fetch: (File) -> Unit): Boolean {
        keptOldLibraries = false
        val found = versionsIn(dir)
        if (hasFfmpeg(dir) && found.isNotEmpty() && found.all(::isCurrentVersion)) return true
        val hadLibraries = hasFfmpeg(dir)
        if (hadLibraries) {
            logger.info("Replacing FFmpeg libraries of another version (${found.joinToString().ifEmpty { "unknown" }}).")
        }
        val staging = File(dir, STAGING_DIR)
        try {
            staging.deleteRecursively()
            fetch(staging)
            val fetched = versionsIn(staging)
            if (!hasFfmpeg(staging) || fetched.isEmpty() || !fetched.all(::isCurrentVersion)) {
                throw IOException("The download holds no FFmpeg ${FFmpegBinary.FFMPEG_VERSION} libraries (found $fetched).")
            }
            swapIn(dir, staging)
            return true
        } catch (e: IOException) {
            if (hadLibraries) {
                keptOldLibraries = true
                logger.warn("Could not replace the old FFmpeg libraries, so they stay in use; the next start tries again.", e)
            } else {
                logger.warn("Could not install the FFmpeg libraries.", e)
            }
            return hasFfmpeg(dir)
        } finally {
            staging.deleteRecursively()
        }
    }

    /**
     * Moves the files in [staging] into [dir] in place of the `FFmpeg` libraries there, or puts the old ones back and
     * throws. `avutil` carries the version [ensure] reads, so it leaves first and arrives last: a swap cut off by a
     * crash never looks finished.
     */
    private fun swapIn(dir: File, staging: File) {
        val backup = File(dir, BACKUP_DIR)
        backup.deleteRecursively()
        Files.createDirectories(backup.toPath())
        val moves = mutableListOf<Pair<Path, Path>>()
        fun move(from: File, toDir: File) {
            val target = toDir.toPath().resolve(from.name)
            Files.move(from.toPath(), target, StandardCopyOption.REPLACE_EXISTING)
            moves += from.toPath() to target
        }
        try {
            ffmpegLibraries(dir).sortedByDescending { "avutil" in it.name.lowercase() }.forEach { move(it, backup) }
            staging.listFiles().orEmpty().sortedBy { "avutil" in it.name.lowercase() }.forEach { move(it, dir) }
        } catch (e: IOException) {
            for ((from, to) in moves.asReversed()) {
                runCatching { Files.move(to, from, StandardCopyOption.REPLACE_EXISTING) }.onFailure(e::addSuppressed)
            }
            throw e
        } finally {
            // Another running game can hold the old files open; the next swap clears them.
            backup.deleteRecursively()
        }
    }

    /** The `FFmpeg` versions of the `avutil` libraries in [dir]: one, unless files of several builds are mixed. */
    private fun versionsIn(dir: File): Set<String> = ffmpegLibraries(dir)
        .filter { "avutil" in it.name.lowercase() }
        .mapNotNull { VERSION_MARK.find(it.readText(Charsets.ISO_8859_1))?.groupValues?.get(1) }
        .toSet()

    /** `true` for any build of the release the mod uses, such as `n9.1-7-gb19b76de55` or `n9.1.1` for 9.1. */
    internal fun isCurrentVersion(version: String): Boolean {
        val release = "n${FFmpegBinary.FFMPEG_VERSION}"
        return version.startsWith(release) && version.getOrNull(release.length)?.isDigit() != true
    }

    private fun ffmpegLibraries(dir: File): List<File> = dir.listFiles().orEmpty().filter { file ->
        val name = file.name.lowercase()
        file.isFile && isSharedLibrary(name) && LIBRARY_KINDS.any { it in name }
    }

    private fun download(dir: File) {
        val source = when {
            OsInfo.isWindows -> if (OsInfo.isArm64) {
                Source("winarm64", "zip", "bin", "91171f33f07b04caa67289f8b84f95f67f33ced6a508def30188d635eb081a8e")
            } else {
                Source("win64", "zip", "bin", "6a8af335105d39a89a4314b03d913e5e2d37a54301ba3c88e9d4a02b04fdced7")
            }
            else -> if (OsInfo.isArm64) {
                Source("linuxarm64", "tar.xz", "lib", "db3966c106193787308e1fcbdd3d5357f837c1fc51c3d48c2275fcc912ea9f59")
            } else {
                Source("linux64", "tar.xz", "lib", "aa4a7da5ba80ffa819dd4eed785a40a5b3e28b513d72e48670208ec8f2afbbfc")
            }
        }
        logger.info("Downloading the FFmpeg ${FFmpegBinary.FFMPEG_VERSION} libraries from BtbN builds...")
        val downloads = FFmpegBinary.btbnDownloads("${source.arch}-lgpl-shared", source.extension, source.pinnedSha256)
        for ((url, sha256) in downloads) {
            val ok = runCatching {
                SourceLoader.downloadAndExtract(url, dir.toPath(), "FFmpeg libraries", sha256) { name ->
                    File(name).name.takeIf { wantedEntry(name, source.libDir) }
                }
                hasFfmpeg(dir)
            }.getOrElse { e ->
                logger.warn("Could not provision FFmpeg libraries from $url (${e.javaClass.simpleName}: ${e.message}).")
                false
            }
            if (ok) return
        }
        throw IOException("No download source for the FFmpeg libraries worked.")
    }

    private fun hasFfmpeg(dir: File): Boolean =
        dir.listFiles()?.any { it.isFile && it.name.lowercase().let { n -> "avcodec" in n && isSharedLibrary(n) } } == true

    private fun isSharedLibrary(name: String): Boolean = name.endsWith(".dll") || name.endsWith(".dylib") || ".so" in name

    private fun wantedEntry(entryName: String, libDir: String): Boolean {
        val parts = entryName.split('/')
        val leaf = parts.last()
        return parts.size >= 2 && parts[parts.size - 2] == libDir && isSharedLibrary(leaf.lowercase()) ||
                leaf.equals("LICENSE.txt", ignoreCase = true) && parts.size <= 2
    }
}
