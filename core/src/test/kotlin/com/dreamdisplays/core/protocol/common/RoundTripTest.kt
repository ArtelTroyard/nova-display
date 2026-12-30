@file:OptIn(ExperimentalSerializationApi::class)

package com.dreamdisplays.core.protocol.common

import com.dreamdisplays.api.playback.model.PlaybackAction
import com.dreamdisplays.api.playback.model.PlaybackMode
import com.dreamdisplays.api.playback.model.WatchPartyAction
import com.dreamdisplays.api.playback.model.WatchPartySessionState
import com.dreamdisplays.shared.protocol.PacketDirection
import com.dreamdisplays.core.protocol.common.packets.*
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.protobuf.ProtoBuf
import java.util.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RoundTripTest {
    private val id = UUID.fromString("01234567-89ab-cdef-0123-456789abcdef")
    private val owner = UUID.randomUUID()

    private fun roundTrip(packet: DreamPacket) {
        assertEquals(packet, PacketRegistry.decode(PacketRegistry.encode(packet)))
    }

    @Test
    fun clientHello() = roundTrip(
        ClientHello(
            modVersion = "1.8.0",
            supportsPopout = true,
            maxTextureSize = 8192,
            supportedCodecs = ["h264", "vp9", "av1"],
            supportsAudio = false,
            systemRamMb = 16 * 1024,
            maxJvmMemoryMb = 4 * 1024,
            dedicatedVramMb = 8 * 1024,
            warmDisplayLimit = 8,
        )
    )

    @Test
    fun serverHello() = roundTrip(
        ServerHello(
            isPremium = true,
            isAdmin = true,
            isReportingEnabled = true,
            maxDisplays = 25,
            allowedFeatures = ["popout", "pip"],
            defaultVolume = 0.25f,
        )
    )

    @Test
    fun serverHelloZeroDefaultVolume() = roundTrip(
        ServerHello(defaultVolume = 0f),
    )

    @Test
    fun serverHelloLockoutOnAndOff() {
        roundTrip(ServerHello(lockout = true))
        roundTrip(ServerHello(lockout = false))
    }

    @Test
    fun displayInfoWithNegativeCoordinatesAndUnicode() = roundTrip(
        DisplayInfo(
            id = id,
            ownerId = owner,
            x = -3012, y = -64, z = 29999871,
            width = 16, height = 9,
            url = "https://youtu.be/abc?x=привет 世界",
            facing = 3,
            isSync = true,
            lang = "ru",
            isLocked = false,
            mode = PlaybackMode.BROADCAST.wire,
            qualityCap = 360,
        )
    )

    @Test
    fun defaultsRoundTrip() {
        roundTrip(DisplayInfo())
        roundTrip(ClientHello())
        roundTrip(ServerHello())
    }

    @Test
    fun remainingPackets() {
        roundTrip(DisplayDelete(id))
        roundTrip(DisplaySync(id, isSync = true, isPaused = true, currentTimeMs = -1, durationMs = Long.MAX_VALUE))
        roundTrip(
            DisplaySync(
                id, isSync = true, isPaused = false, currentTimeMs = 12_345, durationMs = 600_000,
                serverTimeMs = 1_700_000_000_000, loop = true, mode = PlaybackMode.BROADCAST.wire,
            )
        )
        roundTrip(RequestSync(id))
        roundTrip(SetVideo(id, "https://example.com/v.mp4", "en"))
        roundTrip(SetLocked(id, locked = false))
        roundTrip(ReportDisplay(id))
        roundTrip(SetDisplaysEnabled(enabled = false))
        roundTrip(ClearCache([id, owner]))
        roundTrip(ClearCache([]))
    }

    @Test
    fun playbackModePackets() {
        roundTrip(PlaybackCommand(id, action = PlaybackAction.SEEK.wire, positionMs = 42_000))
        roundTrip(SetMode(id, mode = PlaybackMode.SYNCED.wire))
        roundTrip(WatchPartyStart(id, "https://youtu.be/abc", "en"))
        roundTrip(WatchPartyControl(id, action = WatchPartyAction.BEGIN.wire))
        roundTrip(
            WatchPartyState(
                id = id, sessionId = "s-1", state = WatchPartySessionState.COUNTDOWN.wire,
                hostId = owner, hostName = "Steve", url = "https://youtu.be/abc", lang = "en",
                readyCount = 3, nearbyCount = 5, countdownStartEpochMs = 1_700_000_003_000,
                positionMs = 0, serverTimeMs = 1_700_000_000_000, durationMs = 600_000, paused = true,
            )
        )
    }

    @Test
    fun menuQueueAndSyncGroupPackets() {
        roundTrip(QueueRemove(id, index = 2))
        roundTrip(QueueSkip(id))
        roundTrip(QueueClear(id))
        roundTrip(SyncUnlink(id))
        roundTrip(
            DisplayInfo(
                id = id, ownerId = owner, url = "https://youtu.be/abc",
                queue = ["https://youtu.be/one", "https://example.com/two.mp4"],
                linkedTo = owner, linkedName = "Screen2", menuControls = true,
            )
        )
    }

    @Test
    fun displayInfoFromAnOlderServerHidesMenuControls() {
        // An older server never writes fields 29-32: the client must read "no queue data, no link
        // data, controls hidden" rather than an empty-but-supported queue.
        val decoded = PacketRegistry.decode(PacketRegistry.encode(DisplayInfo(id = id, url = "https://youtu.be/abc")))
            as DisplayInfo
        assertEquals(false, decoded.menuControls)
        assertEquals(emptyList(), decoded.queue)
        assertEquals(ZERO_UUID, decoded.linkedTo)
    }

    @Test
    fun adminDetailPackets() {
        val summary = AdminDisplaySummary(id = id, ownerId = owner, ownerName = "Steve", world = "overworld", x = -4, name = "Lobby")
        roundTrip(AdminDisplayList([summary], hasDetails = true))
        roundTrip(AdminDisplayList([summary], hasLockout = true, lockout = true))
        roundTrip(AdminSetLockout(false))
        roundTrip(AdminSetLockout(true))
        roundTrip(AdminDisplayDetailRequest(id))
        roundTrip(
            AdminDisplayDetail(
                id = id, found = true, summary = summary, width = 16, height = 9, facing = 3, access = 0,
                audioRange = 48, positionMs = 12_345, durationMs = 600_000, paused = true,
                queue = ["https://youtu.be/one", "https://example.com/two.mp4"],
                hasSpeakers = true,
                speakers = [AdminSpeaker(0, -5, 64, 5, "Steve"), AdminSpeaker(1, 7, 64, 5)],
            )
        )
        roundTrip(AdminDisplayDetail(id))
    }

    @Test
    fun unknownTypeIdIsIgnored() {
        val proto = ProtoBuf { }
        val bytes = proto.encodeToByteArray(Envelope.serializer(), Envelope(9999, byteArrayOf(1, 2, 3)))
        assertNull(PacketRegistry.decode(bytes))
    }

    @Test
    fun unknownFieldIsSkipped() {
        val proto = ProtoBuf { }
        val payload = proto.encodeToByteArray(DisplaySync.serializer(), DisplaySync(id, isPaused = true))
        val extraField = byteArrayOf((15 shl 3 or 0).toByte(), 42) // field 15, varint 42
        val frame = proto.encodeToByteArray(Envelope.serializer(), Envelope(5, payload + extraField))
        assertEquals(DisplaySync(id, isPaused = true), PacketRegistry.decode(frame))
    }

    @Test
    fun directionsMatchRegistry() {
        assertEquals(PacketDirection.CLIENT_TO_SERVER, PacketRegistry.directionOf(ClientHello()))
        assertEquals(PacketDirection.SERVER_TO_CLIENT, PacketRegistry.directionOf(ServerHello()))
        assertEquals(PacketDirection.BIDIRECTIONAL, PacketRegistry.directionOf(DisplaySync()))
    }
}
