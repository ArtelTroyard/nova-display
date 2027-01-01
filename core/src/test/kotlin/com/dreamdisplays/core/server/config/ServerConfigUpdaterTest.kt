// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.core.server.config

import org.tomlj.Toml
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ServerConfigUpdaterTest {
    private val dir = Files.createTempDirectory("nova-config").toFile()
    private val file = File(dir, "config.toml")
    private val warnings = mutableListOf<String>()

    // Gradle runs tests from the module directory (core/).
    private val template =
        File("../platform/resources/src/main/resources/assets/dreamdisplays/lang/server/config.toml").readText()

    @AfterTest
    fun cleanUp() {
        dir.deleteRecursively()
    }

    private fun update(text: String): Boolean {
        file.writeText(text)
        return updateServerConfig(file, template, warnings::add)
    }

    private fun parsed(text: String) = parseServerConfig(Toml.parse(text))

    @Test
    fun `a current file is not touched`() {
        assertTrue(update(template))
        assertEquals(template, file.readText())
        assertEquals(emptyList(), warnings)
    }

    @Test
    fun `every setting can be added without changing what is in effect`() {
        assertTrue(update("# mine\n"), warnings.toString())
        val result = Toml.parse(file.toPath())
        assertEquals(Toml.parse(template).dottedKeySet(), result.dottedKeySet())
        assertEquals(parseServerConfig(null), parseServerConfig(result))
    }

    @Test
    fun `each setting can be added on its own`() {
        for (key in Toml.parse(template).dottedKeySet()) {
            val (section, name) = key.split('.')
            val lines = template.lines()
            val start = lines.indexOf("[$section]")
            val at = (start until lines.size).first { lines[it].startsWith("$name =") }
            val without = lines.filterIndexed { i, _ -> i != at }.joinToString("\n")
            assertTrue(update(without), "$key: $warnings")
            assertTrue(Toml.parse(file.toPath()).contains(key), key)
            assertEquals(parsed(without), parsed(file.readText()), key)
        }
    }

    @Test
    fun `own values, comments and line endings stay and the new setting lands in its section`() {
        val own = "[display] # my displays\r\nmax_width = 7\r\nupdates = false\r\n# note to self\r\n\r\n# next part\r\n" +
            "[mine]\r\nx = [\r\n  \"a\",\r\n]\r\n"
        assertTrue(update(own), warnings.toString())
        val text = file.readText()
        assertFalse(Regex("(?<!\r)\n").containsMatchIn(text))
        assertTrue(text.startsWith("[display] # my displays\r\nmax_width = 7\r\nupdates = false\r\n"))
        assertTrue(
            "# false: only full releases. true: the newest build of any kind\r\nbeta_updates = false\r\n" in
                text.substringBefore("[mine]")
        )
        assertTrue("# note to self\r\n\r\n# next part\r\n[mine]\r\nx = [\r\n  \"a\",\r\n]\r\n" in text)
        assertEquals(7, parsed(text).settings.maxWidth)
        assertTrue(update(text))
        assertEquals(text, file.readText())
    }

    @Test
    fun `a file with a mistake is left alone and reported`() {
        val broken = "[display]\nmax_width = = 7\n"
        assertFalse(update(broken))
        assertEquals(broken, file.readText())
        assertTrue("line 2" in warnings.single(), warnings.single())
    }

    @Test
    fun `a section written in another form is left alone and reported`() {
        val inline = "display = { max_width = 7 }\n"
        assertFalse(update(inline))
        assertEquals(inline, file.readText())
    }

    @Test
    fun `a file that is not UTF-8 is left alone and reported`() {
        val bytes = "# caf\u00e9\n".toByteArray(Charsets.ISO_8859_1)
        file.writeBytes(bytes)
        assertFalse(updateServerConfig(file, template, warnings::add))
        assertTrue(bytes.contentEquals(file.readBytes()))
    }

    @Test
    fun `a failed write keeps the old file and is reported`() {
        File(dir, "config.toml.tmp/x").mkdirs()
        val own = "[display]\nmax_width = 7\n"
        assertFalse(update(own))
        assertEquals(own, file.readText())
    }

    @Test
    fun `file permissions survive the update`() {
        file.writeText("[display]\n")
        val private = PosixFilePermissions.fromString("rw-------")
        if (runCatching { Files.setPosixFilePermissions(file.toPath(), private) }.isFailure) return
        assertTrue(updateServerConfig(file, template, warnings::add))
        assertEquals(private, Files.getPosixFilePermissions(file.toPath()))
    }
}
