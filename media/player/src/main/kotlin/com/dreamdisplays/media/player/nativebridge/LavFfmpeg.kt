package com.dreamdisplays.media.player.nativebridge

import com.dreamdisplays.media.player.process.FFmpegBinary
import com.dreamdisplays.media.runtime.download.SourceLoader
import com.dreamdisplays.util.OsInfo
import org.slf4j.LoggerFactory
import java.io.File

/**
 * Downloads and unpacks `FFmpeg` shared libraries from BtbN for the
 * in-process libav backend.
 */
object LavFfmpeg {
    private val logger = LoggerFactory.getLogger(javaClass)

    private class Source(val arch: String, val extension: String, val libDir: String, val pinnedSha256: String)

    /**
     * Ensures [dir] contains `FFmpeg` libraries, downloading
     * and unpacking them on first run.
     */
    fun ensure(dir: File): Boolean {
        if (hasFfmpeg(dir)) return true
        val source = when {
            OsInfo.isMac -> return false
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
        logger.info("FFmpeg libraries not found — downloading from BtbN builds...")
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
            if (ok) return true
        }
        return false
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
