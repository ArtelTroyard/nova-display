package com.dreamdisplays.core.server.meta

import com.dreamdisplays.util.ModVersion

/**
 * Checks for updates of plugin / mod from GitHub releases.
 */
object VersionState {
    @Volatile
    var modLatestVersion: ModVersion? = null

    @Volatile
    var pluginLatestVersion: String? = null
}
