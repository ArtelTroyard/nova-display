@file:OptIn(ExperimentalSerializationApi::class)

package com.dreamdisplays.core.protocol.common.packets

import com.dreamdisplays.api.playback.model.DisplayAccess
import com.dreamdisplays.core.protocol.common.UuidSerializer
import com.dreamdisplays.core.protocol.common.ZERO_UUID
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoIntegerType
import kotlinx.serialization.protobuf.ProtoNumber
import kotlinx.serialization.protobuf.ProtoType
import java.util.*

/**
 * Full description of a single display.
 */
@Serializable
data class DisplayInfo(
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
    /** The access level that counts right now: Server Staff on every display during the lockout. */
    @ProtoNumber(20) val access: Int = 2,
    @ProtoNumber(21) val inRegion: Boolean = false,
    @ProtoNumber(22) val viewerInRegion: Boolean = false,
    @ProtoNumber(23) val depth: Int = 1,
    @ProtoNumber(24) val conforming: Boolean = false,
    @ProtoNumber(25) val customData: Map<String, ByteArray> = emptyMap(),
    @ProtoNumber(26) val loop: Boolean = false,
    /** Max audible distance in blocks; `-1` means "use each viewer's own default". */
    @ProtoNumber(27) val audioRange: Int = -1,
    /** Whether the display is turned on; `false` means every viewer blanks its screen. */
    @ProtoNumber(28) val powered: Boolean = true,
    /**
     * URLs of the display's Queue, in play order (capped at [MAX_QUEUE_ENTRIES]). Only meaningful
     * when [menuControls] is set: older servers never send it.
     */
    @ProtoNumber(29) val queue: List<String> = [],
    /** The Sync Group partner's id, or [ZERO_UUID] when this display isn't linked. */
    @ProtoNumber(30) val linkedTo: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
    /** The Sync Group partner's name (or short id) for the menu; blank when unlinked. */
    @ProtoNumber(31) val linkedName: String = "",
    /**
     * Set by servers that send [queue] / [linkedTo] and accept [QueueRemove], [QueueSkip] and
     * [SyncUnlink]. The client hides the menu's queue and Sync Group controls when it is false, so
     * a newer client on an older server never sends packets that server can't handle.
     */
    @ProtoNumber(32) val menuControls: Boolean = false,
    /**
     * The display's own access level while the server-wide lockout overrides it in [access]; `-1`
     * when it doesn't, or from a server older than this field.
     */
    @ProtoNumber(33) val savedAccess: Int = -1,
) : DreamPacket {
    companion object {
        /** Most queue entries one [DisplayInfo] carries; the menu shows a count for the rest. */
        const val MAX_QUEUE_ENTRIES: Int = 64
    }
}

/**
 * Removes a display (server broadcast) or requests its deletion
 * (client action).
 */
@Serializable
data class DisplayDelete(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
) : DreamPacket

/**
 * Authoritative playback timeline for a display, pushed by server;
 * [currentTimeMs] is position anchor.
 */
@Serializable
data class DisplaySync(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
    @ProtoNumber(2) val isSync: Boolean = false,
    @ProtoNumber(3) val isPaused: Boolean = false,
    @ProtoNumber(4) val currentTimeMs: Long = 0,
    @ProtoNumber(5) val durationMs: Long = 0,
    @ProtoNumber(6) val serverTimeMs: Long = 0,
    @ProtoNumber(7) val loop: Boolean = false,
    @ProtoNumber(8) val mode: Int = 0,
) : DreamPacket

/**
 * Client asks the server for the authoritative playback state of a display.
 */
@Serializable
data class RequestSync(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
) : DreamPacket

/**
 * Client applies a new media URL / audio language to a display.
 */
@Serializable
data class SetVideo(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
    @ProtoNumber(2) val url: String = "",
    @ProtoNumber(3) val lang: String = "",
) : DreamPacket

/**
 * Client changes who may use a display it owns. [locked] is what pre-1.10
 * clients send and all this packet could once express; [access] carries
 * the full level and wins whenever it is present.
 */
@Serializable
data class SetLocked(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
    @ProtoNumber(2) val locked: Boolean = true,
    @ProtoNumber(3) val access: Int = -1,
) : DreamPacket

/**
 * Client changes whether a display replays its video from the start instead of stopping
 * at the end.
 */
@Serializable
data class SetLoop(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
    @ProtoNumber(2) val loop: Boolean = true,
) : DreamPacket

/**
 * Client turns a display on or off. While off, every client viewing it blanks its screen and
 * tears down its own local player; the authoritative timeline (for [SYNCED][com.dreamdisplays.api.playback.model.PlaybackMode.SYNCED]
 * / [BROADCAST][com.dreamdisplays.api.playback.model.PlaybackMode.BROADCAST] displays) keeps
 * ticking underneath, so turning the display back on never desyncs it.
 */
@Serializable
data class SetPowered(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
    @ProtoNumber(2) val powered: Boolean = true,
) : DreamPacket

/**
 * Sets the max distance in blocks this display's audio can be heard at. `-1` resets it to
 * "use each viewer's own default" -- it only ever narrows a viewer's own cap, never widens it.
 */
@Serializable
data class SetAudioRange(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
    @ProtoNumber(2) val range: Int = -1,
) : DreamPacket

/**
 * Client appends a video, or the videos of a YouTube playlist link, to a display's Queue instead of setting it as the one playing now --
 * e.g. picking a search result or pasting a link and choosing "Add to queue" over "Play now".
 * Subject to the same permission, URL policy and proximity checks as [SetVideo] (queueing is just
 * a deferred video change), plus the queue's own size cap; mirrors onto a linked Sync Group
 * sibling, same as `/display queue add`.
 */
@Serializable
data class QueueAdd(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
    @ProtoNumber(2) val url: String = "",
    @ProtoNumber(3) val lang: String = "",
) : DreamPacket

/**
 * Client removes the entry at 1-based [index] from a display's Queue, like
 * `/display queue <display> remove <index>`. Same permission and proximity checks as [QueueAdd];
 * mirrors onto a linked Sync Group sibling.
 */
@Serializable
data class QueueRemove(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
    @ProtoNumber(2) val index: Int = 0,
) : DreamPacket

/**
 * Client skips to the next queued video, like `/display queue <display> skip`. Same permission
 * and proximity checks as [QueueAdd].
 */
@Serializable
data class QueueSkip(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
) : DreamPacket

/**
 * Client empties a display's Queue, like `/display queue <display> clear`. Same permission and
 * proximity checks as [QueueAdd]; mirrors onto a linked Sync Group sibling. Only sent to servers
 * with `ServerFeature.QUEUE_CLEAR`.
 */
@Serializable
data class QueueClear(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
) : DreamPacket

/**
 * Client removes a display from its Sync Group, like `/display unlink <display>`. Both displays
 * become unlinked; nothing queued or playing is lost.
 */
@Serializable
data class SyncUnlink(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
) : DreamPacket

/**
 * The access level [SetLocked] asks for: its own [SetLocked.access] when
 * the sending client knows about levels, otherwise the level its
 * [SetLocked.locked] boolean maps onto.
 */
fun SetLocked.accessLevel(): DisplayAccess =
    if (access >= 0) DisplayAccess.fromWire(access) else DisplayAccess.fromLegacyLocked(locked)

/**
 * Client reports a display to the server's configured webhook.
 */
@Serializable
data class ReportDisplay(
    @ProtoNumber(1) val id: @Serializable(UuidSerializer::class) UUID = ZERO_UUID,
) : DreamPacket

/**
 * Display rendering toggle: bidirectional preference / admin control.
 */
@Serializable
data class SetDisplaysEnabled(
    @ProtoNumber(1) val enabled: Boolean = true,
) : DreamPacket

/**
 * Server asks admin's client to render / hide fullscreen-broadcast
 * radius preview.
 */
@Serializable
data class RadiusPreview(
    @ProtoNumber(1) val x: Double = 0.0,
    @ProtoNumber(2) val y: Double = 0.0,
    @ProtoNumber(3) val z: Double = 0.0,
    @ProtoNumber(4) val radius: Double = 0.0,
    @ProtoNumber(5) val show: Boolean = false,
    @ProtoNumber(6) val colorArgb: Int = 0,
) : DreamPacket
