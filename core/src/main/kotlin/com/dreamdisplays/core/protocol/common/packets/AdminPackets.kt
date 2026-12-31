// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
@file:OptIn(ExperimentalSerializationApi::class)

package com.dreamdisplays.core.protocol.common.packets

import com.dreamdisplays.core.protocol.common.UuidSerializer
import com.dreamdisplays.core.protocol.common.ZERO_UUID
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber
import java.util.*

/**
 * One row of the server-wide Admin screen (`/display admin`): a snapshot of a single display,
 * already formatted server-side (owner name resolved, world name resolved) so the client never
 * needs its own copy of that lookup logic.
 */
@Serializable
data class AdminDisplaySummary(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
    @ProtoNumber(2) val ownerId: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
    @ProtoNumber(3) val ownerName: String = "",
    @ProtoNumber(4) val world: String = "",
    @ProtoNumber(5) val x: Int = 0,
    @ProtoNumber(6) val y: Int = 0,
    @ProtoNumber(7) val z: Int = 0,
    @ProtoNumber(8) val url: String = "",
    @ProtoNumber(9) val powered: Boolean = true,
    @ProtoNumber(10) val loop: Boolean = false,
    @ProtoNumber(11) val locked: Boolean = true,
    // Whether this display is paired with another in a Sync Group (DisplayData.linkedTo != null) --
    // distinct from [modeLabel] already saying "SYNCED" for PlaybackMode.SYNCED, which is a
    // different concept (nearby-player playback sync, not a linked pair).
    @ProtoNumber(12) val linked: Boolean = false,
    @ProtoNumber(13) val modeLabel: String = "",
    // The name set with `/display name`; blank when it has none, or from a server older than this field.
    @ProtoNumber(14) val name: String = "",
    // The Sync Group partner's name (or short id); blank when unlinked or from an older server.
    @ProtoNumber(15) val linkedName: String = "",
)

/**
 * Server reply to `/display admin`: every display currently loaded on the server, for the
 * requesting operator's Admin screen.
 */
@Serializable
data class AdminDisplayList(
    @ProtoNumber(1) val displays: List<AdminDisplaySummary> = [],
    // Whether the server answers [AdminDisplayDetailRequest]; false from a server older than it.
    @ProtoNumber(2) val hasDetails: Boolean = false,
    // Whether the server answers [AdminSetLockout]; false from a server older than it.
    @ProtoNumber(3) val hasLockout: Boolean = false,
    // Whether the server-wide lockout is on.
    @ProtoNumber(4) val lockout: Boolean = false,
) : DreamPacket {
    companion object {
        /**
         * Most rows one [AdminDisplayList] may carry.
         *
         * Each summary runs a couple of hundred bytes once its two UUIDs and URL are counted, and
         * the whole listing travels as a single custom payload -- so an uncapped list on a server
         * with thousands of displays would build a payload near (or past) the packet-size ceiling
         * and drop the very admin who opened the screen. The cap keeps the screen usable on any
         * server size; the server tells the admin when it has truncated.
         */
        const val MAX_ROWS: Int = 500
    }
}

/**
 * Asks for the full state of one display, for the Admin screen's detail view (#102). The server
 * answers with an [AdminDisplayDetail] after checking the sender's admin permission.
 */
@Serializable
data class AdminDisplayDetailRequest(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
) : DreamPacket

/**
 * Reply to [AdminDisplayDetailRequest]: what the listing leaves out, so its rows stay small.
 */
@Serializable
data class AdminDisplayDetail(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
    // False when the display is gone; every other field is then empty.
    @ProtoNumber(2) val found: Boolean = false,
    @ProtoNumber(3) val summary: AdminDisplaySummary = AdminDisplaySummary(),
    @ProtoNumber(4) val width: Int = 0,
    @ProtoNumber(5) val height: Int = 0,
    // DisplayFacing's wire byte.
    @ProtoNumber(6) val facing: Int = 0,
    // DisplayAccess's wire value.
    @ProtoNumber(7) val access: Int = 2,
    // -1 is Auto: each viewer's own setting.
    @ProtoNumber(8) val audioRange: Int = -1,
    // -1 when the display has no shared clock (each viewer plays on their own).
    @ProtoNumber(9) val positionMs: Long = -1,
    // 0 when no viewer has reported the length yet.
    @ProtoNumber(10) val durationMs: Long = 0,
    @ProtoNumber(11) val paused: Boolean = false,
    // The waiting videos' links, next one first.
    @ProtoNumber(12) val queue: List<String> = [],
    // Whether the server has an add-on with speakers; false from a server older than this field.
    @ProtoNumber(13) val hasSpeakers: Boolean = false,
    @ProtoNumber(14) val speakers: List<AdminSpeaker> = [],
) : DreamPacket

/**
 * A speaker of the display in an [AdminDisplayDetail].
 */
@Serializable
data class AdminSpeaker(
    // 0 front left, 1 front right, 2 rear left, 3 rear right. Other numbers are free for more speakers later.
    @ProtoNumber(1) val place: Int = 0,
    // Its lowest block, in the display's world.
    @ProtoNumber(2) val x: Int = 0,
    @ProtoNumber(3) val y: Int = 0,
    @ProtoNumber(4) val z: Int = 0,
    // Who made it; blank when the server doesn't know the name.
    @ProtoNumber(5) val ownerName: String = "",
)

/**
 * Admin action: forces a specific display's `powered` state, bypassing the usual
 * physical-proximity check (the Admin screen manages displays server-wide, not just nearby ones).
 * The server re-checks the sender's admin permission regardless of how the packet was reached.
 */
@Serializable
data class AdminSetPowered(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
    @ProtoNumber(2) val powered: Boolean = true,
) : DreamPacket

/**
 * Admin action: forces a specific display's `loop` state, bypassing the usual
 * physical-proximity check.
 */
@Serializable
data class AdminSetLoop(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
    @ProtoNumber(2) val loop: Boolean = true,
) : DreamPacket

/**
 * Admin action: deletes a display outright, bypassing the usual physical-proximity check.
 */
@Serializable
data class AdminDeleteDisplay(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
) : DreamPacket

/**
 * Admin bulk action: the Admin screen's "Enable all" / "Disable all" button -- forces every
 * display currently loaded on the server to the given `powered` state in one go.
 */
@Serializable
data class AdminSetAllPowered(
    @ProtoNumber(1) val powered: Boolean = true,
) : DreamPacket

/**
 * Admin action: turns the server-wide lockout (#12) on or off. While it is on, every
 * display behaves as if its access were Server Staff; playback keeps running.
 */
@Serializable
data class AdminSetLockout(
    @ProtoNumber(1) val on: Boolean = true,
) : DreamPacket
