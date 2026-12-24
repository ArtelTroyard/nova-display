// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.core.server.storage

import com.dreamdisplays.util.json.JsonFileStore
import kotlinx.serialization.Serializable
import org.slf4j.LoggerFactory

/**
 * JSON persistence for the server-wide change lockout, so it survives a restart.
 */
class ChangeLockoutStore(
    private val files: JsonFileStore,
    private val fileName: String,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @Serializable
    private data class State(val enabled: Boolean = false)

    /**
     * Whether the lockout was on when it was last saved; off when nothing is saved yet.
     */
    fun load(): Boolean =
        files.readVersioned(files.file(fileName), State.serializer(), SCHEMA_VERSION, logger)?.enabled ?: false

    /**
     * Overwrites the saved state with [enabled].
     */
    fun save(enabled: Boolean) {
        if (!files.ensureDir(logger)) return
        files.writeVersioned(files.file(fileName), State.serializer(), State(enabled), SCHEMA_VERSION, logger)
    }

    private companion object {
        const val SCHEMA_VERSION = 1
    }
}
