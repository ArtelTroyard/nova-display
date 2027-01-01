// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.core.server.config

import org.tomlj.Toml
import org.tomlj.TomlParseResult
import java.io.File
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/**
 * Adds the settings a newer version brought to a server's existing config.toml, with their comments.
 *
 * Only adds lines: everything already in the file, comments included, stays as it is. An added setting gets the
 * value the server was using without it, so an update never changes how the server behaves.
 */
internal class ServerConfigUpdater(
    private val file: File,
    private val template: String,
    private val warn: (String) -> Unit,
) {
    /** One setting of the bundled file: its [line] and the comment lines right above it. */
    private class Setting(val section: String, val key: String, val line: String, val comments: List<String>) {
        val path get() = "$section.$key"
    }

    /** Returns whether the file has every setting now. On failure, it is left as it was. */
    fun update(): Boolean = runCatching {
        val target = file.toPath().toRealPath() // A linked config.toml must stay a link.
        val text = Files.readString(target)
        val before = parse(text)
        val missing = settings().filterNot { before.contains(it.path) }
        if (missing.isEmpty()) return true

        val updated = insert(text, missing)
        val after = parse(updated)
        check(parseServerConfig(after) == parseServerConfig(before)) { "the new settings would change the current ones" }
        check(missing.all { after.contains(it.path) }) { "the new settings did not end up in their sections" }
        write(target, updated)
        true
    }.getOrElse {
        warn(
            "config.toml could not be brought up to date (${it.message ?: it.javaClass.simpleName}), so it was left as it is. " +
                "Check it for mistakes and that the server may write to ${file.path}, then run /display reload."
        )
        false
    }

    private fun parse(text: String): TomlParseResult = Toml.parse(text).also { result ->
        check(!result.hasErrors()) { result.errors().first().let { "${it.position()}: ${it.message}" } }
    }

    private fun settings(): List<Setting> {
        val settings = mutableListOf<Setting>()
        var section = ""
        var comments = mutableListOf<String>()
        for (line in template.lines()) {
            val header = HEADER.find(line)
            val key = KEY.find(line)
            when {
                line.startsWith("#") -> comments += line
                header != null -> section = header.groupValues[1]
                key != null -> {
                    val name = key.groupValues[1]
                    val value = VALUES_IN_USE["$section.$name"]
                    settings += Setting(section, name, if (value == null) line else "$name = $value", comments)
                }
            }
            if (!line.startsWith("#")) comments = mutableListOf()
        }
        return settings
    }

    private fun insert(text: String, missing: List<Setting>): String {
        val newline = if ("\r\n" in text) "\r\n" else "\n"
        val lines = text.removeSuffix("\n").removeSuffix("\r").split(LINE_BREAK).toMutableList()
        for ((section, settings) in missing.groupBy { it.section }) {
            val added = settings.flatMap { setting ->
                (if (setting.comments.isEmpty()) emptyList() else listOf("")) + setting.comments + setting.line
            }
            val header = lines.indexOfFirst { HEADER.find(it)?.groupValues?.get(1) == section }
            if (header < 0) {
                lines += listOf("", "[$section]") + added.dropWhile { it.isEmpty() }
                continue
            }
            val next = (header + 1 until lines.size).firstOrNull { ANY_HEADER.containsMatchIn(lines[it]) } ?: lines.size
            // Comments at the end of a section may belong to the next one, so add above them.
            val last = (header until next).last { lines[it].isNotBlank() && !lines[it].trimStart().startsWith("#") }
            lines.addAll(last + 1, if (last == header) added.dropWhile { it.isEmpty() } else added)
        }
        return lines.joinToString(newline, postfix = newline)
    }

    /** Writes through a copy, which keeps the file's permissions: it can hold the database password. */
    private fun write(target: Path, content: String) {
        val temp = target.resolveSibling("${target.fileName}.tmp")
        try {
            Files.copy(target, temp, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES)
            Files.writeString(temp, content)
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING)
            }
        } catch (e: IOException) {
            runCatching { Files.deleteIfExists(temp) }
            throw e
        }
    }

    private companion object {
        val LINE_BREAK = Regex("\\r?\\n")
        val HEADER = Regex("""^\s*\[\s*(\w+)\s*]\s*(?:#.*)?$""")
        val ANY_HEADER = Regex("""^\s*\[\[?[^\[\],]+]]?\s*(?:#.*)?$""")
        val KEY = Regex("""^(\w+)\s*=""")

        /** Settings whose value in a new config.toml differs from what [parseServerConfig] uses when they are missing. */
        val VALUES_IN_USE = mapOf(
            "display.max_displays_per_player" to "100",
            "reports.cooldown" to "15",
            "storage.database" to "\"my_database\"",
            "storage.password" to "\"veryStrongPassword\"",
            "permissions.premium" to "\"group.premium\"",
        )
    }
}

/**
 * Adds missing settings to an existing config.toml from the bundled [template]. Returns whether the file is up to date.
 */
fun updateServerConfig(file: File, template: String?, warn: (String) -> Unit): Boolean {
    if (template == null) {
        warn("The bundled config.toml is missing, so ${file.name} could not be checked for new settings.")
        return true
    }
    return ServerConfigUpdater(file, template, warn).update()
}
