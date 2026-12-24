// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.util

import com.dreamdisplays.shared.NovaIds
import org.slf4j.LoggerFactory
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.concurrent.ConcurrentHashMap
import kotlin.io.path.isDirectory
import kotlin.io.path.listDirectoryEntries

/**
 * One-time move of Dream Displays / Nova Display 1.0.0 folders and files to Nova Display's own
 * names (#36).
 *
 * Every place that builds one of these paths goes through [modFolder] or [pluginFolder], so the
 * move always happens before anything reads or creates the new folder, whichever side (client,
 * integrated server, dedicated server) gets there first.
 *
 * Rules: an old folder is moved only when the new one doesn't exist yet (an empty new folder counts
 * as missing). Existing new data is never overwritten. If both hold data, the new one is used and
 * the old one is left alone, with a warning in the log.
 */
object LegacyIdMigration {
    private val logger = LoggerFactory.getLogger("NovaDisplay/Migration")
    private val resolved = ConcurrentHashMap<Path, Path>()

    /**
     * `<parent>/novadisplay`, after moving `<parent>/dreamdisplays` there if needed. Use it for
     * every config or world data folder (`config/`, `world/`).
     */
    fun modFolder(parent: Path): Path = migrate(parent, NovaIds.LEGACY_ID, NovaIds.ID)

    /** [File] form of [modFolder]. */
    fun modFolder(parent: File): File = modFolder(parent.toPath()).toFile()

    /**
     * `plugins/NovaDisplay`, after moving `plugins/DreamDisplays` there if needed. [pluginsDir] is
     * the server's `plugins/` folder.
     */
    fun pluginFolder(pluginsDir: Path): Path =
        migrate(pluginsDir, NovaIds.LEGACY_PLUGIN_NAME, NovaIds.PLUGIN_NAME)

    /**
     * Renames `dreamdisplays.db` (and its SQLite `-wal`, `-shm` and `-journal` side files) in
     * [dataDir] to `novadisplay.db` when the new database doesn't exist yet. Returns the database
     * file to open: the old one if it can't be renamed right now, for example because another program
     * has it open, so the displays still load and the next start tries again (#184). Must run before
     * the database is opened.
     */
    fun databaseFile(dataDir: File): File = databaseFile(dataDir) { from, to -> Files.move(from, to) }

    @Synchronized
    internal fun databaseFile(dataDir: File, move: (Path, Path) -> Unit): File {
        val fresh = File(dataDir, NovaIds.DATABASE_FILE)
        val legacy = File(dataDir, NovaIds.LEGACY_DATABASE_FILE)
        if (!legacy.isFile) return fresh
        if (fresh.exists()) {
            logger.warn(
                "Both {} and {} exist. Using {}; the old file is left untouched.",
                legacy.absolutePath, fresh.absolutePath, fresh.name,
            )
            return fresh
        }
        val movedSides = mutableListOf<Pair<Path, Path>>()
        try {
            // Side files first, so a failure can't leave a renamed main file without its journal.
            for (suffix in SQLITE_SIDE_FILES) {
                val side = File(dataDir, NovaIds.LEGACY_DATABASE_FILE + suffix)
                if (!side.exists()) continue
                val target = File(dataDir, NovaIds.DATABASE_FILE + suffix).toPath()
                move(side.toPath(), target)
                movedSides += side.toPath() to target
            }
            move(legacy.toPath(), fresh.toPath())
            logger.info("Renamed the display database {} to {}.", legacy.absolutePath, fresh.name)
            return fresh
        } catch (e: IOException) {
            logger.warn(
                "Could not rename {} to {}. Using the old file for now; the next start tries again.",
                legacy.absolutePath, fresh.name, e,
            )
        }
        for ((side, target) in movedSides) {
            try {
                move(target, side)
            } catch (e: IOException) {
                logger.error(
                    "Could not move {} back to {}. Stop the server and rename it by hand, or the latest display changes may be missing.",
                    target, side.fileName, e,
                )
            }
        }
        return legacy
    }

    private fun migrate(parent: Path, legacyName: String, newName: String): Path {
        val key = parent.toAbsolutePath().normalize().resolve(newName)
        return resolved.computeIfAbsent(key) {
            val fresh = parent.resolve(newName)
            try {
                moveOnce(parent.resolve(legacyName), fresh)
            } catch (e: Exception) {
                logger.error("Could not check {} for an old {} folder to move.", parent.toAbsolutePath(), legacyName, e)
                fresh
            }
        }
    }

    private fun moveOnce(legacy: Path, fresh: Path): Path {
        if (!legacy.isDirectory()) return fresh
        if (Files.exists(fresh)) {
            if (!fresh.isDirectory() || fresh.listDirectoryEntries().isNotEmpty()) {
                logger.warn(
                    "Both {} and {} exist. Using the new folder; the old one is left untouched.",
                    legacy.toAbsolutePath(), fresh.toAbsolutePath(),
                )
                return fresh
            }
            Files.delete(fresh) // Empty: nothing to lose
        }
        try {
            Files.move(legacy, fresh)
            logger.info("Moved {} to {}.", legacy.toAbsolutePath(), fresh.toAbsolutePath())
        } catch (moveError: IOException) {
            // A rename can fail across drives or on a locked file (Windows). Copy into a temporary
            // sibling and rename that, so a failed copy never leaves a half-filled new folder.
            val staging = fresh.resolveSibling("${fresh.fileName}.migrating")
            try {
                staging.toFile().deleteRecursively()
                legacy.toFile().copyRecursively(staging.toFile(), overwrite = false)
                Files.move(staging, fresh)
                logger.info(
                    "Copied {} to {}. The old folder was left in place and can be deleted.",
                    legacy.toAbsolutePath(), fresh.toAbsolutePath(),
                )
            } catch (copyError: Exception) {
                staging.toFile().deleteRecursively()
                copyError.addSuppressed(moveError)
                logger.error(
                    "Could not move {} to {}. Starting with an empty {} folder; move the old folder by hand to keep its data.",
                    legacy.toAbsolutePath(), fresh.toAbsolutePath(), fresh.fileName, copyError,
                )
            }
        }
        return fresh
    }

    private val SQLITE_SIDE_FILES = listOf("-wal", "-shm", "-journal")
}
