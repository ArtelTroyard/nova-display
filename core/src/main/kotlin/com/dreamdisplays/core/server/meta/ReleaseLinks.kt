// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.core.server.meta

/**
 * Points the download links in server messages at the builds a server wants its players to get.
 */
object ReleaseLinks {
    /** Every release, newest first, so a beta or alpha build can be at the top. */
    const val ALL = "https://github.com/ArtelTroyard/nova-display/releases"

    /** GitHub's redirect to the newest full release; it never opens a pre-release. */
    const val STABLE = "$ALL/latest"

    /**
     * Returns [message] (plain text, or a JSON message as maps and lists) with its release page links
     * switched to [ALL] when [includeBetas] is on, and to [STABLE] otherwise. Other links are kept.
     */
    fun apply(message: Any?, includeBetas: Boolean): Any? = when (message) {
        ALL, STABLE -> if (includeBetas) ALL else STABLE
        is Map<*, *> -> message.mapValues { (_, value) -> apply(value, includeBetas) }
        is List<*> -> message.map { apply(it, includeBetas) }
        else -> message
    }
}
