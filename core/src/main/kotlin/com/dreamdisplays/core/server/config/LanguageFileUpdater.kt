// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.core.server.config

import com.dreamdisplays.util.asJsonObjectOrNull
import com.dreamdisplays.util.json.DreamJson
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import java.io.File
import java.io.InputStream
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Brings a server's own copies of the message files up to date without touching messages the
 * server owner changed.
 *
 * [SHIPPED_FILE] remembers the text each message had when it was last written. A message that still
 * has that text was never edited, so it follows the bundled one; anything else is the owner's and
 * stays. Servers from before that file existed are recognized by [PREVIOUS_RESOURCE], which lists
 * the texts earlier releases shipped. It doesn't need new entries: [SHIPPED_FILE] covers later changes.
 */
internal class LanguageFileUpdater(
    private val langFolder: File,
    private val resourceLookup: (String) -> InputStream?,
    private val warn: (String) -> Unit,
) {
    private val shippedFile = File(langFolder, SHIPPED_FILE)

    /**
     * Updates the files of [bundled] (file name to bundled messages) that already exist.
     * Returns whether all of them are up to date now.
     */
    fun update(bundled: Map<String, JsonObject>): Boolean {
        var upToDate = true
        val shipped = readShipped()
        val previous by lazy { readPrevious() }
        val nowShipped = LinkedHashMap<String, JsonElement>(shipped)

        for ((fileName, defaults) in bundled) {
            runCatching {
                val file = File(langFolder, fileName)
                val own = parse(file.readText()) ?: return@runCatching
                val before = shipped[fileName]?.asJsonObjectOrNull()
                val isOldDefault: (String, JsonElement) -> Boolean = if (before != null) {
                    { key, value -> before[key] == value }
                } else {
                    { key, value -> (previous[fileName]?.asJsonObjectOrNull()?.get(key) as? JsonArray)?.contains(value) == true }
                }
                val merged = merge(own, defaults, isOldDefault)
                if (merged != own) write(file, merged)
                nowShipped[fileName] = defaults
            }.onFailure {
                upToDate = false
                warn(
                    "The language file $fileName is out of date and could not be updated (${it.message}). " +
                        "Check that the server may write to ${langFolder.path}, then run /display reload."
                )
            }
        }

        if (nowShipped == shipped) return upToDate
        runCatching { write(shippedFile, JsonObject(nowShipped)) }
            .onFailure { warn("Could not write ${shippedFile.name}: ${it.message}") }
        return upToDate
    }

    /** The bundled messages in their order, with the owner's texts kept, then any extra lines the owner has. */
    private fun merge(
        own: JsonObject, defaults: JsonObject, isOldDefault: (String, JsonElement) -> Boolean,
    ): JsonObject {
        val merged = LinkedHashMap<String, JsonElement>()
        for ((key, default) in defaults) {
            val value = own[key]
            merged[key] = if (value == null || isOldDefault(key, value)) default else value
        }
        for ((key, value) in own) merged.putIfAbsent(key, value)
        return JsonObject(merged)
    }

    private fun readShipped(): JsonObject {
        if (!shippedFile.exists()) return JsonObject(emptyMap())
        return runCatching { parse(shippedFile.readText()) }
            .onFailure { warn("Could not read ${shippedFile.name}: ${it.message}") }
            .getOrNull() ?: JsonObject(emptyMap())
    }

    private fun readPrevious(): JsonObject =
        resourceLookup(PREVIOUS_RESOURCE)?.use { parse(it.readBytes().decodeToString()) } ?: JsonObject(emptyMap())

    private fun parse(text: String): JsonObject? = DreamJson.compact.parseToJsonElement(text).asJsonObjectOrNull()

    /** Writes through a temporary file, so a crash can't leave a half-written message file behind. */
    private fun write(file: File, content: JsonObject) {
        val temp = File(langFolder, "${file.name}.tmp")
        temp.writeText(DreamJson.pretty.encodeToString(JsonObject.serializer(), content) + "\n")
        try {
            Files.move(
                temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE,
            )
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    companion object {
        const val SHIPPED_FILE = ".shipped.json"
        const val PREVIOUS_RESOURCE = "assets/dreamdisplays/lang_previous/server.json"
    }
}
