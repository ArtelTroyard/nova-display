package com.dreamdisplays.core.server.utils.net

import com.dreamdisplays.core.protocol.common.packets.ClientHello
import com.dreamdisplays.core.protocol.common.packets.ServerHello
import java.util.*
import java.util.concurrent.ConcurrentHashMap

/**
 * Tracks which connected players negotiated protocol v2.
 *
 * Players absent from the map stay on the frozen v1 protocol.
 */
object V2PlayerTracker {
    private val players = ConcurrentHashMap<UUID, ClientHello>()
    private val sentHellos = ConcurrentHashMap<UUID, ServerHello>()

    /**
     * Marks [uuid] as a v2 peer and remembers its advertised capabilities. A client that says hello
     * again is owed an answer again.
     */
    fun markV2(uuid: UUID, hello: ClientHello) {
        sentHellos.remove(uuid)
        players[uuid] = hello
    }

    /**
     * `true` if [uuid] completed the v2 hello; such players receive v2 packets only.
     */
    fun isV2(uuid: UUID): Boolean = players.containsKey(uuid)

    /**
     * The capabilities [uuid] advertised, or null for v1 peers.
     */
    fun helloOf(uuid: UUID): ClientHello? = players[uuid]

    /**
     * Remembers [hello] as the last capabilities told to [uuid]. `true` when they differ from what
     * that player was told before and so need sending, `false` for v1 peers.
     */
    fun recordServerHello(uuid: UUID, hello: ServerHello): Boolean =
        isV2(uuid) && sentHellos.put(uuid, hello) != hello

    /**
     * Snapshot of all currently remembered v2 peers and their advertised capabilities.
     */
    fun snapshot(): Map<UUID, ClientHello> = players.toMap()

    /**
     * Drops the per-player state on disconnect.
     */
    fun clear(uuid: UUID) {
        players.remove(uuid)
        sentHellos.remove(uuid)
    }
}
