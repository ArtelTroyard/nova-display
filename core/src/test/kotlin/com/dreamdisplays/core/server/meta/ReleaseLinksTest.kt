// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.core.server.meta

import com.dreamdisplays.core.server.config.LANGUAGE_FILES
import com.dreamdisplays.core.server.config.LanguageStore
import java.io.File
import java.nio.file.Files
import org.slf4j.LoggerFactory
import kotlin.test.Test
import kotlin.test.assertEquals

class ReleaseLinksTest {
    private fun message(url: String): Map<String, Any> = mapOf(
        "text" to "",
        "extra" to listOf(mapOf("text" to "Download", "clickEvent" to mapOf("action" to "open_url", "value" to url))),
    )

    @Test
    fun `links open the newest full release unless betas are included`() {
        for (url in listOf(ReleaseLinks.ALL, ReleaseLinks.STABLE)) {
            assertEquals<Any?>(message(ReleaseLinks.STABLE), ReleaseLinks.apply(message(url), includeBetas = false))
            assertEquals<Any?>(message(ReleaseLinks.ALL), ReleaseLinks.apply(message(url), includeBetas = true))
        }
    }

    @Test
    fun `a server's own link and plain messages are kept`() {
        val own = message("https://example.com/modpack")
        assertEquals<Any?>(own, ReleaseLinks.apply(own, includeBetas = false))
        assertEquals<Any?>("&7N |&f Hi", ReleaseLinks.apply("&7N |&f Hi", includeBetas = true))
        assertEquals(null, ReleaseLinks.apply(null, includeBetas = false))
    }

    @Test
    fun `the download and update links are red and stable in every language`() {
        val dataDir = Files.createTempDirectory("nova-links").toFile()
        try {
            // Gradle runs tests from the module directory (core/).
            val resources = File("../platform/resources/src/main/resources")
            val store = LanguageStore(dataDir, { File(resources, it).takeIf(File::isFile)?.inputStream() }, { error(it) })
            store.extractLangFiles()
            store.loadMessages(LoggerFactory.getLogger(javaClass))
            for (file in LANGUAGE_FILES) for (key in listOf("newVersion", "displayBlockBreak", "modRequired")) {
                val message = store.languages.getValue(file.removeSuffix(".json"))[key] as Map<*, *>
                val link = (message["extra"] as List<*>).map { it as Map<*, *> }.single { "clickEvent" in it }
                assertEquals("#FF5555", link["color"], "$file $key")
                assertEquals(ReleaseLinks.STABLE, (link["clickEvent"] as Map<*, *>)["value"], "$file $key")
            }
        } finally {
            dataDir.deleteRecursively()
        }
    }
}
