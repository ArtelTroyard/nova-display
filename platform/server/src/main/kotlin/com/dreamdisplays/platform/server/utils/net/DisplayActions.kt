package com.dreamdisplays.platform.server.utils.net

import com.dreamdisplays.core.protocol.common.packets.DreamPacket
import com.dreamdisplays.core.protocol.common.packets.PlaybackCommand
import com.dreamdisplays.core.server.managers.ChangeLockout
import com.dreamdisplays.platform.server.managers.OwnerNames
import com.dreamdisplays.core.server.utils.net.CustomMediaGate

import com.dreamdisplays.api.media.source.YouTubeUrls
import com.dreamdisplays.api.playback.model.AudioRange
import com.dreamdisplays.api.playback.model.DisplayAccess
import com.dreamdisplays.api.playback.model.PlaybackAction
import com.dreamdisplays.api.playback.model.PlaybackMode
import com.dreamdisplays.api.playback.model.QueueEntry
import com.dreamdisplays.core.protocol.common.packets.AdminDisplayDetail
import com.dreamdisplays.core.protocol.common.packets.AdminDisplayList
import com.dreamdisplays.core.protocol.common.packets.AdminDisplaySummary
import com.dreamdisplays.shared.playback.PlaybackPermissions
import com.dreamdisplays.api.playback.model.WatchPartyAction
import com.dreamdisplays.shared.policy.MediaUrlPolicy
import com.dreamdisplays.platform.server.PaperServer
import com.dreamdisplays.platform.server.api.ServerApiHost
import com.dreamdisplays.platform.server.datatypes.display.PaperDisplayData
import com.dreamdisplays.platform.server.datatypes.display.shortLabel
import com.dreamdisplays.core.server.managers.ActionThrottle
import com.dreamdisplays.core.server.playlist.PlaylistQueue
import com.dreamdisplays.core.server.playlist.YouTubePlaylist
import com.dreamdisplays.platform.server.managers.DisplayManager
import com.dreamdisplays.platform.server.managers.PlayerManager
import com.dreamdisplays.platform.server.meta.Scheduler
import com.dreamdisplays.platform.server.meta.Scheduler.runAsync
import com.dreamdisplays.platform.server.meta.Scheduler.runPlayer
import com.dreamdisplays.core.server.meta.VersionState
import com.dreamdisplays.platform.server.playback.PlaybackContexts
import com.dreamdisplays.platform.server.playback.FullscreenBroadcastManager
import com.dreamdisplays.platform.server.playback.TimelineManager
import com.dreamdisplays.platform.server.playback.WatchPartyManager
import com.dreamdisplays.platform.server.speakers.ServerSpeakers
import com.dreamdisplays.platform.server.utils.MessageUtil
import com.dreamdisplays.core.server.utils.ServerMessage
import com.dreamdisplays.platform.server.utils.sendTo
import com.dreamdisplays.core.server.utils.VersionUtil
import com.dreamdisplays.platform.server.utils.WorldGuardRegions
import com.dreamdisplays.util.ModVersion
import io.github.arnodoelinger.platformweaver.PaperOnly
import net.kyori.adventure.text.TextReplacementConfig
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.jspecify.annotations.NullMarked
import org.slf4j.LoggerFactory
import java.util.*

/**
 * Server-side actions triggered by client packets. The v2 [PaperV2Networking] dispatches here,
 * so permission checks and business logic exist exactly once.
 */
@PaperOnly
@NullMarked
object DisplayActions {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val setVideoThrottle = ActionThrottle()
    private val requestSyncThrottle = ActionThrottle()
    private val outdatedNoticeThrottle = ActionThrottle()
    private val playlistThrottle = ActionThrottle()

    private const val SET_VIDEO_COOLDOWN_MS = 250L
    private const val REQUEST_SYNC_COOLDOWN_MS = 250L
    private const val PLAYLIST_COOLDOWN_MS = 3_000L

    /**
     * Handles a client-requested deletion, enforcing owner-or-permission
     * check and physical proximity.
     */
    fun delete(player: Player, displayId: UUID) {
        val displayData = DisplayManager.getDisplayData(displayId)
            ?: return ServerMessage.NO_DISPLAY.sendTo(player)

        val isOwner = displayData.ownerId == player.uniqueId
        val canDelete = (isOwner && player.hasPermission(PaperServer.config.permissions.delete)) ||
                player.hasPermission(PaperServer.config.permissions.deleteOthers)
        if (!canDelete) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (displayData !is PaperDisplayData || !DisplayManager.isPlayerInRange(player, displayData)) {
            return ServerMessage.NO_DISPLAY.sendTo(player)
        }

        ServerApiHost.current?.askDelete(displayData, player.uniqueId)?.let { reason ->
            if (reason.isNotEmpty()) MessageUtil.sendColoredMessage(player, reason)
            return
        }

        DisplayManager.delete(displayId)
        ServerMessage.DISPLAY_DELETED.sendTo(player)
    }

    /**
     * Applies a client-supplied URL / language to a display, broadcastin
     * and resetting the timeline.
     */
    fun setVideo(player: Player, displayId: UUID, url: String, lang: String) {
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        if (!PlaybackPermissions.canSetVideo(context(displayData, player))) return
        if (!MediaUrlPolicy.isAllowed(url)) return
        YouTubeUrls.extractPlaylistId(url)?.let { playlistId ->
            if (DisplayManager.isPlayerInRange(player, displayData)) {
                addPlaylist(player, displayData, playlistId, lang, playNow = true)
            }
            return
        }
        // Custom links go through the server's own policy on top of the URL-shape check: a player
        // is told why the link was refused rather than watching the display silently not change.
        CustomMediaGate.refusalKey(
            url,
            PaperServer.config.settings.customMediaPolicy,
            player.hasPermission(PaperServer.config.permissions.custom),
            player.uniqueId,
        )?.let { return MessageUtil.sendMessage(player, it) }
        // Checked before the throttle below: an attacker who is never nearby must not be able to
        // burn the per-display cooldown window against the display's real, present owner.
        if (!DisplayManager.isPlayerInRange(player, displayData)) return
        if (refusedByPlaylist(player, displayData)) return
        if (!setVideoThrottle.tryAcquire(displayId, SET_VIDEO_COOLDOWN_MS)) return

        val sanitizedLang = MediaUrlPolicy.sanitizeLang(lang)
        ServerApiHost.current?.askSetUrl(displayData, url, sanitizedLang, player.uniqueId)?.let { reason ->
            if (reason.isNotEmpty()) MessageUtil.sendColoredMessage(player, reason)
            return
        }

        applyVideo(player, displayData, url, sanitizedLang)
    }

    /**
     * Puts [url] on [displayData], and on its linked sibling if [player] may set that one's video
     * too. Shared by the menu and `/display video` (#179); callers check [displayData] themselves.
     */
    fun applyVideo(player: Player, displayData: PaperDisplayData, url: String, lang: String) {
        changeVideo(displayData, url, lang)
        mirrorToSibling(
            player, displayData, "video",
            allowed = { PlaybackPermissions.canSetVideo(context(it, player)) },
        ) { sibling ->
            changeVideo(sibling, url, lang)
            false // changeVideo already saved and rebroadcast it
        }
    }

    private fun changeVideo(display: PaperDisplayData, url: String, lang: String) {
        display.url = url
        display.lang = lang
        runAsync { PaperServer.getInstance().storage.saveDisplay(display) }
        DisplayManager.broadcastUpdate(display)
        TimelineManager.onVideoChanged(display)
        ServerApiHost.current?.urlChanged(display)
    }

    /**
     * Whether [player] may change [displayData]'s queue. A linked pair shares one queue, so they must
     * be allowed to set the video of both displays.
     */
    fun canEditQueue(player: Player, displayData: PaperDisplayData): Boolean {
        val sibling = displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? PaperDisplayData }
        return listOfNotNull(displayData, sibling).all { PlaybackPermissions.canSetVideo(context(it, player)) }
    }

    /**
     * Appends a client-supplied URL / language to a display's Queue -- e.g. picking a search
     * result or pasting a link and choosing "Add to queue" over "Play now". Subject to the same
     * permission, URL policy, and proximity checks as [setVideo] (queueing is just a deferred
     * video change), plus the queue's own size cap. Mirrors onto a linked Sync Group sibling, same
     * as `/display queue add`.
     */
    fun queueAdd(player: Player, displayId: UUID, url: String, lang: String) {
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        if (!canEditQueue(player, displayData)) return
        if (!MediaUrlPolicy.isAllowed(url)) return
        YouTubeUrls.extractPlaylistId(url)?.let { playlistId ->
            if (DisplayManager.isPlayerInRange(player, displayData)) {
                addPlaylist(player, displayData, playlistId, lang, playNow = false)
            }
            return
        }
        CustomMediaGate.refusalKey(
            url,
            PaperServer.config.settings.customMediaPolicy,
            player.hasPermission(PaperServer.config.permissions.custom),
            player.uniqueId,
        )?.let { return MessageUtil.sendMessage(player, it) }
        if (!DisplayManager.isPlayerInRange(player, displayData)) return
        if (displayData.queue.size >= PaperServer.config.settings.maxQueueSize) {
            ServerMessage.DISPLAY_QUEUE_FULL.sendTo(player)
            return
        }

        val entry = QueueEntry(url, MediaUrlPolicy.sanitizeLang(lang))
        displayData.queue.add(entry)
        runAsync { PaperServer.getInstance().storage.saveDisplay(displayData) }
        ServerMessage.SETTED_QUEUE_ADD.sendTo(player, displayData.queue.size.toString())

        (displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? PaperDisplayData })?.let { sibling ->
            sibling.queue.add(entry)
            runAsync { PaperServer.getInstance().storage.saveDisplay(sibling) }
            DisplayManager.broadcastUpdate(sibling)
        }
        // Menus showing this display's queue list pick the new entry up from the rebroadcast.
        DisplayManager.broadcastUpdate(displayData)
    }

    /**
     * Whether a playlist in the queue of [displayData] or its linked sibling keeps other videos from
     * being played (#52). Tells [player] to clear the queue first.
     */
    fun refusedByPlaylist(player: Player, displayData: PaperDisplayData): Boolean {
        val sibling = displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? PaperDisplayData }
        if (listOfNotNull(displayData, sibling).none { PlaylistQueue.holdsPlaylist(it.queue) }) return false
        ServerMessage.PLAYLIST_ACTIVE.sendTo(player)
        return true
    }

    /**
     * Looks up the public YouTube playlist [playlistId] and puts its videos into the queue of
     * [displayData] and its linked sibling (#52). With [playNow], or on a display that has no video
     * yet, the first one starts right away. Shared by the menu, `/display video` and
     * `/display queue add`.
     *
     * The lookup runs off the server thread and everything is checked again after it, because the
     * display, its queue and the player's rights may have changed in the meantime.
     */
    fun addPlaylist(player: Player, displayData: PaperDisplayData, playlistId: String, lang: String, playNow: Boolean) {
        if (!mayAddPlaylist(player, displayData, playNow)) return
        if (!playlistThrottle.tryAcquire(player.uniqueId, PLAYLIST_COOLDOWN_MS)) {
            MessageUtil.sendMessage(player, "customMediaTooFast")
            return
        }
        ServerMessage.PLAYLIST_LOADING.sendTo(player)

        runAsync {
            val videoIds = runCatching { YouTubePlaylist.fetchVideoIds(playlistId) }
                .onFailure { logger.warn("Couldn't read YouTube playlist $playlistId.", it) }
                .getOrNull()
            runPlayer(player) {
                when {
                    videoIds == null -> ServerMessage.PLAYLIST_FAILED.sendTo(player)
                    videoIds.isEmpty() -> ServerMessage.PLAYLIST_UNAVAILABLE.sendTo(player)
                    DisplayManager.getDisplayData(displayData.id) !== displayData -> ServerMessage.NO_DISPLAY.sendTo(player)
                    refusedByLockout(player) || !mayAddPlaylist(player, displayData, playNow) -> {}
                    else -> queuePlaylist(player, displayData, playlistId, videoIds, lang, playNow)
                }
            }
        }
    }

    private fun mayAddPlaylist(player: Player, displayData: PaperDisplayData, playNow: Boolean): Boolean {
        val refusal = when {
            !canEditQueue(player, displayData) -> ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION
            playNow && displayData.queue.isNotEmpty() -> ServerMessage.PLAYLIST_QUEUE_NOT_EMPTY
            !playNow && displayData.queue.size >= PaperServer.config.settings.maxQueueSize -> ServerMessage.DISPLAY_QUEUE_FULL
            else -> return true
        }
        refusal.sendTo(player)
        return false
    }

    private fun queuePlaylist(
        player: Player, displayData: PaperDisplayData, playlistId: String, videoIds: List<String>, lang: String,
        playNow: Boolean,
    ) {
        val startNow = playNow || (displayData.url.isBlank() && displayData.queue.isEmpty())
        val plan = PlaylistQueue.plan(
            playlistId, videoIds, MediaUrlPolicy.sanitizeLang(lang), startNow,
            displayData.queue.size, PaperServer.config.settings.maxQueueSize,
        ) ?: return ServerMessage.DISPLAY_QUEUE_FULL.sendTo(player)

        plan.playNow?.let { first ->
            ServerApiHost.current?.askSetUrl(displayData, first.url, first.lang, player.uniqueId)?.let { reason ->
                if (reason.isNotEmpty()) MessageUtil.sendColoredMessage(player, reason)
                return
            }
        }

        val sibling = displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? PaperDisplayData }
        for (display in listOfNotNull(displayData, sibling)) display.queue.addAll(plan.queued)
        val first = plan.playNow
        if (first != null) {
            // Saves and sends both displays, queue included.
            applyVideo(player, displayData, first.url, first.lang)
            ServerMessage.PLAYLIST_STARTED.sendTo(player, plan.queued.size.toString())
        } else {
            for (display in listOfNotNull(displayData, sibling)) {
                runAsync { PaperServer.getInstance().storage.saveDisplay(display) }
                DisplayManager.broadcastUpdate(display)
            }
            ServerMessage.PLAYLIST_ADDED.sendTo(player, plan.size.toString(), displayData.queue.size.toString())
        }
        if (plan.cut) ServerMessage.PLAYLIST_CUT.sendTo(player, plan.size.toString())
        if (displayData.loop && displayData.queue.isNotEmpty()) ServerMessage.DISPLAY_QUEUE_LOOP_ON.sendTo(player)
    }

    /**
     * Empties the queue from the menu, like `/display queue clear`. Same permission and proximity
     * checks as [queueAdd].
     */
    fun queueClear(player: Player, displayId: UUID) {
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        if (!canEditQueue(player, displayData)) return
        if (!DisplayManager.isPlayerInRange(player, displayData)) return
        clearQueue(player, displayData)
    }

    /**
     * Empties the queue of [displayData] and its linked sibling. Shared by the menu and
     * `/display queue clear`; callers check the permission themselves.
     */
    fun clearQueue(player: Player, displayData: PaperDisplayData) {
        val sibling = displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? PaperDisplayData }
        for (display in listOfNotNull(displayData, sibling)) {
            display.queue.clear()
            runAsync { PaperServer.getInstance().storage.saveDisplay(display) }
            DisplayManager.broadcastUpdate(display)
        }
        ServerMessage.SETTED_QUEUE_CLEAR.sendTo(player)
    }

    /**
     * Removes the queue entry at 1-based [index] from the menu, like `/display queue remove`.
     * Same permission and proximity checks as [queueAdd]; mirrors onto a linked sibling.
     */
    fun queueRemove(player: Player, displayId: UUID, index: Int) {
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        if (!canEditQueue(player, displayData)) return
        if (!DisplayManager.isPlayerInRange(player, displayData)) return
        if (index < 1 || index > displayData.queue.size) {
            ServerMessage.DISPLAY_QUEUE_INDEX.sendTo(player)
            return
        }

        displayData.queue.removeAt(index - 1)
        runAsync { PaperServer.getInstance().storage.saveDisplay(displayData) }
        ServerMessage.SETTED_QUEUE_REMOVE.sendTo(player)
        (displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? PaperDisplayData })?.let { sibling ->
            if (index - 1 < sibling.queue.size) sibling.queue.removeAt(index - 1)
            runAsync { PaperServer.getInstance().storage.saveDisplay(sibling) }
            DisplayManager.broadcastUpdate(sibling)
        }
        DisplayManager.broadcastUpdate(displayData)
    }

    /**
     * Plays the next queued video now, like `/display queue skip`. [TimelineManager.skipQueue]
     * keeps a linked sibling in step and rebroadcasts both displays.
     */
    fun queueSkip(player: Player, displayId: UUID) {
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        if (!canEditQueue(player, displayData)) return
        if (!DisplayManager.isPlayerInRange(player, displayData)) return
        if (!TimelineManager.skipQueue(displayData)) {
            ServerMessage.DISPLAY_QUEUE_EMPTY.sendTo(player)
            return
        }
        ServerMessage.SETTED_QUEUE_SKIP.sendTo(player)
    }

    /**
     * Sets who may use a display owned by [player] and rebroadcasts.
     */
    fun setAccess(player: Player, displayId: UUID, access: DisplayAccess) {
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        if (!player.hasPermission(PaperServer.config.permissions.lock)) return
        if (!PlaybackPermissions.canToggleLock(lockContext(displayData, player))) return
        if (!DisplayManager.isPlayerInRange(player, displayData)) return

        displayData.access = access

        runAsync { PaperServer.getInstance().storage.saveDisplay(displayData) }
        DisplayManager.broadcastUpdate(displayData)
    }

    /**
     * Sets whether a display owned by [player] replays from the start instead of stopping
     * at the end, persists it, and rebroadcasts.
     */
    fun setLoop(player: Player, displayId: UUID, loop: Boolean) {
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        if (!player.hasPermission(PaperServer.config.permissions.lock)) return
        if (!PlaybackPermissions.canToggleLoop(lockContext(displayData, player))) return
        if (!DisplayManager.isPlayerInRange(player, displayData)) return

        applyLoop(player, displayData, loop)
    }

    /**
     * Sets loop on [displayData], and on its linked sibling if [player] may change that one too.
     * Shared by the menu and `/display loop` (#179); callers check [displayData] themselves.
     */
    fun applyLoop(player: Player, displayData: PaperDisplayData, loop: Boolean) {
        displayData.loop = loop

        runAsync { PaperServer.getInstance().storage.saveDisplay(displayData) }
        TimelineManager.onLoopChanged(displayData)
        DisplayManager.broadcastUpdate(displayData)
        mirrorToSibling(
            player, displayData, "loop",
            allowed = { PlaybackPermissions.canToggleLoop(lockContext(it, player)) },
        ) { sibling ->
            if (sibling.loop == loop) return@mirrorToSibling false
            sibling.loop = loop
            TimelineManager.onLoopChanged(sibling)
            true
        }
    }

    /**
     * Turns a display owned by [player] on or off, persists it, and rebroadcasts. The
     * authoritative timeline (if any) is left untouched -- only the `powered` flag changes -- so
     * clients independently stop/resume rendering without the shared clock ever being paused.
     */
    fun setPowered(player: Player, displayId: UUID, powered: Boolean) {
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        if (!player.hasPermission(PaperServer.config.permissions.lock)) return
        if (!PlaybackPermissions.canTogglePower(lockContext(displayData, player))) return
        if (!DisplayManager.isPlayerInRange(player, displayData)) return

        displayData.powered = powered

        runAsync { PaperServer.getInstance().storage.saveDisplay(displayData) }
        DisplayManager.broadcastUpdate(displayData)
        mirrorPowerToSibling(player, displayData, powered)
    }

    /**
     * Sync Groups: turns a linked sibling on or off along with [displayData], if [player] may
     * toggle the sibling's power too. Shared by the menu toggle and `/display power`.
     */
    fun mirrorPowerToSibling(player: Player, displayData: PaperDisplayData, powered: Boolean) {
        mirrorToSibling(
            player, displayData, "power",
            allowed = { PlaybackPermissions.canTogglePower(lockContext(it, player)) },
        ) { sibling ->
            if (sibling.powered == powered) return@mirrorToSibling false
            sibling.powered = powered
            true
        }
    }

    /**
     * Sync Groups (#149): applies a setting change to [displayData]'s linked sibling too, so a
     * linked pair behaves as one display (each keeps its own name). [allowed] is the same
     * permission check the player passed on [displayData]; when the sibling refuses it, the skip
     * is logged instead of happening silently. [apply] returns `false` when nothing changed.
     */
    private fun mirrorToSibling(
        player: Player,
        displayData: PaperDisplayData,
        setting: String,
        allowed: (PaperDisplayData) -> Boolean,
        apply: (PaperDisplayData) -> Boolean,
    ) {
        val sibling = displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? PaperDisplayData } ?: return
        if (!allowed(sibling)) {
            logger.info(
                "Sync Group: ${player.name} changed $setting on display ${displayData.id}, " +
                        "but may not change its linked display ${sibling.id}; left it as is."
            )
            return
        }
        if (!apply(sibling)) return
        runAsync { PaperServer.getInstance().storage.saveDisplay(sibling) }
        DisplayManager.broadcastUpdate(sibling)
    }

    /**
     * Sets the max distance in blocks a display owned by [player] can be heard at. `range` of
     * `null` resets it to "use each viewer's own default". Only ever narrows what a viewer's own
     * client already allows; never widens it.
     */
    fun setAudioRange(player: Player, displayId: UUID, range: Int?) {
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        if (!mayChangeAudioRange(player, displayData)) return
        if (!DisplayManager.isPlayerInRange(player, displayData)) return

        applyAudioRange(player, displayData, range)
    }

    /**
     * Whether [player] may change how far the sound of [displayData] goes.
     */
    fun mayChangeAudioRange(player: Player, displayData: PaperDisplayData): Boolean =
        player.hasPermission(PaperServer.config.permissions.lock) &&
                PlaybackPermissions.canChangeAudioRange(lockContext(displayData, player))

    /**
     * Sets the audio range on [displayData], and on its linked sibling if [player] may change that
     * one too. Shared by the menu and `/display audiorange` (#179); callers check [displayData]
     * themselves.
     */
    fun applyAudioRange(player: Player, displayData: PaperDisplayData, range: Int?) {
        val clamped = AudioRange.clamp(range)
        displayData.audioRange = clamped

        runAsync { PaperServer.getInstance().storage.saveDisplay(displayData) }
        DisplayManager.broadcastUpdate(displayData)
        mirrorToSibling(
            player, displayData, "audio range",
            allowed = { PlaybackPermissions.canChangeAudioRange(lockContext(it, player)) },
        ) { sibling ->
            if (sibling.audioRange == clamped) return@mirrorToSibling false
            sibling.audioRange = clamped
            true
        }
    }

    /**
     * Gathers every display currently loaded on the server into one summary list for the
     * requesting admin's `/display admin` screen. Requires [PaperServer.config.permissions.deleteOthers];
     * returns an empty list for anyone else (the packet handler never trusts the client either way).
     */
    fun adminListDisplays(player: Player): List<AdminDisplaySummary> {
        if (!isAdmin(player)) return []
        val ownerNameCache = mutableMapOf<UUID, String?>()
        val all = DisplayManager.getDisplays().filterIsInstance<PaperDisplayData>()
        if (all.size > AdminDisplayList.MAX_ROWS) {
            ServerMessage.DISPLAY_ADMIN_LIST_TRUNCATED
                .sendTo(player, AdminDisplayList.MAX_ROWS.toString(), all.size.toString())
        }
        return all
            .sortedWith(
                compareBy(
                    { it.pos1.world?.name ?: "" },
                    { it.pos1.blockX },
                    { it.pos1.blockY },
                    { it.pos1.blockZ },
                    // UUID is Comparable, so compare it directly -- toString() here allocated a
                    // 36-char string per comparison, which on a large server is tens of thousands
                    // of throwaway strings every time the screen opens or refreshes.
                    { it.id },
                )
            )
            .take(AdminDisplayList.MAX_ROWS)
            .map { d -> summaryOf(d, ownerNameCache.getOrPut(d.ownerId) { ownerNameOf(d.ownerId) } ?: "") }
    }

    private fun ownerNameOf(ownerId: UUID): String? =
        Bukkit.getOfflinePlayer(ownerId).name ?: OwnerNames.stored(ownerId)

    private fun summaryOf(d: PaperDisplayData, ownerName: String): AdminDisplaySummary =
        AdminDisplaySummary(
            id = d.id,
            ownerId = d.ownerId,
            ownerName = ownerName,
            world = d.pos1.world?.name ?: "",
            x = d.pos1.blockX, y = d.pos1.blockY, z = d.pos1.blockZ,
            url = d.url,
            powered = d.powered,
            loop = d.loop,
            locked = d.isLocked,
            linked = d.linkedTo != null,
            modeLabel = d.mode.name,
            name = d.name.orEmpty(),
            linkedName = d.linkedTo?.let { DisplayManager.getDisplayData(it)?.shortLabel }.orEmpty(),
        )

    /**
     * Answers the Admin screen's detail view. Admins only, checked on every request.
     */
    fun sendAdminDetail(player: Player, displayId: UUID) {
        if (!isAdmin(player)) return
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData
        val detail = displayData?.let { adminDetailOf(it, summaryOf(it, ownerNameOf(it.ownerId).orEmpty()), ::ownerNameOf) }
            ?: AdminDisplayDetail(displayId)
        PacketUtil.sendAdminDisplayDetail(player, detail)
    }

    /**
     * Sends [player]'s `/display admin` screen the current server-wide display listing.
     */
    fun sendAdminList(player: Player) {
        // First, so the screen the listing opens doesn't start with the lockout state from before.
        PaperV2Networking.sendServerHelloIfChanged(player)
        PacketUtil.sendAdminDisplayList(player, adminListDisplays(player))
    }

    /**
     * Admin action: forces a specific display's `powered` state, bypassing the usual physical
     * proximity check -- the Admin screen manages displays server-wide, not just nearby ones.
     * Re-checks [isAdmin] itself regardless of how the packet reached here.
     */
    fun adminSetPowered(player: Player, displayId: UUID, powered: Boolean) {
        if (!isAdmin(player)) return
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return

        displayData.powered = powered
        runAsync { PaperServer.getInstance().storage.saveDisplay(displayData) }
        DisplayManager.broadcastUpdate(displayData)
        mirrorToSibling(player, displayData, "power", allowed = { true }) { sibling ->
            if (sibling.powered == powered) return@mirrorToSibling false
            sibling.powered = powered
            true
        }
    }

    /**
     * Admin action: forces a specific display's `loop` state, bypassing the usual physical
     * proximity check.
     */
    fun adminSetLoop(player: Player, displayId: UUID, loop: Boolean) {
        if (!isAdmin(player)) return
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return

        displayData.loop = loop
        runAsync { PaperServer.getInstance().storage.saveDisplay(displayData) }
        TimelineManager.onLoopChanged(displayData)
        DisplayManager.broadcastUpdate(displayData)
        mirrorToSibling(player, displayData, "loop", allowed = { true }) { sibling ->
            if (sibling.loop == loop) return@mirrorToSibling false
            sibling.loop = loop
            TimelineManager.onLoopChanged(sibling)
            true
        }
    }

    /**
     * Admin action: deletes a display outright, bypassing the usual physical proximity check.
     */
    fun adminDelete(player: Player, displayId: UUID) {
        if (!isAdmin(player)) return
        val displayData = DisplayManager.getDisplayData(displayId) ?: return

        ServerApiHost.current?.askDelete(displayData, player.uniqueId)?.let { reason ->
            if (reason.isNotEmpty()) MessageUtil.sendColoredMessage(player, reason)
            return
        }
        DisplayManager.delete(displayId)
    }

    /**
     * Admin bulk action: the Admin screen's "Enable all" / "Disable all" button -- forces every
     * display currently loaded on the server to [powered] in one go.
     */
    fun adminSetAllPowered(player: Player, powered: Boolean) {
        if (!isAdmin(player)) return
        val affected = DisplayManager.getDisplays()
            .filterIsInstance<PaperDisplayData>()
            .filter { it.powered != powered }
        if (affected.isEmpty()) return

        affected.forEach { it.powered = powered }

        // One async task for the whole sweep, not one per display: a per-display task opens a
        // separate transaction each and, on a server with thousands of displays, floods the
        // connection pool and burns a scheduler thread per display from one button press.
        // Sequential saves also give deterministic ordering, so a fast off-then-on toggle cannot
        // persist out of order.
        runAsync {
            val storage = PaperServer.getInstance().storage
            affected.forEach { storage.saveDisplay(it) }
        }

        affected.forEach { DisplayManager.broadcastUpdate(it) }
    }

    /**
     * [refusedByLockout] without telling the player.
     */
    fun isLockedOut(player: Player): Boolean = ChangeLockout.enabled && !isAdmin(player)

    /**
     * Whether the server-wide lockout (#12) stops [player] from changing or controlling displays right
     * now. Tells them so. Staff are never stopped.
     */
    fun refusedByLockout(player: Player): Boolean {
        if (!isLockedOut(player)) return false
        ServerMessage.DISPLAY_CHANGES_LOCKED.sendTo(player)
        return true
    }

    /**
     * [refusedByLockout] for a menu action. The display is sent again when it is refused, because
     * the menu already shows the player's change; after play, pause or seek its real position is too.
     */
    fun refusedByLockout(player: Player, packet: DreamPacket): Boolean {
        val displayId = ChangeLockout.changedDisplay(packet) ?: return false
        if (!refusedByLockout(player)) return false
        (DisplayManager.getDisplayData(displayId) as? PaperDisplayData)
            ?.takeIf { DisplayManager.isPlayerInRange(player, it) }
            ?.let { DisplayManager.sendUpdate(it, [player]) }
        if (packet is PlaybackCommand) requestSync(player, displayId)
        return true
    }

    /**
     * Admin action: turns the server-wide lockout on or off.
     */
    fun adminSetLockout(player: Player, on: Boolean) {
        if (!isAdmin(player)) return
        ChangeLockout.set(on, player.name)
    }

    /**
     * Switches a display's persistent base mode and re-anchors its clock.
     */
    fun setMode(player: Player, displayId: UUID, mode: PlaybackMode, positionMs: Long) {
        if (!PlaybackMode.isBaseMode(mode)) return
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        if (!PlaybackPermissions.canSetMode(context(displayData, player))) return

        // Check mode-specific permissions
        if (!canAccessMode(player, mode)) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!DisplayManager.isPlayerInRange(player, displayData)) return

        displayData.mode = mode
        runAsync { PaperServer.getInstance().storage.saveDisplay(displayData) }
        DisplayManager.broadcastUpdate(displayData)
        TimelineManager.onModeChanged(displayData, positionMs)
        mirrorModeToSibling(player, displayData)
    }

    /**
     * Sync Groups (#149): gives a linked sibling [displayData]'s playback mode. A pair with two
     * different modes looked linked but wasn't: a `BROADCAST` sibling ignores play / pause / seek.
     */
    private fun mirrorModeToSibling(player: Player, displayData: PaperDisplayData) {
        val sibling = displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? PaperDisplayData } ?: return
        val mode = displayData.mode
        if (sibling.mode == mode) return
        mirrorToSibling(
            player, displayData, "playback mode",
            allowed = { PlaybackPermissions.canSetMode(context(it, player)) && canAccessMode(player, mode) },
        ) {
            it.mode = mode
            true
        }
        if (sibling.mode != mode) return
        TimelineManager.onModeChanged(sibling)
        TimelineManager.alignLinked(displayData, sibling)
    }

    /**
     * Finishes linking [first] and [second] (their [PaperDisplayData.linkedTo] already set): switches
     * both to `SYNCED`, the mode a Sync Group needs for play / pause / seek to reach both sides,
     * saves and rebroadcasts them, and starts them from the same point (#48, #149). The modes are
     * left alone when [player] may not use `SYNCED`. Shared by the menu and `/display link`.
     */
    fun startSyncGroup(player: Player, first: PaperDisplayData, second: PaperDisplayData) {
        val pair = listOf(first, second)
        val switched = if (canAccessMode(player, PlaybackMode.SYNCED)) pair.filter { it.mode != PlaybackMode.SYNCED } else emptyList()
        switched.forEach { it.mode = PlaybackMode.SYNCED }
        pair.forEach { display ->
            runAsync { PaperServer.getInstance().storage.saveDisplay(display) }
            DisplayManager.broadcastUpdate(display)
        }
        TimelineManager.startSyncGroup(first, second, switched)
    }

    /**
     * Applies a playback intent (play / pause / seek / restart) to a synced display's server clock.
     */
    fun playbackCommand(player: Player, displayId: UUID, action: PlaybackAction, positionMs: Long) {
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        if (!TimelineManager.onCommand(displayData, player.uniqueId, action, positionMs)) {
            // The client already moved its own picture; when the player may not control this display
            // (any more), send the real position back at once (#197).
            if (!PlaybackPermissions.canPlayPause(context(displayData, player))) requestSync(player, displayId)
            return
        }

        echoToSibling(player, displayData, action, positionMs)
    }

    /**
     * `/display play` and `/display pause`: plays or pauses [displayData], and its linked sibling with
     * it. Returns false when [player] may not, or when its mode has no play / pause (`BROADCAST`).
     */
    fun setPaused(player: Player, displayData: PaperDisplayData, paused: Boolean): Boolean {
        val sibling = displayData.linkedTo?.let { DisplayManager.getDisplayData(it) }
        if (TimelineManager.toggleLocal(displayData, player.uniqueId, paused)) {
            sibling?.let { TimelineManager.toggleLocal(it, player.uniqueId, paused) }
            return true
        }
        val action = if (paused) PlaybackAction.PAUSE else PlaybackAction.PLAY
        if (!TimelineManager.onCommand(displayData, player.uniqueId, action, 0, syncGroupEcho = true)) return false
        echoToSibling(player, displayData, action, 0)
        return true
    }

    /** Repeats a playback intent already applied to [displayData] on its linked sibling, if any. */
    private fun echoToSibling(player: Player, displayData: PaperDisplayData, action: PlaybackAction, positionMs: Long) {
        // Pairs linked before 1.0.1 may still have two different modes; put them right first.
        mirrorModeToSibling(player, displayData)
        // Sync Groups: echo the applied intent to a linked sibling. onCommand still no-ops for a
        // sibling that isn't in SYNCED mode or that the player may not control.
        (displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? PaperDisplayData })?.let { sibling ->
            if (TimelineManager.onCommand(sibling, player.uniqueId, action, positionMs, syncGroupEcho = true)) {
                // Same action on both clocks keeps an existing offset; copy the clock instead (#48).
                TimelineManager.alignLinked(displayData, sibling)
            }
        }
    }

    /**
     * Links [displayId] and [otherId] into a Sync Group: from now on, a video change or playback
     * command (play / pause / seek / restart) applied to either echoes onto the other. The pair
     * also shares one playback mode, see [startSyncGroup].
     * Requires [player] to be allowed to lock *both* displays, requires the two displays to be
     * physically adjacent (see [DisplayManager.areAdjacent]), requires neither is already linked to
     * something else, and -- unless [player] is staff -- counts against their
     * [com.dreamdisplays.core.server.config.ServerConfigModel.SettingsSection.maxLinksPerPlayer] cap.
     */
    fun link(player: Player, displayId: UUID, otherId: UUID) {
        if (displayId == otherId) return
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        val otherData = DisplayManager.getDisplayData(otherId) as? PaperDisplayData ?: return
        if (!player.hasPermission(PaperServer.config.permissions.lock)) return
        if (!PlaybackPermissions.canLink(lockContext(displayData, player))) return
        if (!PlaybackPermissions.canLink(lockContext(otherData, player))) return
        if (!DisplayManager.isPlayerInRange(player, displayData)) return
        if (displayData.linkedTo != null || otherData.linkedTo != null) {
            // Say so rather than failing silently: a display left pointing at a deleted sibling
            // used to look identical to "nothing happened", with no hint that /display unlink is
            // the way out. The chat-command path has always reported this.
            ServerMessage.DISPLAY_ALREADY_LINKED.sendTo(player)
            return
        }
        if (!DisplayManager.areAdjacent(displayData, otherData)) {
            ServerMessage.DISPLAY_NOT_ADJACENT.sendTo(player)
            return
        }
        if (!isAdmin(player) &&
            DisplayManager.syncGroupCountFor(player.uniqueId) >= PaperServer.config.settings.maxLinksPerPlayer
        ) {
            ServerMessage.DISPLAY_LINK_LIMIT.sendTo(player)
            return
        }
        if (refuseLinkWithSpeakers(player, displayData, otherData)) return

        displayData.linkedTo = otherData.id
        otherData.linkedTo = displayData.id
        startSyncGroup(player, displayData, otherData)
    }

    /**
     * Whether [a] and [b] can't be linked because one has speakers: linked displays each play their own sound,
     * and more places for it would make a drift between the two worse. Tells [player] which display it is, with
     * a button that removes its speakers.
     */
    fun refuseLinkWithSpeakers(player: Player, a: PaperDisplayData, b: PaperDisplayData): Boolean {
        val speakers = ServerSpeakers.current ?: return false
        val blocking = listOf(a, b).filter { speakers.ofDisplay(it.id).isNotEmpty() }
        for (display in blocking) {
            ServerMessage.DISPLAY_LINK_SPEAKERS.sendTo(player, display.shortLabel)
            speakers.removeCommand(display.id)?.let { MessageUtil.sendCommandButton(player, ServerMessage.DISPLAY_LINK_SPEAKERS_REMOVE, it) }
        }
        return blocking.isNotEmpty()
    }

    /**
     * Unlinks [displayId] from its Sync Group sibling, if any, and clears the sibling's own
     * [com.dreamdisplays.platform.server.datatypes.display.DisplayData.linkedTo] too, since a link
     * is always mutual.
     */
    fun unlink(player: Player, displayId: UUID) {
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        if (!player.hasPermission(PaperServer.config.permissions.lock)) return
        if (!PlaybackPermissions.canLink(lockContext(displayData, player))) return
        if (!DisplayManager.isPlayerInRange(player, displayData)) return
        val siblingId = displayData.linkedTo ?: return ServerMessage.DISPLAY_NOT_LINKED.sendTo(player)

        displayData.linkedTo = null
        runAsync { PaperServer.getInstance().storage.saveDisplay(displayData) }
        DisplayManager.broadcastUpdate(displayData)

        (DisplayManager.getDisplayData(siblingId) as? PaperDisplayData)?.let { sibling ->
            sibling.linkedTo = null
            runAsync { PaperServer.getInstance().storage.saveDisplay(sibling) }
            DisplayManager.broadcastUpdate(sibling)
        }
        ServerMessage.SETTED_UNLINK.sendTo(player)
    }

    /**
     * Starts a watch-party session with [player] as host.
     */
    fun watchPartyStart(player: Player, displayId: UUID, url: String, lang: String) {
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        if (!player.hasPermission(PaperServer.config.permissions.watchparty)) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!MediaUrlPolicy.isAllowed(url)) {
            logger.warn("Rejected unsafe watch-party URL from ${player.name}: ${url.sanitizedForLog(120)}.")
            return
        }
        CustomMediaGate.refusalKey(
            url,
            PaperServer.config.settings.customMediaPolicy,
            player.hasPermission(PaperServer.config.permissions.custom),
            player.uniqueId,
        )?.let { return MessageUtil.sendMessage(player, it) }
        if (!DisplayManager.isPlayerInRange(player, displayData)) return
        WatchPartyManager.start(displayData, player.uniqueId, url, MediaUrlPolicy.sanitizeLang(lang))
    }

    /**
     * Routes a watch-party control (ready / host action) to
     * the session manager.
     */
    fun watchPartyControl(player: Player, displayId: UUID, action: WatchPartyAction, positionMs: Long) {
        val displayData = DisplayManager.getDisplayData(displayId) as? PaperDisplayData ?: return
        WatchPartyManager.control(displayData, player.uniqueId, action, positionMs)
    }

    /**
     * Replies to a client's catch-up request with the current timeline
     * and any live session.
     */
    fun requestSync(player: Player, displayId: UUID) {
        if (!requestSyncThrottle.tryAcquire(displayId to player.uniqueId, REQUEST_SYNC_COOLDOWN_MS)) return
        if (FullscreenBroadcastManager.sendCurrentTo(displayId, player.uniqueId)) return
        val displayData = DisplayManager.getDisplayData(displayId) ?: return
        TimelineManager.sendCurrent(displayData, player.uniqueId)
        WatchPartyManager.sendCurrent(displayData, player.uniqueId)
    }

    /**
     * Applies a client-reported media duration to the display's server
     * timeline.
     */
    fun reportDuration(player: Player, displayId: UUID, durationMs: Long) {
        val displayData = DisplayManager.getDisplayData(displayId) ?: return
        TimelineManager.onDurationReported(displayData, player.uniqueId, durationMs)
    }

    /**
     * Tells a v1-only client that its Dream Displays is too old for
     * this server.
     */
    fun notifyOutdatedClient(player: Player) {
        if (!outdatedNoticeThrottle.tryAcquire(player.uniqueId, 60_000L)) return
        logger.info("${player.name} joined with an outdated Nova Display (protocol v1); asked to update.")
        ServerMessage.OUTDATED_CLIENT.sendTo(player)
    }

    /**
     * Records the player's reported mod version and runs the mod / plugin
     * update checks.
     */
    fun recordVersionAndCheckUpdates(player: Player, versionString: String) {
        logger.info("${player.name} joined with Nova Display ${versionString.sanitizedForLog()}.")
        val version = VersionUtil.parseOrNull(versionString)
        PlayerManager.setVersion(player, version)

        if (version != null) checkModUpdate(player, version)
        if (PaperServer.config.settings.updatesEnabled &&
            player.hasPermission(PaperServer.config.permissions.updates)
        ) {
            checkPluginUpdate(player)
        }
        if ((PaperServer.config.hasOutdatedLangFiles || PaperServer.config.hasOutdatedConfig) &&
            player.hasPermission(PaperServer.config.permissions.reload) &&
            PlayerManager.markFilesOutdatedNotified(player.uniqueId)
        ) {
            if (PaperServer.config.hasOutdatedLangFiles) ServerMessage.LANGUAGE_FILES_OUTDATED.sendTo(player)
            if (PaperServer.config.hasOutdatedConfig) ServerMessage.CONFIG_FILE_OUTDATED.sendTo(player)
        }
    }

    /**
     * Streams every display in [player]'s world to them in small
     * staggered batches.
     */
    fun sendAllDisplays(player: Player) {
        val displays = DisplayManager.getDisplays()
            .filterIsInstance<PaperDisplayData>()
            .filter { DisplayManager.isPlayerInRange(player, it) }
        if (displays.isEmpty()) return

        val batchSize = 5
        displays.chunked(batchSize).forEachIndexed { index, batch ->
            val delayTicks = (index * 2).toLong()
            if (delayTicks == 0L) {
                sendDisplayBatch(player, batch)
            } else {
                Scheduler.runPlayerLater(player, delayTicks) {
                    if (player.isOnline) sendDisplayBatch(player, batch)
                }
            }
        }
    }

    private fun context(display: PaperDisplayData, player: Player) =
        PlaybackContexts.of(display, player.uniqueId, isAdmin(player)) {
            WorldGuardRegions.isRegionMember(player, display.pos1)
        }

    private fun lockContext(display: PaperDisplayData, player: Player) = context(display, player)

    fun isAdmin(player: Player) = player.hasPermission(PaperServer.config.permissions.deleteOthers)

    private fun canAccessMode(player: Player, mode: PlaybackMode): Boolean {
        val permission = when (mode) {
            PlaybackMode.LOCAL -> PaperServer.config.permissions.local
            PlaybackMode.SYNCED -> PaperServer.config.permissions.synced
            PlaybackMode.BROADCAST -> PaperServer.config.permissions.broadcast
            else -> return true
        }
        return player.hasPermission(permission)
    }

    private fun String.sanitizedForLog(maxLength: Int = 200): String = take(maxLength).filter { !it.isISOControl() }

    private fun sendDisplayBatch(player: Player, displays: List<PaperDisplayData>) {
        displays.forEach { display ->
            PacketUtil.sendDisplayInfo(
                [player],
                display.id,
                display.ownerId,
                display.box.min,
                display.width,
                display.height,
                display.url,
                display.lang,
                display.facing,
                display.isSync,
                display.access,
                display.loop,
                display.audioRange ?: -1,
                display.mode,
                display.qualityCap,
                display.rotation,
                inRegion = WorldGuardRegions.isProtectedTerritory(display.pos1),
                isRegionMember = { WorldGuardRegions.isRegionMember(it, display.pos1) },
                depth = display.depth, conforming = display.conforming,
                customData = display.customData.toMap(),
                powered = display.powered,
                queue = display.queue.map { it.url },
                linkedTo = display.linkedTo,
                linkedName = display.linkedTo?.let { DisplayManager.getDisplayData(it)?.shortLabel }.orEmpty(),
            )
        }
    }

    private fun checkModUpdate(player: Player, userVersion: ModVersion) {
        val latestVersion = VersionState.modLatestVersion ?: return

        if (userVersion < latestVersion && !PlayerManager.hasBeenNotifiedAboutModUpdate(player)) {
            sendModUpdateMessage(player, latestVersion)
            PlayerManager.setModUpdateNotified(player, true)
        }
    }

    private fun checkPluginUpdate(player: Player) {
        val latestPluginVersion = VersionState.pluginLatestVersion ?: return

        if (PlayerManager.hasBeenNotifiedAboutPluginUpdate(player)) return

        @Suppress("DEPRECATION")
        val currentVersionString = PaperServer.getInstance().description.version
        if (currentVersionString.contains("-SNAPSHOT", ignoreCase = true) ||
            currentVersionString.contains("-DEV", ignoreCase = true)
        ) {
            return
        }

        val currentVersion = ModVersion.parseOrNull(currentVersionString) ?: return
        val latestVersion = ModVersion.parseOrNull(latestPluginVersion) ?: return

        if (currentVersion < latestVersion) {
            sendPluginUpdateMessage(player, latestPluginVersion)
            PlayerManager.setPluginUpdateNotified(player, true)
        }
    }

    private fun sendModUpdateMessage(player: Player, version: ModVersion) {
        val message = when (val rawMessage = PaperServer.config.getMessageForPlayer(player, "newVersion")) {
            is String -> String.format(rawMessage, version.toString())
            else -> {
                val component = MessageUtil.deserializeJsonComponent(rawMessage)

                component.replaceText(
                    TextReplacementConfig.builder()
                        .matchLiteral("%s")
                        .replacement(version.toString())
                        .build()
                )
            }
        }
        MessageUtil.sendColoredMessage(player, message)
    }

    private fun sendPluginUpdateMessage(player: Player, version: String) {
        val template = PaperServer.config.getMessageForPlayer(player, "newPluginVersion") as? String ?: return
        val message = String.format(template, version)
        MessageUtil.sendColoredMessage(player, message)
    }
}
