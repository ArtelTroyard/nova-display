// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.shared

/**
 * Nova Display's own ids, and the Dream Displays ids they replace (#36).
 *
 * [ID] is the mod id, the network channel namespace, the permission prefix and the name of the
 * config / data folders. [LEGACY_ID] is what Dream Displays and Nova Display 1.0.0 used for all of
 * those; it is still read so existing worlds, configs and permission grants keep working.
 *
 * Kept on [LEGACY_ID] on purpose, since none of them is visible to players: the resource namespace
 * ([ASSETS_NAMESPACE]: textures, shaders, translation keys), the mixin configs, the native library
 * names and the `com.dreamdisplays` Kotlin packages (upstream attribution, LGPL-3.0).
 */
object NovaIds {
    /** Nova Display's mod id, channel namespace and permission prefix. */
    const val ID: String = "novadisplay"

    /** The id Dream Displays and Nova Display 1.0.0 used. */
    const val LEGACY_ID: String = "dreamdisplays"

    /** Namespace of the bundled resources (`assets/dreamdisplays/...`), unchanged by the rename. */
    const val ASSETS_NAMESPACE: String = LEGACY_ID

    /** Paper plugin name, which is also its data folder under `plugins/`. */
    const val PLUGIN_NAME: String = "NovaDisplay"

    /** The Paper plugin name (and data folder) Dream Displays and Nova Display 1.0.0 used. */
    const val LEGACY_PLUGIN_NAME: String = "DreamDisplays"

    /** SQLite database file name inside the data folder. */
    const val DATABASE_FILE: String = "$ID.db"

    /** The SQLite database file name Dream Displays and Nova Display 1.0.0 used. */
    const val LEGACY_DATABASE_FILE: String = "$LEGACY_ID.db"

    private const val NODE_PREFIX = "$ID."
    private const val LEGACY_NODE_PREFIX = "$LEGACY_ID."

    /** The permission node `novadisplay.<suffix>`. */
    fun node(suffix: String): String = NODE_PREFIX + suffix

    /**
     * The Dream Displays node a Nova Display [node] replaces (`novadisplay.create` ->
     * `dreamdisplays.create`), or `null` when [node] isn't one of Nova Display's own.
     */
    fun legacyNodeOf(node: String): String? =
        if (node.startsWith(NODE_PREFIX)) LEGACY_NODE_PREFIX + node.removePrefix(NODE_PREFIX) else null

    /**
     * The permission node a config value should use for the setting whose default is
     * `novadisplay.<suffix>`.
     *
     * A missing value, or one still set to the old default `dreamdisplays.<suffix>` (every config
     * written by Dream Displays or Nova Display 1.0.0), becomes the new default. Any other value was
     * chosen by the server admin and is kept exactly as written.
     */
    fun configuredNode(value: String?, suffix: String): String {
        val fresh = node(suffix)
        return if (value == null || value == LEGACY_NODE_PREFIX + suffix) fresh else value
    }
}
