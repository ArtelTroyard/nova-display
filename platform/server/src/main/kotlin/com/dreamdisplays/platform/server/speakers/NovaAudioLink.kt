// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.server.speakers

import org.slf4j.LoggerFactory

/**
 * Runs [connect] when Nova Audio is [installed]. Its API can still change: a version that doesn't fit is
 * reported in the log, and Nova Display runs without it.
 */
fun connectNovaAudio(installed: Boolean, connect: () -> Unit) {
    if (!installed) return
    try {
        connect()
    } catch (e: LinkageError) {
        ServerSpeakers.current = null
        LoggerFactory.getLogger(ServerSpeakers::class.java)
            .error("This version of Nova Audio doesn't work with this Nova Display. Update both.", e)
    }
}
