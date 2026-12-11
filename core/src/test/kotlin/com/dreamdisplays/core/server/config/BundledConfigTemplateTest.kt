package com.dreamdisplays.core.server.config

import org.tomlj.Toml
import org.tomlj.TomlParseResult
import java.io.File
import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Guards the config.toml that servers generate on first start: every setting the `[display]`
 * section understands must be written there, so admins can find it without the wiki.
 */
class BundledConfigTemplateTest {
    private val template: TomlParseResult by lazy {
        // Gradle runs tests from the module directory (core/).
        val file = File("../platform/resources/src/main/resources/assets/dreamdisplays/lang/server/config.toml")
        assertTrue(file.isFile, "bundled config.toml not found at ${file.absolutePath}")
        Toml.parse(file.toPath()).also {
            assertFalse(it.hasErrors(), "bundled config.toml does not parse: ${it.errors()}")
        }
    }

    @Test
    fun `every display setting is listed in the generated config`() {
        val missing = SettingsSection.DisplayConfig::class.java.declaredFields
            .filterNot { Modifier.isStatic(it.modifiers) }
            .map { "display.${it.name}" }
            .filterNot { template.contains(it) }

        assertTrue(missing.isEmpty(), "missing from bundled config.toml: $missing")
    }

    @Test
    fun `the generated config keeps the link and queue defaults`() {
        val display = parseServerConfig(template).settings.display
        val defaults = SettingsSection.DisplayConfig()

        assertEquals(defaults.max_links_per_player, display.max_links_per_player)
        assertEquals(defaults.max_queue_size, display.max_queue_size)
    }
}
