// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.core.server.managers

import com.dreamdisplays.core.protocol.common.packets.*
import com.dreamdisplays.core.server.storage.ChangeLockoutStore
import org.slf4j.LoggerFactory
import java.util.*

/**
 * The server-wide lockout (#12): while it is on, only staff may place, change or delete displays.
 * Playback is untouched: videos and queues keep running, and play, pause and seek still work.
 *
 * This only holds the state and says which packets count as a change. The platform code decides who
 * is staff and refuses everyone else.
 */
object ChangeLockout {
    private val logger = LoggerFactory.getLogger(javaClass)
    private var store: ChangeLockoutStore? = null

    /**
     * Whether changes are locked right now.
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
        logger.info("$by turned the display change lockout ${if (on) "on" else "off"}.")
    }

    /**
     * The display [packet] would change, or `null` when the lockout doesn't concern it. The Admin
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
        else -> null
    }
}
