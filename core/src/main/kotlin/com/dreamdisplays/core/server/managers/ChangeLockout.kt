// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.core.server.managers

import com.dreamdisplays.api.playback.model.DisplayAccess
import com.dreamdisplays.core.protocol.common.packets.*
import com.dreamdisplays.core.server.storage.ChangeLockoutStore
import org.slf4j.LoggerFactory
import java.util.*

/**
 * The server-wide lockout (#12): while it is on, every display counts as if its access were Server
 * Staff ([accessNow]), for its owner too, and only staff may place or delete displays. Videos and
 * queues keep running. The access saved on each display isn't touched, so it counts again as soon as
 * the lockout is off.
 *
 * This only holds the state and says which packets it stops. The platform code decides who is staff
 * and refuses everyone else.
 */
object ChangeLockout {
    private val logger = LoggerFactory.getLogger(javaClass)
    private var store: ChangeLockoutStore? = null

    /**
     * Whether displays are locked right now.
     */
    @Volatile
    var enabled: Boolean = false
        private set

    /**
     * Restores the state saved in [store], and saves later changes there.
     */
    @Synchronized
    fun init(store: ChangeLockoutStore) {
        this.store = store
        enabled = store.load()
    }

    /**
     * Turns the lockout on or off, live, and saves it. [by] is who did it, for the server log.
     */
    @Synchronized
    fun set(on: Boolean, by: String) {
        if (enabled == on) return
        enabled = on
        store?.save(on)
        logger.info("$by turned the display lockout ${if (on) "on" else "off"}.")
    }

    /**
     * The access level that counts right now for a display whose own, saved one is [saved].
     */
    fun accessNow(saved: DisplayAccess): DisplayAccess = if (enabled) DisplayAccess.STAFF else saved

    /**
     * The display [packet] would change or control, or `null` when the lockout doesn't concern it. The Admin
     * screen's own packets aren't listed: they are staff-only already.
     */
    fun changedDisplay(packet: DreamPacket): UUID? = when (packet) {
        is DisplayDelete -> packet.id
        is SetVideo -> packet.id
        is SetLocked -> packet.id
        is SetLoop -> packet.id
        is SetPowered -> packet.id
        is SetAudioRange -> packet.id
        is SetMode -> packet.id
        is QueueAdd -> packet.id
        is QueueRemove -> packet.id
        is QueueSkip -> packet.id
        is QueueClear -> packet.id
        is SyncUnlink -> packet.id
        // A watch party puts its own video on the display.
        is WatchPartyStart -> packet.id
        is PlaybackCommand -> packet.id
        else -> null
    }
}
