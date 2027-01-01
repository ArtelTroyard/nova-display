// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.media.runtime.download

import java.util.concurrent.ConcurrentHashMap

/**
 * The files Nova Display fetches or installs for itself (`FFmpeg`, `yt-dlp`, `Deno`, the native libraries) that are
 * missing or out of date because that failed. Each part that provides such a file reports here; the client warns the
 * player. Names are shown as they are, in every language.
 */
object SupportFiles {
    private val failed: MutableSet<String> = ConcurrentHashMap.newKeySet()

    /** The files that couldn't be updated, sorted by name. */
    val outdated: List<String> get() = failed.sorted()

    /** Getting a current [name] failed. An older copy may still be in use. */
    fun reportFailed(name: String) {
        failed += name
    }

    /** [name] is current after all, for example from another download source. */
    fun reportCurrent(name: String) {
        failed -= name
    }
}
