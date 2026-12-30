// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.server.speakers

import java.util.*

/**
 * The speakers of the displays on this server, for the Admin screen. An add-on that has speaker blocks, such
 * as Nova Audio, installs itself here.
 */
interface ServerSpeakers {
    /**
     * Every speaker of [displayId]. Call this on the server thread.
     */
    fun ofDisplay(displayId: UUID): List<ServerSpeaker>

    /**
     * The chat command that removes every speaker of [displayId], or `null` when the installed version of the
     * add-on has no such command.
     */
    fun removeCommand(displayId: UUID): String?

    companion object {
        /**
         * The installed add-on, or `null`.
         */
        @Volatile
        var current: ServerSpeakers? = null
    }
}

/**
 * One speaker: its place ([com.dreamdisplays.core.protocol.common.packets.AdminSpeaker.place]), its lowest block, and who made it.
 */
class ServerSpeaker(val place: Int, val x: Int, val y: Int, val z: Int, val ownerId: UUID)
