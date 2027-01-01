package com.dreamdisplays.platform.server.utils.net

import com.dreamdisplays.core.protocol.common.packets.DreamPacket
import com.dreamdisplays.core.protocol.common.packets.PlaybackCommand
import com.dreamdisplays.core.server.managers.ChangeLockout
import com.dreamdisplays.core.server.utils.net.V2PlayerTracker
import com.dreamdisplays.platform.server.managers.OwnerNames
import com.dreamdisplays.core.server.utils.net.CustomMediaGate

//? if >=1.21.11 {
import net.minecraft.server.players.NameAndId
//?}
import com.dreamdisplays.api.media.source.YouTubeUrls
import com.dreamdisplays.api.playback.model.AudioRange
import com.dreamdisplays.api.playback.model.DisplayAccess
import com.dreamdisplays.api.playback.model.PlaybackAction
import com.dreamdisplays.api.playback.model.PlaybackMode
import com.dreamdisplays.api.playback.model.QueueEntry
import com.dreamdisplays.core.protocol.common.packets.AdminDisplayDetail
import com.dreamdisplays.core.protocol.common.packets.AdminDisplayList
import com.dreamdisplays.core.protocol.common.packets.AdminDisplaySummary
import com.dreamdisplays.core.protocol.common.packets.ServerHello
import com.dreamdisplays.shared.capability.ServerFeature
import com.dreamdisplays.shared.playback.PlaybackPermissions
import com.dreamdisplays.api.playback.model.WatchPartyAction
import com.dreamdisplays.shared.policy.MediaUrlPolicy
import com.dreamdisplays.platform.server.VanillaServerState
import com.dreamdisplays.platform.server.api.ServerApiHost
import com.dreamdisplays.platform.server.datatypes.display.VanillaDisplayData
import com.dreamdisplays.platform.server.datatypes.display.shortLabel
import com.dreamdisplays.core.server.managers.ActionThrottle
import com.dreamdisplays.core.server.playlist.PlaylistQueue
import com.dreamdisplays.core.server.playlist.YouTubePlaylist
import com.dreamdisplays.platform.server.managers.DisplayManager
import com.dreamdisplays.platform.server.managers.PlayerManager
import com.dreamdisplays.core.server.meta.ServerCoroutines
import com.dreamdisplays.core.server.meta.VersionState
import com.dreamdisplays.platform.server.playback.PlaybackContexts
import com.dreamdisplays.platform.server.playback.FullscreenBroadcastManager
import com.dreamdisplays.platform.server.playback.TimelineManager
import com.dreamdisplays.platform.server.playback.WatchPartyManager
import com.dreamdisplays.platform.server.speakers.ServerSpeakers
import com.dreamdisplays.platform.server.utils.MessageUtil
import com.dreamdisplays.platform.server.utils.RegionUtil
import com.dreamdisplays.core.server.utils.ServerMessage
import com.dreamdisplays.platform.server.utils.sendTo
import com.dreamdisplays.platform.server.utils.VanillaPermissions
import com.dreamdisplays.core.server.utils.VersionUtil
import com.dreamdisplays.platform.server.utils.net.VanillaDisplayActions.context
import com.dreamdisplays.util.ModVersion
import kotlinx.coroutines.launch
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerPlayer
import org.slf4j.LoggerFactory

/**
 * Vanilla Minecraft API packet actions, shared between the receivers registered by
 * [VanillaServerPacketHandler] and the protocol-v2 dispatch in [V2Fabric] / [V2NeoForge]. All
 * business logic is shared by `Fabric` and `NeoForge`.
 */
object VanillaDisplayActions {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val setVideoThrottle = ActionThrottle()
    private val requestSyncThrottle = ActionThrottle()
    private val outdatedNoticeThrottle = ActionThrottle()
    private val playlistThrottle = ActionThrottle()

    private const val SET_VIDEO_COOLDOWN_MS = 250L
    private const val REQUEST_SYNC_COOLDOWN_MS = 250L
    private const val PLAYLIST_COOLDOWN_MS = 3_000L

    /**
     * Tells a v1-only client that its Dream Displays is too old for this server.
     */
    fun notifyOutdatedClient(player: ServerPlayer) {
        if (!outdatedNoticeThrottle.tryAcquire(player.uuid, 60_000L)) return
        logger.info("${player.name.string} joined with an outdated Nova Display (protocol v1); asked to update.")
        ServerMessage.OUTDATED_CLIENT.sendTo(player)
    }

    /**
     * Records the player's reported mod version and runs the mod / plugin update checks.
     */
    fun recordVersionAndCheckUpdates(player: ServerPlayer, version: String) {
        val parsedVersion = VersionUtil.parseOrNull(version)
        PlayerManager.setVersion(player.uuid, parsedVersion)

        val config = VanillaServerState.config
        if ((config.hasOutdatedLangFiles || config.hasOutdatedConfig) &&
            VanillaPermissions.has(player, config.permissions.reload, VanillaPermissions.Fallback.OP) &&
            PlayerManager.markFilesOutdatedNotified(player.uuid)
        ) {
            if (config.hasOutdatedLangFiles) ServerMessage.LANGUAGE_FILES_OUTDATED.sendTo(player)
            if (config.hasOutdatedConfig) ServerMessage.CONFIG_FILE_OUTDATED.sendTo(player)
        }

        val modLatest = VersionState.modLatestVersion
        if (modLatest != null && parsedVersion != null && parsedVersion < modLatest &&
            !PlayerManager.hasBeenNotifiedAboutModUpdate(player.uuid)
        ) {
            val msg = config.getMessageForPlayer(player, "newVersion")
            MessageUtil.sendColoredMessage(player, MessageUtil.formatMessage(msg, modLatest.toString()))
            PlayerManager.setModUpdateNotified(player.uuid, true)
        }

        if (config.settings.updatesEnabled &&
            VanillaPermissions.has(player, config.permissions.updates, VanillaPermissions.Fallback.OP) &&
            !PlayerManager.hasBeenNotifiedAboutPluginUpdate(player.uuid)
        ) {
            val latestPlugin = VersionState.pluginLatestVersion
            val currentVersion = VanillaServerState.serverVersion
            if (latestPlugin != null && currentVersion != null &&
                !currentVersion.contains("-SNAPSHOT", ignoreCase = true)
            ) {
                val current = ModVersion.parseOrNull(currentVersion)
                val latest = ModVersion.parseOrNull(latestPlugin)
                if (current != null && latest != null && current < latest) {
                    val msg = config.getMessageForPlayer(player, "newPluginVersion") as? String
                    if (msg != null) {
                        MessageUtil.sendColoredMessage(player, String.format(msg, latestPlugin))
                        PlayerManager.setPluginUpdateNotified(player.uuid, true)
                    }
                }
            }
        }
    }

    /**
     * Streams every display in [player]'s world to them in small staggered batches.
     */
    fun sendAllDisplays(player: ServerPlayer, server: MinecraftServer) {
        val displays = DisplayManager.getDisplays()
            .filterIsInstance<VanillaDisplayData>()
            .filter { DisplayManager.isPlayerInRange(player, it) }

        val batchSize = 5
        displays.chunked(batchSize).forEachIndexed { index, batch ->
            if (index == 0) {
                batch.forEach { VanillaPacketUtil.sendDisplayInfo([player], it) }
            } else {
                val delayTicks = (index * 2).toLong()
                VanillaServerScheduler.runLater(server, delayTicks) {
                    if (server.playerList.players.contains(player)) {
                        batch.forEach { VanillaPacketUtil.sendDisplayInfo([player], it) }
                    }
                }
            }
        }
    }

    /**
     * Handles a client-requested deletion, enforcing owner-or-permission check and physical proximity.
     */
    fun delete(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData
            ?: return ServerMessage.NO_DISPLAY.sendTo(player)

        val perms = VanillaServerState.config.permissions
        val canDelete = if (displayData.ownerId == player.uuid) {
            VanillaPermissions.has(player, perms.delete, VanillaPermissions.Fallback.EVERYONE)
        } else {
            VanillaPermissions.has(player, perms.deleteOthers, VanillaPermissions.Fallback.OP)
        }
        if (!canDelete) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!DisplayManager.isPlayerInRange(player, displayData)) {
            return ServerMessage.NO_DISPLAY.sendTo(player)
        }

        ServerApiHost.current?.askDelete(displayData, player.uuid)?.let { reason ->
            if (reason.isNotEmpty()) MessageUtil.sendColoredMessage(player, reason)
            return
        }

        DisplayManager.delete(displayData)
        ServerMessage.DISPLAY_DELETED.sendTo(player)
    }

    /**
     * Applies a client-supplied URL / language to a display, broadcasting and resetting the timeline.
     */
    fun setVideo(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID, url: String, lang: String) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData ?: return
        if (!PlaybackPermissions.canSetVideo(context(displayData, player))) return
        if (!MediaUrlPolicy.isAllowed(url)) return
        YouTubeUrls.extractPlaylistId(url)?.let { playlistId ->
            if (DisplayManager.isPlayerInRange(player, displayData)) {
                addPlaylist(player, server, displayData, playlistId, lang, playNow = true)
            }
            return
        }
        CustomMediaGate.refusalKey(
            url,
            VanillaServerState.config.settings.customMediaPolicy,
            VanillaPermissions.has(
                player,
                VanillaServerState.config.permissions.custom,
                VanillaPermissions.Fallback.EVERYONE,
            ),
            player.uuid,
        )?.let { return MessageUtil.sendMessage(player, it) }
        // Checked before the throttle below: an attacker who is never nearby must not be able to
        // burn the per-display cooldown window against the display's real, present owner.
        if (!DisplayManager.isPlayerInRange(player, displayData)) return
        if (refusedByPlaylist(player, displayData)) return
        if (!setVideoThrottle.tryAcquire(displayId, SET_VIDEO_COOLDOWN_MS)) return

        val sanitizedLang = MediaUrlPolicy.sanitizeLang(lang)
        ServerApiHost.current?.askSetUrl(displayData, url, sanitizedLang, player.uuid)?.let { reason ->
            if (reason.isNotEmpty()) MessageUtil.sendColoredMessage(player, reason)
            return
        }

        applyVideo(player, server, displayData, url, sanitizedLang)
    }

    /**
     * Puts [url] on [displayData], and on its linked sibling if [player] may set that one's video
     * too. Shared by the menu and `/display video` (#179); callers check [displayData] themselves.
     */
    fun applyVideo(player: ServerPlayer, server: MinecraftServer, displayData: VanillaDisplayData, url: String, lang: String) {
        changeVideo(server, displayData, url, lang)
        mirrorToSibling(
            player, server, displayData, "video",
            allowed = { PlaybackPermissions.canSetVideo(context(it, player)) },
        ) { sibling ->
            changeVideo(server, sibling, url, lang)
            false // changeVideo already saved and rebroadcast it
        }
    }

    private fun changeVideo(server: MinecraftServer, display: VanillaDisplayData, url: String, lang: String) {
        display.url = url
        display.lang = lang
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(display) }
        VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(display, server), display)
        TimelineManager.onVideoChanged(display)
        ServerApiHost.current?.urlChanged(display)
    }

    /**
     * Whether [player] may change [displayData]'s queue. A linked pair shares one queue, so they must
     * be allowed to set the video of both displays.
     */
    fun canEditQueue(player: ServerPlayer, displayData: VanillaDisplayData): Boolean {
        val sibling = displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? VanillaDisplayData }
        return listOfNotNull(displayData, sibling).all { PlaybackPermissions.canSetVideo(context(it, player)) }
    }

    /**
     * Appends a client-supplied URL / language to a display's Queue -- e.g. picking a search
     * result or pasting a link and choosing "Add to queue" over "Play now". Subject to the same
     * permission, URL policy, and proximity checks as [setVideo] (queueing is just a deferred
     * video change), plus the queue's own size cap. Mirrors onto a linked Sync Group sibling, same
     * as `/display queue add`.
     */
    fun queueAdd(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID, url: String, lang: String) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData ?: return
        if (!canEditQueue(player, displayData)) return
        if (!MediaUrlPolicy.isAllowed(url)) return
        YouTubeUrls.extractPlaylistId(url)?.let { playlistId ->
            if (DisplayManager.isPlayerInRange(player, displayData)) {
                addPlaylist(player, server, displayData, playlistId, lang, playNow = false)
            }
            return
        }
        CustomMediaGate.refusalKey(
            url,
            VanillaServerState.config.settings.customMediaPolicy,
            VanillaPermissions.has(
                player,
                VanillaServerState.config.permissions.custom,
                VanillaPermissions.Fallback.EVERYONE,
            ),
            player.uuid,
        )?.let { return MessageUtil.sendMessage(player, it) }
        if (!DisplayManager.isPlayerInRange(player, displayData)) return
        if (displayData.queue.size >= VanillaServerState.config.settings.maxQueueSize) {
            ServerMessage.DISPLAY_QUEUE_FULL.sendTo(player)
            return
        }

        val entry = QueueEntry(url, MediaUrlPolicy.sanitizeLang(lang))
        displayData.queue.add(entry)
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(displayData) }
        ServerMessage.SETTED_QUEUE_ADD.sendTo(player, displayData.queue.size.toString())

        (displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? VanillaDisplayData })?.let { sibling ->
            sibling.queue.add(entry)
            ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(sibling) }
            VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(sibling, server), sibling)
        }
        // Menus showing this display's queue list pick the new entry up from the rebroadcast.
        VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(displayData, server), displayData)
    }

    /**
     * Whether a playlist in the queue of [displayData] or its linked sibling keeps other videos from
     * being played (#52). Tells [player] to clear the queue first.
     */
    fun refusedByPlaylist(player: ServerPlayer, displayData: VanillaDisplayData): Boolean {
        val sibling = displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? VanillaDisplayData }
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
    fun addPlaylist(player: ServerPlayer, server: MinecraftServer, displayData: VanillaDisplayData, playlistId: String, lang: String, playNow: Boolean) {
        if (!mayAddPlaylist(player, displayData, playNow)) return
        if (!playlistThrottle.tryAcquire(player.uuid, PLAYLIST_COOLDOWN_MS)) {
            MessageUtil.sendMessage(player, "customMediaTooFast")
            return
        }
        ServerMessage.PLAYLIST_LOADING.sendTo(player)

        ServerCoroutines.io.launch {
            val videoIds = runCatching { YouTubePlaylist.fetchVideoIds(playlistId) }
                .onFailure { logger.warn("Couldn't read YouTube playlist $playlistId.", it) }
                .getOrNull()
            server.execute {
                when {
                    videoIds == null -> ServerMessage.PLAYLIST_FAILED.sendTo(player)
                    videoIds.isEmpty() -> ServerMessage.PLAYLIST_UNAVAILABLE.sendTo(player)
                    DisplayManager.getDisplayData(displayData.id) !== displayData -> ServerMessage.NO_DISPLAY.sendTo(player)
                    refusedByLockout(player) || !mayAddPlaylist(player, displayData, playNow) -> {}
                    else -> queuePlaylist(player, server, displayData, playlistId, videoIds, lang, playNow)
                }
            }
        }
    }

    private fun mayAddPlaylist(player: ServerPlayer, displayData: VanillaDisplayData, playNow: Boolean): Boolean {
        val refusal = when {
            !canEditQueue(player, displayData) -> ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION
            playNow && displayData.queue.isNotEmpty() -> ServerMessage.PLAYLIST_QUEUE_NOT_EMPTY
            !playNow && displayData.queue.size >= VanillaServerState.config.settings.maxQueueSize -> ServerMessage.DISPLAY_QUEUE_FULL
            else -> return true
        }
        refusal.sendTo(player)
        return false
    }

    private fun queuePlaylist(
        player: ServerPlayer, server: MinecraftServer, displayData: VanillaDisplayData, playlistId: String, videoIds: List<String>, lang: String,
        playNow: Boolean,
    ) {
        val startNow = playNow || (displayData.url.isBlank() && displayData.queue.isEmpty())
        val plan = PlaylistQueue.plan(
            playlistId, videoIds, MediaUrlPolicy.sanitizeLang(lang), startNow,
            displayData.queue.size, VanillaServerState.config.settings.maxQueueSize,
        ) ?: return ServerMessage.DISPLAY_QUEUE_FULL.sendTo(player)

        plan.playNow?.let { first ->
            ServerApiHost.current?.askSetUrl(displayData, first.url, first.lang, player.uuid)?.let { reason ->
                if (reason.isNotEmpty()) MessageUtil.sendColoredMessage(player, reason)
                return
            }
        }

        val sibling = displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? VanillaDisplayData }
        for (display in listOfNotNull(displayData, sibling)) display.queue.addAll(plan.queued)
        val first = plan.playNow
        if (first != null) {
            // Saves and sends both displays, queue included.
            applyVideo(player, server, displayData, first.url, first.lang)
            ServerMessage.PLAYLIST_STARTED.sendTo(player, plan.queued.size.toString())
        } else {
            for (display in listOfNotNull(displayData, sibling)) {
                ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(display) }
                VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(display, server), display)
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
    fun queueClear(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData ?: return
        if (!canEditQueue(player, displayData)) return
        if (!DisplayManager.isPlayerInRange(player, displayData)) return
        clearQueue(player, server, displayData)
    }

    /**
     * Empties the queue of [displayData] and its linked sibling. Shared by the menu and
     * `/display queue clear`; callers check the permission themselves.
     */
    fun clearQueue(player: ServerPlayer, server: MinecraftServer, displayData: VanillaDisplayData) {
        val sibling = displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? VanillaDisplayData }
        for (display in listOfNotNull(displayData, sibling)) {
            display.queue.clear()
            ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(display) }
            VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(display, server), display)
        }
        ServerMessage.SETTED_QUEUE_CLEAR.sendTo(player)
    }

    /**
     * Removes the queue entry at 1-based [index] from the menu, like `/display queue remove`.
     * Same permission and proximity checks as [queueAdd]; mirrors onto a linked sibling.
     */
    fun queueRemove(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID, index: Int) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData ?: return
        if (!canEditQueue(player, displayData)) return
        if (!DisplayManager.isPlayerInRange(player, displayData)) return
        if (index < 1 || index > displayData.queue.size) {
            ServerMessage.DISPLAY_QUEUE_INDEX.sendTo(player)
            return
        }

        displayData.queue.removeAt(index - 1)
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(displayData) }
        ServerMessage.SETTED_QUEUE_REMOVE.sendTo(player)
        (displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? VanillaDisplayData })?.let { sibling ->
            if (index - 1 < sibling.queue.size) sibling.queue.removeAt(index - 1)
            ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(sibling) }
            VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(sibling, server), sibling)
        }
        VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(displayData, server), displayData)
    }

    /**
     * Plays the next queued video now, like `/display queue skip`. [TimelineManager.skipQueue]
     * keeps a linked sibling in step and rebroadcasts both displays.
     */
    fun queueSkip(player: ServerPlayer, displayId: java.util.UUID) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData ?: return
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
    fun setAccess(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID, access: DisplayAccess) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData
            ?: return ServerMessage.NO_DISPLAY.sendTo(player)
        if (!VanillaPermissions.has(player, VanillaServerState.config.permissions.lock, VanillaPermissions.Fallback.EVERYONE)) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!PlaybackPermissions.canToggleLock(lockContext(displayData, player))) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!DisplayManager.isPlayerInRange(player, displayData)) return

        displayData.access = access
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(displayData) }

        val receivers = DisplayManager.getReceivers(displayData, server)
        VanillaPacketUtil.sendDisplayInfo(receivers, displayData)
    }

    /**
     * Sets whether a display owned by [player] replays from the start instead of stopping
     * at the end, persists it, and rebroadcasts.
     */
    fun setLoop(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID, loop: Boolean) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData
            ?: return ServerMessage.NO_DISPLAY.sendTo(player)
        if (!VanillaPermissions.has(player, VanillaServerState.config.permissions.lock, VanillaPermissions.Fallback.EVERYONE)) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!PlaybackPermissions.canToggleLoop(lockContext(displayData, player))) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!DisplayManager.isPlayerInRange(player, displayData)) return

        applyLoop(player, server, displayData, loop)
    }

    /**
     * Sets loop on [displayData], and on its linked sibling if [player] may change that one too.
     * Shared by the menu and `/display loop` (#179); callers check [displayData] themselves.
     */
    fun applyLoop(player: ServerPlayer, server: MinecraftServer, displayData: VanillaDisplayData, loop: Boolean) {
        displayData.loop = loop
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(displayData) }

        TimelineManager.onLoopChanged(displayData)
        val receivers = DisplayManager.getReceivers(displayData, server)
        VanillaPacketUtil.sendDisplayInfo(receivers, displayData)
        mirrorToSibling(
            player, server, displayData, "loop",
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
    fun setPowered(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID, powered: Boolean) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData
            ?: return ServerMessage.NO_DISPLAY.sendTo(player)
        if (!VanillaPermissions.has(player, VanillaServerState.config.permissions.lock, VanillaPermissions.Fallback.EVERYONE)) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!PlaybackPermissions.canTogglePower(lockContext(displayData, player))) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!DisplayManager.isPlayerInRange(player, displayData)) return

        displayData.powered = powered
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(displayData) }

        val receivers = DisplayManager.getReceivers(displayData, server)
        VanillaPacketUtil.sendDisplayInfo(receivers, displayData)
        mirrorPowerToSibling(player, server, displayData, powered)
    }

    /**
     * Sync Groups: turns a linked sibling on or off along with [displayData], if [player] may
     * toggle the sibling's power too. Shared by the menu toggle and `/display power`.
     */
    fun mirrorPowerToSibling(
        player: ServerPlayer,
        server: MinecraftServer,
        displayData: VanillaDisplayData,
        powered: Boolean,
    ) {
        mirrorToSibling(
            player, server, displayData, "power",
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
        player: ServerPlayer,
        server: MinecraftServer,
        displayData: VanillaDisplayData,
        setting: String,
        allowed: (VanillaDisplayData) -> Boolean,
        apply: (VanillaDisplayData) -> Boolean,
    ) {
        val sibling = displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? VanillaDisplayData } ?: return
        if (!allowed(sibling)) {
            logger.info(
                "Sync Group: ${player.name.string} changed $setting on display ${displayData.id}, " +
                        "but may not change its linked display ${sibling.id}; left it as is."
            )
            return
        }
        if (!apply(sibling)) return
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(sibling) }
        VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(sibling, server), sibling)
    }

    /**
     * Sets the max distance in blocks a display owned by [player] can be heard at. `range` of
     * `null` resets it to "use each viewer's own default". Only ever narrows what a viewer's own
     * client already allows; never widens it.
     */
    fun setAudioRange(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID, range: Int?) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData
            ?: return ServerMessage.NO_DISPLAY.sendTo(player)
        if (!mayChangeAudioRange(player, displayData)) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!DisplayManager.isPlayerInRange(player, displayData)) return

        applyAudioRange(player, server, displayData, range)
    }

    /**
     * Whether [player] may change how [displayData] sounds for everyone. The lockout is a separate check.
     */
    fun mayChangeAudioRange(player: ServerPlayer, displayData: VanillaDisplayData): Boolean =
        VanillaPermissions.has(player, VanillaServerState.config.permissions.lock, VanillaPermissions.Fallback.EVERYONE) &&
                PlaybackPermissions.canChangeAudioRange(lockContext(displayData, player))

    /**
     * Sets the audio range on [displayData], and on its linked sibling if [player] may change that
     * one too. Shared by the menu and `/display audiorange` (#179); callers check [displayData]
     * themselves.
     */
    fun applyAudioRange(player: ServerPlayer, server: MinecraftServer, displayData: VanillaDisplayData, range: Int?) {
        val clamped = AudioRange.clamp(range)
        displayData.audioRange = clamped
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(displayData) }

        val receivers = DisplayManager.getReceivers(displayData, server)
        VanillaPacketUtil.sendDisplayInfo(receivers, displayData)
        mirrorToSibling(
            player, server, displayData, "audio range",
            allowed = { PlaybackPermissions.canChangeAudioRange(lockContext(it, player)) },
        ) { sibling ->
            if (sibling.audioRange == clamped) return@mirrorToSibling false
            sibling.audioRange = clamped
            true
        }
    }

    /**
     * Gathers every display currently loaded on the server into one summary list for the
     * requesting admin's `/display admin` screen. Requires [VanillaServerState.config]'s
     * `delete_others` node; returns an empty list for anyone else (the packet handler never trusts
     * the client either way). Owner names are resolved from currently-online players only, same as
     * [VanillaListCommand].
     */
    fun adminListDisplays(player: ServerPlayer): List<AdminDisplaySummary> {
        if (!isAdmin(player)) return []
        val server = RegionUtil.playerServer(player)
        val ownerNameCache = mutableMapOf<java.util.UUID, String?>()
        val all = DisplayManager.getDisplays().filterIsInstance<VanillaDisplayData>()
        if (all.size > AdminDisplayList.MAX_ROWS) {
            ServerMessage.DISPLAY_ADMIN_LIST_TRUNCATED
                .sendTo(player, AdminDisplayList.MAX_ROWS.toString(), all.size.toString())
        }
        return all
            .sortedWith(
                compareBy(
                    { it.worldKey },
                    { it.minX },
                    { it.minY },
                    { it.minZ },
                    // UUID is Comparable, so compare it directly -- toString() here allocated a
                    // 36-char string per comparison, which on a large server is tens of thousands
                    // of throwaway strings every time the screen opens or refreshes.
                    { it.id },
                )
            )
            .take(AdminDisplayList.MAX_ROWS)
            .map { d -> summaryOf(d, ownerNameCache.getOrPut(d.ownerId) { ownerNameOf(server, d.ownerId) } ?: "") }
    }

    private fun ownerNameOf(server: MinecraftServer, ownerId: java.util.UUID): String? =
        server.playerList.players.find { it.uuid == ownerId }?.name?.string ?: OwnerNames.stored(ownerId)

    private fun summaryOf(d: VanillaDisplayData, ownerName: String): AdminDisplaySummary =
        AdminDisplaySummary(
            id = d.id,
            ownerId = d.ownerId,
            ownerName = ownerName,
            world = d.worldKey.substringAfterLast(':'),
            x = d.minX, y = d.minY, z = d.minZ,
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
    fun sendAdminDetail(player: ServerPlayer, displayId: java.util.UUID) {
        if (!isAdmin(player)) return
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData
        val detail = displayData?.let {
            val server = RegionUtil.playerServer(player)
            adminDetailOf(it, summaryOf(it, ownerNameOf(server, it.ownerId).orEmpty())) { id -> ownerNameOf(server, id) }
        } ?: AdminDisplayDetail(displayId)
        VanillaPacketUtil.sendAdminDisplayDetail(player, detail)
    }

    /**
     * Sends [player]'s `/display admin` screen the current server-wide display listing.
     */
    fun sendAdminList(player: ServerPlayer) {
        // First, so the screen the listing opens doesn't start with the lockout state from before.
        sendServerHelloIfChanged(player)
        VanillaPacketUtil.sendAdminDisplayList(player, adminListDisplays(player))
    }

    /**
     * Admin action: forces a specific display's `powered` state, bypassing the usual physical
     * proximity check -- the Admin screen manages displays server-wide, not just nearby ones.
     * Re-checks [isAdmin] itself regardless of how the packet reached here.
     */
    fun adminSetPowered(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID, powered: Boolean) {
        if (!isAdmin(player)) return
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData ?: return

        displayData.powered = powered
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(displayData) }
        VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(displayData, server), displayData)
        mirrorToSibling(player, server, displayData, "power", allowed = { true }) { sibling ->
            if (sibling.powered == powered) return@mirrorToSibling false
            sibling.powered = powered
            true
        }
    }

    /**
     * Admin action: forces a specific display's `loop` state, bypassing the usual physical
     * proximity check.
     */
    fun adminSetLoop(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID, loop: Boolean) {
        if (!isAdmin(player)) return
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData ?: return

        displayData.loop = loop
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(displayData) }
        TimelineManager.onLoopChanged(displayData)
        VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(displayData, server), displayData)
        mirrorToSibling(player, server, displayData, "loop", allowed = { true }) { sibling ->
            if (sibling.loop == loop) return@mirrorToSibling false
            sibling.loop = loop
            TimelineManager.onLoopChanged(sibling)
            true
        }
    }

    /**
     * Admin action: deletes a display outright, bypassing the usual physical proximity check.
     */
    fun adminDelete(player: ServerPlayer, displayId: java.util.UUID) {
        if (!isAdmin(player)) return
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData ?: return

        ServerApiHost.current?.askDelete(displayData, player.uuid)?.let { reason ->
            if (reason.isNotEmpty()) MessageUtil.sendColoredMessage(player, reason)
            return
        }
        DisplayManager.delete(displayData)
    }

    /**
     * Admin bulk action: the Admin screen's "Enable all" / "Disable all" button -- forces every
     * display currently loaded on the server to [powered] in one go.
     */
    fun adminSetAllPowered(player: ServerPlayer, server: MinecraftServer, powered: Boolean) {
        if (!isAdmin(player)) return
        val affected = DisplayManager.getDisplays()
            .filterIsInstance<VanillaDisplayData>()
            .filter { it.powered != powered }
        if (affected.isEmpty()) return

        affected.forEach { it.powered = powered }

        // One coroutine for the whole sweep, not one per display: a per-display launch opens a
        // separate transaction each and, on a server with thousands of displays, floods the
        // connection pool and contends on the write lock from one button press. Sequential saves
        // on a single IO thread also give deterministic ordering, so a fast off-then-on toggle
        // cannot persist out of order.
        ServerCoroutines.io.launch {
            val storage = VanillaServerState.storage ?: return@launch
            affected.forEach { storage.saveDisplay(it) }
        }

        affected.forEach { displayData ->
            VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(displayData, server), displayData)
        }
    }

    /**
     * Whether the server-wide lockout (#12) stops [player] from changing or controlling displays right
     * now. Tells them so. Staff are never stopped.
     */
    fun refusedByLockout(player: ServerPlayer): Boolean {
        if (!isLockedOut(player)) return false
        ServerMessage.DISPLAY_CHANGES_LOCKED.sendTo(player)
        return true
    }

    /**
     * [refusedByLockout] without telling the player.
     */
    fun isLockedOut(player: ServerPlayer): Boolean = ChangeLockout.enabled && !isAdmin(player)

    /**
     * [refusedByLockout] for a menu action. The display is sent again when it is refused, because
     * the menu already shows the player's change; after play, pause or seek its real position is too.
     */
    fun refusedByLockout(player: ServerPlayer, packet: DreamPacket): Boolean {
        val displayId = ChangeLockout.changedDisplay(packet) ?: return false
        if (!refusedByLockout(player)) return false
        (DisplayManager.getDisplayData(displayId) as? VanillaDisplayData)
            ?.takeIf { DisplayManager.isPlayerInRange(player, it) }
            ?.let { VanillaPacketUtil.sendDisplayInfo([player], it) }
        if (packet is PlaybackCommand) requestSync(player, displayId)
        return true
    }

    /**
     * Admin action: turns the server-wide lockout on or off.
     */
    fun adminSetLockout(player: ServerPlayer, on: Boolean) {
        if (!isAdmin(player)) return
        ChangeLockout.set(on, player.name.string)
    }

    /**
     * Switches a display's persistent base mode (`LOCAL` / `SYNCED` / `BROADCAST`) and re-anchors its clock.
     */
    fun setMode(
        player: ServerPlayer,
        server: MinecraftServer,
        displayId: java.util.UUID,
        mode: PlaybackMode,
        positionMs: Long
    ) {
        if (!PlaybackMode.isBaseMode(mode)) return
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData ?: return
        if (!PlaybackPermissions.canSetMode(context(displayData, player))) return

        if (!canAccessMode(player, mode)) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!DisplayManager.isPlayerInRange(player, displayData)) return

        displayData.mode = mode
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(displayData) }
        VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(displayData, server), displayData)
        TimelineManager.onModeChanged(displayData, positionMs)
        mirrorModeToSibling(player, server, displayData)
    }

    /**
     * Sync Groups (#149): gives a linked sibling [displayData]'s playback mode. A pair with two
     * different modes looked linked but wasn't: a `BROADCAST` sibling ignores play / pause / seek.
     */
    private fun mirrorModeToSibling(player: ServerPlayer, server: MinecraftServer, displayData: VanillaDisplayData) {
        val sibling = displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? VanillaDisplayData } ?: return
        val mode = displayData.mode
        if (sibling.mode == mode) return
        mirrorToSibling(
            player, server, displayData, "playback mode",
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
     * Finishes linking [first] and [second] (their [VanillaDisplayData.linkedTo] already set): switches
     * both to `SYNCED`, the mode a Sync Group needs for play / pause / seek to reach both sides,
     * saves and rebroadcasts them, and starts them from the same point (#48, #149). The modes are
     * left alone when [player] may not use `SYNCED`. Shared by the menu and `/display link`.
     */
    fun startSyncGroup(player: ServerPlayer, server: MinecraftServer, first: VanillaDisplayData, second: VanillaDisplayData) {
        val pair = listOf(first, second)
        val switched = if (canAccessMode(player, PlaybackMode.SYNCED)) pair.filter { it.mode != PlaybackMode.SYNCED } else emptyList()
        switched.forEach { it.mode = PlaybackMode.SYNCED }
        pair.forEach { display ->
            ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(display) }
            VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(display, server), display)
        }
        TimelineManager.startSyncGroup(first, second, switched)
    }

    /**
     * Applies a playback intent (play / pause / seek / restart) to a `SYNCED` display's server clock.
     */
    fun playbackCommand(player: ServerPlayer, displayId: java.util.UUID, action: PlaybackAction, positionMs: Long) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData ?: return
        if (!TimelineManager.onCommand(displayData, player.uuid, action, positionMs)) {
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
    fun setPaused(player: ServerPlayer, displayData: VanillaDisplayData, paused: Boolean): Boolean {
        val sibling = displayData.linkedTo?.let { DisplayManager.getDisplayData(it) }
        if (TimelineManager.toggleLocal(displayData, player.uuid, paused)) {
            sibling?.let { TimelineManager.toggleLocal(it, player.uuid, paused) }
            return true
        }
        val action = if (paused) PlaybackAction.PAUSE else PlaybackAction.PLAY
        if (!TimelineManager.onCommand(displayData, player.uuid, action, 0, syncGroupEcho = true)) return false
        echoToSibling(player, displayData, action, 0)
        return true
    }

    /** Repeats a playback intent already applied to [displayData] on its linked sibling, if any. */
    private fun echoToSibling(player: ServerPlayer, displayData: VanillaDisplayData, action: PlaybackAction, positionMs: Long) {
        // Pairs linked before 1.0.1 may still have two different modes; put them right first.
        mirrorModeToSibling(player, RegionUtil.playerServer(player), displayData)
        // Sync Groups: echo the applied intent to a linked sibling. onCommand still no-ops for a
        // sibling that isn't in SYNCED mode or that the player may not control.
        (displayData.linkedTo?.let { DisplayManager.getDisplayData(it) as? VanillaDisplayData })?.let { sibling ->
            if (TimelineManager.onCommand(sibling, player.uuid, action, positionMs, syncGroupEcho = true)) {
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
    fun link(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID, otherId: java.util.UUID) {
        if (displayId == otherId) return
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData
            ?: return ServerMessage.NO_DISPLAY.sendTo(player)
        val otherData = DisplayManager.getDisplayData(otherId) as? VanillaDisplayData
            ?: return ServerMessage.NO_DISPLAY.sendTo(player)
        if (!VanillaPermissions.has(player, VanillaServerState.config.permissions.lock, VanillaPermissions.Fallback.EVERYONE)) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!PlaybackPermissions.canLink(lockContext(displayData, player)) ||
            !PlaybackPermissions.canLink(lockContext(otherData, player))
        ) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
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
            DisplayManager.syncGroupCountFor(player.uuid) >= VanillaServerState.config.settings.maxLinksPerPlayer
        ) {
            ServerMessage.DISPLAY_LINK_LIMIT.sendTo(player)
            return
        }
        if (refuseLinkWithSpeakers(player, displayData, otherData)) return

        displayData.linkedTo = otherData.id
        otherData.linkedTo = displayData.id
        startSyncGroup(player, server, displayData, otherData)
    }

    /**
     * Whether [a] and [b] can't be linked because one has speakers: linked displays each play their own sound,
     * and more places for it would make a drift between the two worse. Tells [player] which display it is, with
     * a button that removes its speakers.
     */
    fun refuseLinkWithSpeakers(player: ServerPlayer, a: VanillaDisplayData, b: VanillaDisplayData): Boolean {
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
    fun unlink(player: ServerPlayer, server: MinecraftServer, displayId: java.util.UUID) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData
            ?: return ServerMessage.NO_DISPLAY.sendTo(player)
        if (!VanillaPermissions.has(player, VanillaServerState.config.permissions.lock, VanillaPermissions.Fallback.EVERYONE)) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!PlaybackPermissions.canLink(lockContext(displayData, player))) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!DisplayManager.isPlayerInRange(player, displayData)) return
        val siblingId = displayData.linkedTo ?: return ServerMessage.DISPLAY_NOT_LINKED.sendTo(player)

        displayData.linkedTo = null
        ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(displayData) }
        VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(displayData, server), displayData)

        (DisplayManager.getDisplayData(siblingId) as? VanillaDisplayData)?.let { sibling ->
            sibling.linkedTo = null
            ServerCoroutines.io.launch { VanillaServerState.storage?.saveDisplay(sibling) }
            VanillaPacketUtil.sendDisplayInfo(DisplayManager.getReceivers(sibling, server), sibling)
        }
        ServerMessage.SETTED_UNLINK.sendTo(player)
    }

    /**
     * Starts a watch-party session with [player] as host.
     */
    fun watchPartyStart(player: ServerPlayer, displayId: java.util.UUID, url: String, lang: String) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData ?: return
        val perms = VanillaServerState.config.permissions
        if (!VanillaPermissions.has(player, perms.watchparty, VanillaPermissions.Fallback.EVERYONE)) {
            ServerMessage.DISPLAY_COMMAND_MISSING_PERMISSION.sendTo(player)
            return
        }
        if (!MediaUrlPolicy.isAllowed(url)) return
        CustomMediaGate.refusalKey(
            url,
            VanillaServerState.config.settings.customMediaPolicy,
            VanillaPermissions.has(
                player,
                VanillaServerState.config.permissions.custom,
                VanillaPermissions.Fallback.EVERYONE,
            ),
            player.uuid,
        )?.let { return MessageUtil.sendMessage(player, it) }
        if (!DisplayManager.isPlayerInRange(player, displayData)) return
        WatchPartyManager.start(displayData, player.uuid, url, MediaUrlPolicy.sanitizeLang(lang))
    }

    /**
     * Routes a watch-party control (ready / host action) to the session manager.
     */
    fun watchPartyControl(player: ServerPlayer, displayId: java.util.UUID, action: WatchPartyAction, positionMs: Long) {
        val displayData = DisplayManager.getDisplayData(displayId) as? VanillaDisplayData ?: return
        WatchPartyManager.control(displayData, player.uuid, action, positionMs)
    }

    /**
     * Replies to a client's catch-up request with the current timeline and any live session.
     */
    fun requestSync(player: ServerPlayer, displayId: java.util.UUID) {
        if (!requestSyncThrottle.tryAcquire(displayId to player.uuid, REQUEST_SYNC_COOLDOWN_MS)) return
        if (FullscreenBroadcastManager.sendCurrentTo(displayId, player.uuid)) return
        val displayData = DisplayManager.getDisplayData(displayId) ?: return
        TimelineManager.sendCurrent(displayData, player.uuid)
        WatchPartyManager.sendCurrent(displayData, player.uuid)
    }

    /**
     * Applies a client-reported media duration to the display's server timeline (SYNCED/BROADCAST only).
     */
    fun reportDuration(player: ServerPlayer, displayId: java.util.UUID, durationMs: Long) {
        val displayData = DisplayManager.getDisplayData(displayId) ?: return
        TimelineManager.onDurationReported(displayData, player.uuid, durationMs)
    }

    private fun context(display: VanillaDisplayData, player: ServerPlayer) =
        PlaybackContexts.of(display, player.uuid, isAdmin(player))

    private fun lockContext(display: VanillaDisplayData, player: ServerPlayer) = context(display, player)

    private fun canAccessMode(player: ServerPlayer, mode: PlaybackMode): Boolean {
        val perms = VanillaServerState.config.permissions
        val node = when (mode) {
            PlaybackMode.LOCAL -> perms.local
            PlaybackMode.SYNCED -> perms.synced
            PlaybackMode.BROADCAST -> perms.broadcast
            else -> return true
        }
        return VanillaPermissions.has(player, node, VanillaPermissions.Fallback.EVERYONE)
    }

    /**
     * Tells [player] what they may do here, unless they already know. Runs when they join and once a
     * second after that, so the menu follows a change of staff rights (#197) or of the lockout without rejoining.
     */
    fun sendServerHelloIfChanged(player: ServerPlayer) {
        if (!V2PlayerTracker.isV2(player.uuid)) return
        val hello = ServerHello(
            isPremium = isPremium(player),
            isAdmin = isAdmin(player),
            isReportingEnabled = VanillaServerState.config.settings.webhookUrl.isNotEmpty(),
            allowedFeatures = ServerFeature.playbackFeatureWires,
            defaultVolume = VanillaServerState.config.settings.defaultVolume,
            lockout = ChangeLockout.enabled,
            maxDisplays = maxDisplaysFor(player),
        )
        if (V2PlayerTracker.recordServerHello(player.uuid, hello)) VanillaNetworking.adapter.sendV2([player], hello)
    }

    /**
     * True if [player] counts as a display admin (the `delete` node, or op level 2 without `LuckPerms`).
     */
    fun isAdmin(player: ServerPlayer): Boolean =
        VanillaPermissions.has(player, VanillaServerState.config.permissions.deleteOthers, VanillaPermissions.Fallback.OP)

    /**
     * True if [player] holds the premium node (op level 2 without LuckPerms, matching legacy behavior).
     */
    fun isPremium(player: ServerPlayer): Boolean =
        VanillaPermissions.has(player, VanillaServerState.config.permissions.premium, VanillaPermissions.Fallback.OP)

    /**
     * [ServerHello.maxDisplays] for [player]: `-1` (unlimited) when they hold `create_bypass` or no cap is configured.
     */
    fun maxDisplaysFor(player: ServerPlayer): Int {
        val cap = VanillaServerState.config.settings.maxDisplaysPerPlayer
        val hasBypass = VanillaPermissions.has(
            player, VanillaServerState.config.permissions.createBypass, VanillaPermissions.Fallback.OP,
        )
        return if (hasBypass || cap <= 0) -1 else cap
    }

    /**
     * Checks if [player] has operator level 2 permissions, the no-LuckPerms fallback for privileged actions.
     */
    fun isOpLevel2(player: ServerPlayer): Boolean {
        val server =
            //? if >=1.21.11 {
            player.level().server
        //?} else
        /*
        //? if >=1.20 {
        player.serverLevel().server
        //?}
        //? if <1.20 {
        player.getLevel().server
        //?}
        */
        return server.playerList.isOp(
            //? if >=1.21.11 {
            NameAndId(player.gameProfile)
            //?} else
            /*player.gameProfile*/
        )
    }
}
