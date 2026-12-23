package com.dreamdisplays.media.runtime.download

import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import org.apache.commons.compress.compressors.xz.XZCompressorOutputStream
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.io.path.deleteRecursively
import kotlin.io.path.outputStream
import kotlin.io.path.readBytes
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class SourceLoaderExtractTest {
    private fun archive(dir: Path, name: String, wanted: ByteArray, seed: Int): Path {
        val file = dir.resolve("$name.tar.xz")
        val random = Random(seed)
        TarArchiveOutputStream(XZCompressorOutputStream(file.outputStream().buffered(), 0)).use { tar ->
            fun entry(entryName: String, bytes: ByteArray) {
                tar.putArchiveEntry(TarArchiveEntry(entryName).apply { size = bytes.size.toLong() })
                tar.write(bytes)
                tar.closeArchiveEntry()
            }
            entry("bin/wanted", wanted)
            repeat(4) { entry("doc/skipped$it", random.nextBytes(1_500_000)) }
        }
        return file
    }

    /**
     * Skipping entries shares one buffer across threads in commons-io, which broke the XZ checksum
     * when `FFmpeg` and its libraries were unpacked at the same time.
     */
    @OptIn(kotlin.io.path.ExperimentalPathApi::class)
    @Test
    fun `two archives unpack at the same time`() {
        val dir = Files.createTempDirectory("source-loader-test")
        val pool = Executors.newFixedThreadPool(2)
        try {
            val wanted = List(2) { Random(100 + it).nextBytes(200_000) }
            val archives = List(2) { archive(dir, "archive$it", wanted[it], seed = it) }
            repeat(5) { round ->
                val results = List(2) { i ->
                    pool.submit(Callable {
                        val out = dir.resolve("out$round-$i")
                        val count = SourceLoader.extract(archives[i], out) { name -> "wanted".takeIf { name == "bin/wanted" } }
                        count to out.resolve("wanted").readBytes()
                    })
                }.map { it.get() }
                results.forEachIndexed { i, (count, bytes) ->
                    assertEquals(1, count)
                    assertContentEquals(wanted[i], bytes)
                }
            }
        } finally {
            pool.shutdownNow()
            dir.deleteRecursively()
        }
    }
}
