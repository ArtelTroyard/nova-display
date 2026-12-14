// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.util

import com.dreamdisplays.shared.NovaIds
import java.nio.file.Files
import kotlin.io.path.createDirectories
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LegacyIdMigrationTest {
    @Test
    fun movesTheOldFolderWhenTheNewOneIsMissing() {
        val parent = Files.createTempDirectory("nova-migrate")
        parent.resolve("dreamdisplays").createDirectories().resolve("settings.json").writeText("old")

        val fresh = LegacyIdMigration.modFolder(parent)

        assertEquals(parent.resolve("novadisplay"), fresh)
        assertEquals("old", fresh.resolve("settings.json").readText())
        assertFalse(parent.resolve("dreamdisplays").exists())
    }

    @Test
    fun replacesAnEmptyNewFolder() {
        val parent = Files.createTempDirectory("nova-migrate")
        parent.resolve("dreamdisplays").createDirectories().resolve("a.json").writeText("old")
        parent.resolve("novadisplay").createDirectories()

        val fresh = LegacyIdMigration.modFolder(parent)

        assertEquals("old", fresh.resolve("a.json").readText())
    }

    @Test
    fun neverOverwritesNewData() {
        val parent = Files.createTempDirectory("nova-migrate")
        parent.resolve("dreamdisplays").createDirectories().resolve("a.json").writeText("old")
        parent.resolve("novadisplay").createDirectories().resolve("a.json").writeText("new")

        val fresh = LegacyIdMigration.modFolder(parent)

        assertEquals("new", fresh.resolve("a.json").readText())
        assertTrue(parent.resolve("dreamdisplays").resolve("a.json").exists())
    }

    @Test
    fun movesThePaperPluginFolder() {
        val plugins = Files.createTempDirectory("nova-plugins")
        plugins.resolve("DreamDisplays").createDirectories().resolve("config.toml").writeText("x = 1")

        val fresh = LegacyIdMigration.pluginFolder(plugins)

        assertEquals(plugins.resolve("NovaDisplay"), fresh)
        assertEquals("x = 1", fresh.resolve("config.toml").readText())
    }

    @Test
    fun renamesTheDatabaseAndItsSideFiles() {
        val dir = Files.createTempDirectory("nova-db")
        dir.resolve("dreamdisplays.db").writeText("db")
        dir.resolve("dreamdisplays.db-wal").writeText("wal")

        val db = LegacyIdMigration.databaseFile(dir.toFile())

        assertEquals(dir.resolve("novadisplay.db").toFile(), db)
        assertEquals("db", db.readText())
        assertEquals("wal", dir.resolve("novadisplay.db-wal").readText())
        assertFalse(dir.resolve("dreamdisplays.db").exists())
    }

    @Test
    fun keepsAdminChosenPermissionNodes() {
        assertEquals("novadisplay.create", NovaIds.configuredNode(null, "create"))
        assertEquals("novadisplay.create", NovaIds.configuredNode("dreamdisplays.create", "create"))
        assertEquals("myserver.screens", NovaIds.configuredNode("myserver.screens", "create"))
        assertEquals("dreamdisplays.delete.others", NovaIds.legacyNodeOf("novadisplay.delete.others"))
        assertNull(NovaIds.legacyNodeOf("group.premium"))
    }
}
