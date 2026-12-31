// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.core.server

import com.dreamdisplays.api.playback.model.DisplayAccess
import com.dreamdisplays.core.protocol.common.PacketType
import com.dreamdisplays.core.protocol.common.packets.*
import com.dreamdisplays.core.server.managers.ChangeLockout
import com.dreamdisplays.core.server.storage.ChangeLockoutStore
import com.dreamdisplays.shared.protocol.PacketDirection
import com.dreamdisplays.util.json.JsonFileStore
import java.nio.file.Files
import java.util.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ChangeLockoutTest {
    private val id: UUID = UUID.fromString("00000000-0000-0000-0000-000000000012")

    private val changes: List<DreamPacket> = listOf(
        DisplayDelete(id), SetVideo(id), SetLocked(id), SetLoop(id), SetPowered(id), SetAudioRange(id), SetMode(id),
        QueueAdd(id), QueueRemove(id), QueueSkip(id), QueueClear(id), SyncUnlink(id), WatchPartyStart(id),
        PlaybackCommand(id),
    )

    /** A running watch party's own controls, a player's own view, reports, and the Admin screen (staff-only already). */
    private val allowed = setOf(
        ClientHello::class, RequestSync::class, ReportDuration::class, ReportDisplay::class,
        WatchPartyControl::class, SetDisplaysEnabled::class, FullscreenAck::class, PipPin::class,
        AdminSetPowered::class, AdminSetLoop::class, AdminDeleteDisplay::class, AdminSetAllPowered::class,
        AdminDisplayDetailRequest::class, AdminSetLockout::class,
        // The server sends this one; it ignores it from a client.
        DisplaySync::class,
    )

    @Test
    fun `every change names its display`() {
        for (packet in changes) assertEquals(id, ChangeLockout.changedDisplay(packet), "$packet")
    }

    /** As with Server Staff access, the host of a running watch party keeps its controls. */
    @Test
    fun `a running watch party keeps its controls`() {
        assertEquals(null, ChangeLockout.changedDisplay(WatchPartyControl(id)))
    }

    @Test
    fun `every access level counts as staff only while the lockout is on`() {
        val dir = Files.createTempDirectory("lockout").toFile()
        try {
            ChangeLockout.init(ChangeLockoutStore(JsonFileStore(dir), "change-lockout.json"))
            for (access in DisplayAccess.entries) assertEquals(access, ChangeLockout.accessNow(access))
            ChangeLockout.set(true, "test")
            for (access in DisplayAccess.entries) assertEquals(DisplayAccess.STAFF, ChangeLockout.accessNow(access))
            ChangeLockout.set(false, "test")
            for (access in DisplayAccess.entries) assertEquals(access, ChangeLockout.accessNow(access))
        } finally {
            ChangeLockout.set(false, "test")
            dir.deleteRecursively()
        }
    }

    /** Fails when a new packet is added without deciding whether the lockout stops it. */
    @Test
    fun `every client packet is either a change or allowed`() {
        val known = changes.map { it::class }.toSet() + allowed
        val sent = PacketType.entries.filter { it.direction != PacketDirection.SERVER_TO_CLIENT }.map { it.packetClass }.toSet()
        assertEquals(sent, known)
    }

    @Test
    fun `state survives a restart`() {
        val dir = Files.createTempDirectory("lockout").toFile()
        try {
            val store = ChangeLockoutStore(JsonFileStore(dir), "change-lockout.json")
            ChangeLockout.init(store)
            assertFalse(ChangeLockout.enabled)
            ChangeLockout.set(true, "test")
            assertTrue(ChangeLockoutStore(JsonFileStore(dir), "change-lockout.json").load())
            ChangeLockout.set(false, "test")
            assertFalse(ChangeLockoutStore(JsonFileStore(dir), "change-lockout.json").load())
        } finally {
            dir.deleteRecursively()
        }
    }
}
