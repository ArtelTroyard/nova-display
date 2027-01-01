// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.media.player.process

import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FFmpegBinaryTest {
    private val root = createTempDirectory("ffmpeg-binary").toFile()

    @AfterTest
    fun cleanUp() {
        root.deleteRecursively()
    }

    private fun putBuild(folder: String, modified: Long, content: String = "binary"): File =
        File(root, "$folder/ffmpeg").apply {
            parentFile.mkdirs()
            writeText(content)
            setExecutable(true)
            setLastModified(modified)
        }

    @Test
    fun `the newest earlier build of the same platform is found`() {
        putBuild("linux-x64-9.0", 1_000_000)
        val newest = putBuild("linux-x64-9.1", 2_000_000)
        putBuild("linux-aarch64-9.1", 3_000_000)
        putBuild("linux-x64-broken", 4_000_000, content = "")
        assertEquals(newest, FFmpegBinary.olderBuild(root, "linux-x64", "ffmpeg"))
    }

    @Test
    fun `no earlier build gives nothing`() {
        assertNull(FFmpegBinary.olderBuild(root, "linux-x64", "ffmpeg"))
        assertNull(FFmpegBinary.olderBuild(File(root, "missing"), "linux-x64", "ffmpeg"))
    }
}
