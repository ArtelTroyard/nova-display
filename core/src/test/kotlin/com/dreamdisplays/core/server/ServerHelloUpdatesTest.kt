// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.core.server

import com.dreamdisplays.core.protocol.common.packets.ClientHello
import com.dreamdisplays.core.protocol.common.packets.ServerHello
import com.dreamdisplays.core.server.utils.net.V2PlayerTracker
import java.util.*
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The server repeats its hello while someone is online, but only when it says something new. */
class ServerHelloUpdatesTest {
    private val player: UUID = UUID.fromString("00000000-0000-0000-0000-0000000000b3")

    @AfterTest
    fun forget() = V2PlayerTracker.clear(player)

    @Test
    fun `turning the lockout on or off is told once each time`() {
        V2PlayerTracker.markV2(player, ClientHello())
        assertTrue(V2PlayerTracker.recordServerHello(player, ServerHello(lockout = false)))
        assertFalse(V2PlayerTracker.recordServerHello(player, ServerHello(lockout = false)))
        assertTrue(V2PlayerTracker.recordServerHello(player, ServerHello(lockout = true)))
        assertFalse(V2PlayerTracker.recordServerHello(player, ServerHello(lockout = true)))
        assertTrue(V2PlayerTracker.recordServerHello(player, ServerHello(lockout = false)))
    }

    @Test
    fun `a player who joins again is told the current state`() {
        V2PlayerTracker.markV2(player, ClientHello())
        V2PlayerTracker.recordServerHello(player, ServerHello(lockout = true))
        V2PlayerTracker.clear(player)
        V2PlayerTracker.markV2(player, ClientHello())
        assertTrue(V2PlayerTracker.recordServerHello(player, ServerHello(lockout = true)))
    }
}
