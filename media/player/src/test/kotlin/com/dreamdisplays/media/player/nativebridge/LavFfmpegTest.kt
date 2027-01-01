// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.media.player.nativebridge

import java.io.File
import java.io.IOException
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.fail

class LavFfmpegTest {
    private val dir = createTempDirectory("lav-ffmpeg").toFile()

    @AfterTest
    fun cleanUp() {
        dir.deleteRecursively()
    }

    private fun File.putLibraries(version: String, major: Int = 63) {
        mkdirs()
        for (name in ["avcodec-$major.dll", "avformat-$major.dll", "avutil-${major - 2}.dll"]) {
            // Real libraries hold this sentence before their version.
            val sentence = "Update your FFmpeg version to the newest one from Git."
            File(this, name).writeBytes("MZ\u0000$sentence\u0000FFmpeg version $version\u0000$name".toByteArray())
        }
    }

    private fun versionOf(name: String): String =
        File(dir, name).readText().substringAfterLast("FFmpeg version ").substringBefore('\u0000')

    private fun names(): Set<String> = dir.list().orEmpty().toSet()

    private val current = "n9.1-70-g8012bd6348-20261231"

    @Test
    fun `current libraries are kept without a download`() {
        dir.putLibraries(current)
        assertTrue(LavFfmpeg.ensure(dir) { fail("Nothing should be downloaded.") })
    }

    @Test
    fun `an empty folder gets the libraries`() {
        assertTrue(LavFfmpeg.ensure(dir) { it.putLibraries(current) })
        assertEquals(setOf("avcodec-63.dll", "avformat-63.dll", "avutil-61.dll"), names())
    }

    @Test
    fun `libraries left by Dream Displays are replaced and the decoder stays`() {
        dir.putLibraries("n9.0.2-61-gd59078794d-20261121")
        dir.putLibraries("n8.1", major = 62)
        File(dir, "dreamdisplays_lav.dll").writeText("decoder")
        assertTrue(LavFfmpeg.ensure(dir) { it.putLibraries(current) })
        assertEquals(setOf("avcodec-63.dll", "avformat-63.dll", "avutil-61.dll", "dreamdisplays_lav.dll"), names())
        assertEquals(current, versionOf("avcodec-63.dll"))
        assertEquals(current, versionOf("avutil-61.dll"))
        assertFalse(LavFfmpeg.keptOldLibraries)
        assertEquals("decoder", File(dir, "dreamdisplays_lav.dll").readText())
    }

    @Test
    fun `a failed download keeps the old libraries`() {
        dir.putLibraries("n9.0.3")
        val before = names()
        assertTrue(LavFfmpeg.ensure(dir) { throw IOException("offline") })
        assertEquals(before, names())
        assertTrue(LavFfmpeg.keptOldLibraries)
        assertEquals("n9.0.3", versionOf("avcodec-63.dll"))
    }

    @Test
    fun `a download of another version is not installed`() {
        dir.putLibraries("n9.0.3")
        assertTrue(LavFfmpeg.ensure(dir) { it.putLibraries("N-124716-g054dffd133-20260531") })
        assertEquals("n9.0.3", versionOf("avutil-61.dll"))
    }

    @Test
    fun `a failed download into an empty folder reports no libraries`() {
        assertFalse(LavFfmpeg.ensure(dir) { throw IOException("offline") })
    }

    @Test
    fun `a swap that stopped halfway is finished on the next start`() {
        dir.putLibraries(current)
        File(dir, "avutil-61.dll").delete()
        assertTrue(LavFfmpeg.ensure(dir) { it.putLibraries(current) })
        assertEquals(current, versionOf("avutil-61.dll"))
    }

    @Test
    fun `a file that can't be replaced puts every old library back`() {
        dir.putLibraries("n9.0.3")
        // A folder that isn't empty can't be overwritten, like a library another running game holds open.
        File(dir, "LICENSE.txt/held").mkdirs()
        assertTrue(LavFfmpeg.ensure(dir) { it.putLibraries(current); File(it, "LICENSE.txt").writeText("LGPL") })
        for (name in ["avcodec-63.dll", "avformat-63.dll", "avutil-61.dll"]) assertEquals("n9.0.3", versionOf(name))
    }

    @Test
    fun `only the pinned build or a newer one of its release counts as current`() {
        for (version in [current, "n9.1-100-gabc", "n9.1.1", "n9.1.2-3-gabc"]) assertTrue(LavFfmpeg.isCurrentVersion(version), version)
        for (version in ["n9.1", "n9.1-7-gb19b76de55-20261130", "n9.0.3", "n9.10", "n8.1", "N-124716-g054dffd133-20260531"]) {
            assertFalse(LavFfmpeg.isCurrentVersion(version), version)
        }
    }
}
