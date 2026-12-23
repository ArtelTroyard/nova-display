// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.core.server.config

import org.slf4j.LoggerFactory
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LanguageStoreTest {
    private val dataDir: File = Files.createTempDirectory("nova-lang").toFile()
    private val enFile = File(dataDir, "lang/en.json")
    private val warnings = mutableListOf<String>()

    @AfterTest
    fun cleanUp() {
        dataDir.deleteRecursively()
    }

    /** Starts a server whose jar bundles [en] and lists [previous] as the texts of earlier releases. */
    private fun start(en: String, previous: String = "{}"): LanguageStore {
        val resources = mapOf(
            "assets/dreamdisplays/lang/server/en.json" to en,
            LanguageFileUpdater.PREVIOUS_RESOURCE to previous,
        )
        val store = LanguageStore(dataDir, { resources[it]?.byteInputStream() }, warnings::add)
        store.extractLangFiles()
        store.loadMessages(LoggerFactory.getLogger(javaClass))
        return store
    }

    private fun installOld(text: String) {
        enFile.parentFile.mkdirs()
        enFile.writeText(text)
    }

    @Test
    fun `an old default from an earlier release is updated and a custom message is kept`() {
        installOld("""{"a": "old a", "b": "my own b", "extra": "mine"}""")
        val store = start(
            """{"a": "new a", "b": "new b", "c": "new c"}""",
            previous = """{"en.json": {"a": ["older a", "old a"], "b": ["old b"]}}""",
        )
        assertEquals(mapOf<String, Any>("a" to "new a", "b" to "my own b", "c" to "new c", "extra" to "mine"), store.messages)
        assertTrue("new a" in enFile.readText())
        assertEquals(emptyList(), warnings)
    }

    @Test
    fun `later updates need no list of old texts`() {
        start("""{"a": "one", "b": "one"}""")
        enFile.writeText("""{"a": "one", "b": "mine"}""")
        val store = start("""{"a": "two", "b": "two"}""")
        assertEquals(mapOf<String, Any>("a" to "two", "b" to "mine"), store.messages)
        assertEquals("three", start("""{"a": "three", "b": "three"}""").messages["a"])
        assertEquals("mine", store.messages["b"])
    }

    @Test
    fun `an edit survives a restart and an up-to-date file is not rewritten`() {
        val bundled = """{"a": "one"}"""
        start(bundled)
        enFile.writeText("""{ "a":"mine" }""")
        start(bundled)
        assertEquals("""{ "a":"mine" }""", enFile.readText())
        assertFalse(File(dataDir, "lang/en.json.tmp").exists())
    }

    @Test
    fun `a damaged record of shipped texts never overwrites a custom message`() {
        start("""{"a": "one"}""")
        enFile.writeText("""{"a": "mine"}""")
        File(dataDir, "lang/${LanguageFileUpdater.SHIPPED_FILE}").writeText("not json")
        assertEquals("mine", start("""{"a": "two"}""").messages["a"])
        assertEquals(1, warnings.size)
    }

    @Test
    fun `a file that can't be updated is reported until a reload updates it`() {
        assertFalse(start("""{"a": "one"}""").hasOutdatedFiles)
        // A folder in place of the temporary file makes the write fail, also when the tests run as root.
        val blocker = File(dataDir, "lang/en.json.tmp").apply { mkdirs() }
        assertTrue(start("""{"a": "two"}""").hasOutdatedFiles)
        assertTrue("/display reload" in warnings.single())

        blocker.delete()
        val store = start("""{"a": "two"}""")
        assertFalse(store.hasOutdatedFiles)
        assertEquals("two", store.messages["a"])
    }

    @Test
    fun `structured messages are updated too`() {
        installOld("""{"m": {"text": "old", "extra": [{"text": "x"}]}}""")
        start(
            """{"m": {"text": "new"}}""",
            previous = """{"en.json": {"m": [{"extra": [{"text": "x"}], "text": "old"}]}}""",
        )
        assertTrue("new" in enFile.readText() && "old" !in enFile.readText())
    }
}
