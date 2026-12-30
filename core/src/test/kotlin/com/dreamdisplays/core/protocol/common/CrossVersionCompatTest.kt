@file:OptIn(ExperimentalSerializationApi::class)

package com.dreamdisplays.core.protocol.common

import com.dreamdisplays.api.playback.model.DisplayAccess
import com.dreamdisplays.core.protocol.PacketCodec
import com.dreamdisplays.core.protocol.common.packets.AdminDisplayDetailRequest
import com.dreamdisplays.core.protocol.common.packets.AdminDisplayList
import com.dreamdisplays.core.protocol.common.packets.AdminDisplaySummary
import com.dreamdisplays.core.protocol.common.packets.DisplayInfo
import com.dreamdisplays.core.protocol.common.packets.QueueRemove
import com.dreamdisplays.core.protocol.common.packets.QueueSkip
import com.dreamdisplays.core.protocol.common.packets.ServerHello
import com.dreamdisplays.core.protocol.common.packets.SyncUnlink
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoBuf
import kotlinx.serialization.protobuf.ProtoIntegerType
import kotlinx.serialization.protobuf.ProtoNumber
import kotlinx.serialization.protobuf.ProtoType
import java.util.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Mixed-version checks: a client built before the Advanced tab (Nova Display 1.0.0 as first
 * published, main b1636d6) must keep working on a server that sends the menu's queue and Sync
 * Group fields, and a server from that build must ignore the new menu packets.
 */
class CrossVersionCompatTest {
    private val id = UUID.fromString("01234567-89ab-cdef-0123-456789abcdef")
    private val owner = UUID.fromString("fedcba98-7654-3210-fedc-ba9876543210")
    private val proto = ProtoBuf { encodeDefaults = false }

    /** [DisplayInfo] exactly as the first published 1.0.0 build declared it (fields 1-28). */
    @Serializable
    data class LegacyDisplayInfo(
        @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
        @ProtoNumber(2) val ownerId: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
        @ProtoNumber(3) @ProtoType(ProtoIntegerType.SIGNED) val x: Int = 0,
        @ProtoNumber(4) @ProtoType(ProtoIntegerType.SIGNED) val y: Int = 0,
        @ProtoNumber(5) @ProtoType(ProtoIntegerType.SIGNED) val z: Int = 0,
        @ProtoNumber(6) val width: Int = 1,
        @ProtoNumber(7) val height: Int = 1,
        @ProtoNumber(8) val url: String = "",
        @ProtoNumber(9) val facing: Int = 0,
        @ProtoNumber(10) val isSync: Boolean = false,
        @ProtoNumber(11) val lang: String = "",
        @ProtoNumber(12) val isLocked: Boolean = true,
        @ProtoNumber(13) val mode: Int = 0,
        @ProtoNumber(14) val qualityCap: Int = 0,
        @ProtoNumber(15) val rotation: Int = 0,
        @ProtoNumber(16) val virtual: Boolean = false,
        @ProtoNumber(17) val forced: Boolean = false,
        @ProtoNumber(18) val scheduledStartEpochMillis: Long = 0,
        @ProtoNumber(19) val scheduledAction: Int = -1,
        @ProtoNumber(20) val access: Int = 2,
        @ProtoNumber(21) val inRegion: Boolean = false,
        @ProtoNumber(22) val viewerInRegion: Boolean = false,
        @ProtoNumber(23) val depth: Int = 1,
        @ProtoNumber(24) val conforming: Boolean = false,
        @ProtoNumber(25) val customData: Map<String, ByteArray> = emptyMap(),
        @ProtoNumber(26) val loop: Boolean = false,
        @ProtoNumber(27) val audioRange: Int = -1,
        @ProtoNumber(28) val powered: Boolean = true,
    )

    @Test
    fun olderClientReadsDisplayInfoWithMenuFields() {
        val current = DisplayInfo(
            id = id, ownerId = owner, x = -12, y = 64, z = 300, width = 4, height = 3,
            url = "https://youtu.be/abc", loop = true, audioRange = 48, powered = false,
            queue = ["https://youtu.be/one", "https://example.com/two.mp4"],
            linkedTo = owner, linkedName = "Screen2", menuControls = true,
        )
        val legacy = proto.decodeFromByteArray(LegacyDisplayInfo.serializer(), proto.encodeToByteArray(DisplayInfo.serializer(), current))

        assertEquals(id, legacy.id)
        assertEquals(owner, legacy.ownerId)
        assertEquals(-12, legacy.x)
        assertEquals(300, legacy.z)
        assertEquals(4, legacy.width)
        assertEquals("https://youtu.be/abc", legacy.url)
        assertEquals(true, legacy.loop)
        assertEquals(48, legacy.audioRange)
        assertEquals(false, legacy.powered)
    }

    @Test
    fun olderServerIgnoresMenuPackets() {
        // The registry an older server has: every packet type except the menu's and the Admin detail view's.
        val newTypes = setOf(
            PacketType.QUEUE_REMOVE, PacketType.QUEUE_SKIP, PacketType.SYNC_UNLINK,
            PacketType.ADMIN_DISPLAY_DETAIL_REQUEST, PacketType.ADMIN_DISPLAY_DETAIL,
        )
        val oldCodec = PacketCodec(PacketType.entries.filter { it !in newTypes }.toTypedArray(), proto)

        for (packet in listOf(QueueRemove(id, 1), QueueSkip(id), SyncUnlink(id), AdminDisplayDetailRequest(id))) {
            val envelope = proto.decodeFromByteArray(Envelope.serializer(), PacketRegistry.encode(packet))
            assertNull(oldCodec.kindOf(envelope.type), "${packet::class.simpleName} should be unknown to an older server")
        }
    }

    /** [AdminDisplayList] as 1.0.1 declared it, before the detail view. */
    @Serializable
    data class LegacyAdminDisplayList(@ProtoNumber(1) val displays: List<AdminDisplaySummary> = [])

    @Test
    fun adminListingWorksBothWaysAcrossTheDetailView() {
        val rows = listOf(AdminDisplaySummary(id = id, ownerId = owner, name = "Lobby"))

        val onOldClient = proto.decodeFromByteArray(
            LegacyAdminDisplayList.serializer(),
            proto.encodeToByteArray(AdminDisplayList.serializer(), AdminDisplayList(rows, hasDetails = true, hasLockout = true, lockout = true)),
        )
        assertEquals(rows, onOldClient.displays)

        // From an older server the client must read "no details here" and not wait for a reply.
        val fromOldServer = proto.decodeFromByteArray(
            AdminDisplayList.serializer(),
            proto.encodeToByteArray(LegacyAdminDisplayList.serializer(), LegacyAdminDisplayList(rows)),
        )
        assertEquals(rows, fromOldServer.displays)
        assertEquals(false, fromOldServer.hasDetails)
        assertEquals(false, fromOldServer.hasLockout)
    }

    /** [ServerHello] as 1.0.2-beta.2 and older declare it, before the lockout state. */
    @Serializable
    data class LegacyServerHello(
        @ProtoNumber(1) val protocolVersion: Int = 2,
        @ProtoNumber(2) val isPremium: Boolean = false,
        @ProtoNumber(3) val isAdmin: Boolean = false,
        @ProtoNumber(4) val isReportingEnabled: Boolean = false,
        @ProtoNumber(6) val maxDisplays: Int = -1,
        @ProtoNumber(7) val allowedFeatures: List<String> = [],
        @ProtoNumber(8) val defaultVolume: Float = -1f,
    )

    @Test
    fun olderClientReadsServerHelloWithLockout() {
        val legacy = proto.decodeFromByteArray(
            LegacyServerHello.serializer(),
            proto.encodeToByteArray(
                ServerHello.serializer(),
                ServerHello(isAdmin = true, maxDisplays = 25, allowedFeatures = ["pip"], defaultVolume = 0.25f, lockout = true),
            ),
        )
        assertEquals(true, legacy.isAdmin)
        assertEquals(25, legacy.maxDisplays)
        assertEquals(listOf("pip"), legacy.allowedFeatures)
        assertEquals(0.25f, legacy.defaultVolume)
    }

    /** "Off" and "this server doesn't say" must stay apart: the Admin screen uses its own listing for the second. */
    @Test
    fun olderServerLeavesTheLockoutUnknown() {
        val fromOldServer = proto.decodeFromByteArray(
            ServerHello.serializer(),
            proto.encodeToByteArray(LegacyServerHello.serializer(), LegacyServerHello(isAdmin = true)),
        )
        assertEquals(true, fromOldServer.isAdmin)
        assertNull(fromOldServer.lockout)
    }

    /**
     * [DisplayInfo] as 1.0.2-beta.2 declares its access fields. During the lockout it must read Server
     * Staff there, so that an older menu locks its controls too.
     */
    @Serializable
    data class LegacyAccessInfo(
        @ProtoNumber(8) val url: String = "",
        @ProtoNumber(12) val isLocked: Boolean = true,
        @ProtoNumber(20) val access: Int = 2,
        @ProtoNumber(32) val menuControls: Boolean = false,
    )

    @Test
    fun olderClientReadsTheAccessThatCountsNow() {
        val legacy = proto.decodeFromByteArray(
            LegacyAccessInfo.serializer(),
            proto.encodeToByteArray(
                DisplayInfo.serializer(),
                DisplayInfo(
                    url = "https://youtu.be/x", isLocked = true, access = DisplayAccess.STAFF.wire, menuControls = true,
                    savedAccess = DisplayAccess.EVERYONE.wire,
                ),
            ),
        )
        assertEquals(DisplayAccess.STAFF.wire, legacy.access)
        assertEquals(true, legacy.isLocked)
        assertEquals(true, legacy.menuControls)
    }

    @Test
    fun olderServerSendsNoSavedAccess() {
        val fromOldServer = proto.decodeFromByteArray(
            DisplayInfo.serializer(),
            proto.encodeToByteArray(LegacyAccessInfo.serializer(), LegacyAccessInfo(access = DisplayAccess.STAFF.wire)),
        )
        assertEquals(-1, fromOldServer.savedAccess)
    }
}
