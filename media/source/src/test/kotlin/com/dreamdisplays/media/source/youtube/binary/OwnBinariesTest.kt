// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.media.source.youtube.binary

import java.io.File
import java.time.LocalDate
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OwnBinariesTest {
    private val today = LocalDate.of(2027, 1, 1)

    @Test
    fun `a yt-dlp older than 90 days is outdated`() {
        assertTrue(YtDlpBinary.isOutdated("2026.06.09", today))
        assertTrue(YtDlpBinary.isOutdated("Deprecated Feature: old Python\n2025.10.14.232845\n", today))
        assertFalse(YtDlpBinary.isOutdated("2026.10.03", today))
        assertTrue(YtDlpBinary.isOutdated("2026.10.02", today))
    }

    @Test
    fun `a version without a readable date counts as current`() {
        for (version in listOf("", "custom build", "2026.13.40", "1.2.3")) {
            assertFalse(YtDlpBinary.isOutdated(version, today), version)
        }
    }

    @Test
    fun `an earlier Deno is found while the current one is missing`() {
        val root = createTempDirectory("deno").toFile()
        try {
            fun put(folder: String, content: String, modified: Long) = File(root, "$folder/deno").apply {
                parentFile.mkdirs()
                writeText(content)
                setExecutable(true)
                setLastModified(modified)
            }
            assertNull(DenoBinary.olderBuild(File(root, "none"), "x86_64-unknown-linux-gnu", "deno"))
            put("x86_64-unknown-linux-gnu-2.9.0", "a", 1_000_000)
            val newest = put("x86_64-unknown-linux-gnu-2.9.5", "b", 2_000_000)
            put("x86_64-unknown-linux-gnu-2.9.6", "", 3_000_000)
            put("aarch64-apple-darwin-2.9.7", "c", 4_000_000)
            assertEquals(newest, DenoBinary.olderBuild(root, "x86_64-unknown-linux-gnu", "deno"))
        } finally {
            root.deleteRecursively()
        }
    }
}
