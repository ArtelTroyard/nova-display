package com.dreamdisplays.media.source.youtube.binary

import com.dreamdisplays.media.runtime.download.SourceLoader
import com.dreamdisplays.media.runtime.download.SupportFiles
import com.dreamdisplays.util.LegacyIdMigration
import com.dreamdisplays.util.DreamCoroutines
import com.dreamdisplays.util.OsInfo
import kotlinx.atomicfu.atomic
import kotlinx.coroutines.launch
import org.slf4j.LoggerFactory
import java.io.File
import java.io.IOException

object DenoBinary {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val CACHE_ROOT: String = LegacyIdMigration.modFolder(File(".")).path + "/deno"
    private const val DENO_VERSION = "2.9.8"
    private const val RELEASE_BASE = "https://github.com/denoland/deno/releases/download/v$DENO_VERSION"

    private val downloading = atomic(false)

    @Volatile
    private var failed = false

    /**
     * The path of the current build. While that is missing, starts its download and returns an earlier build, if there
     * is one.
     */
    fun pathOrStartDownload(): String? {
        val p = platform() ?: return null
        val binary = binaryFile(p)
        if (isUsable(binary)) return binary.absolutePath
        if (!failed && downloading.compareAndSet(expect = false, update = true)) {
            DreamCoroutines.clientIo.launch {
                try {
                    download(p, binary)
                } catch (e: Exception) {
                    failed = true
                    SupportFiles.reportFailed("Deno")
                    val older = olderBuild(File(CACHE_ROOT), p.target, binary.name)
                    if (older != null) {
                        logger.warn("Deno download failed; the older ${older.parentFile.name} stays in use: ${e.message}.")
                    } else {
                        logger.warn("Deno download failed; restricted YouTube videos will not play: ${e.message}.")
                    }
                } finally {
                    downloading.value = false
                }
            }
        }
        return olderBuild(File(CACHE_ROOT), p.target, binary.name)?.absolutePath
    }

    /** The newest usable build for [target] in [root], whatever its version. */
    internal fun olderBuild(root: File, target: String, binaryName: String): File? = root.listFiles().orEmpty()
        .filter { it.isDirectory && it.name.startsWith("$target-") }
        .map { File(it, binaryName) }
        .filter(::isUsable)
        .maxByOrNull { it.lastModified() }

    private fun download(p: Platform, binary: File) {
        val dir = binary.parentFile
        SourceLoader.downloadAndExtract("$RELEASE_BASE/deno-${p.target}.zip", dir.toPath(), "Deno", p.sha256) { name ->
            binary.name.takeIf { File(name).name == binary.name }
        }
        if (!binary.isFile || binary.length() == 0L) throw IOException("Extracted binary is missing or empty.")
        SourceLoader.makeExecutable(binary.toPath())
        deleteStaleBuilds(dir.name)
        logger.info("Deno ready for yt-dlp: {}.", binary.absolutePath)
    }

    private fun deleteStaleBuilds(current: String) {
        File(CACHE_ROOT).listFiles()
            ?.filter { it.isDirectory && it.name != current }
            ?.forEach { if (it.deleteRecursively()) logger.info("Removed stale Deno build: ${it.name}.") }
    }

    private fun binaryFile(p: Platform): File =
        File("$CACHE_ROOT/${p.target}-$DENO_VERSION", if (OsInfo.isWindows) "deno.exe" else "deno")

    private fun isUsable(f: File): Boolean = f.isFile && f.length() > 0 && f.canExecute()

    private fun platform(): Platform? {
        if (File("/system/build.prop").exists()) return null
        val arch = when {
            OsInfo.isArm64 -> "aarch64"
            OsInfo.isArm -> return null
            else -> "x86_64"
        }
        return when {
            OsInfo.isWindows -> Platform("$arch-pc-windows-msvc")
            OsInfo.isMac -> Platform("$arch-apple-darwin")
            OsInfo.isLinux -> Platform("$arch-unknown-linux-gnu")
            else -> null
        }
    }

    private class Platform(val target: String) {
        val sha256: String? get() = SHA256[target]
    }

    private val SHA256 = mapOf(
        "aarch64-apple-darwin" to "9f0bf660393da2eaff044cdc7444cb08c73f235849b61d224d825a194ce7c98e",
        "aarch64-pc-windows-msvc" to "b413b92b735b50c198e8fe3b85af1aa50e29d5f72e229aab701d132286e14cef",
        "aarch64-unknown-linux-gnu" to "d49596c20b9788cf8f5d8ddf644103d4bde56ed239753f0bdb92ba9361d51905",
        "x86_64-apple-darwin" to "4b2f5edd2639b7470f034238b321d7002d8dfb4726d8558f52c17afac370eb2c",
        "x86_64-pc-windows-msvc" to "cba84b26e0df5ae7f74fc66b86a95b866872a86292ebd84fa1e959927edd93bf",
        "x86_64-unknown-linux-gnu" to "e890975bc2549807bbcc0b584ffafda72cc7c93349dd99c80483dd784f6c4609",
    )
}
