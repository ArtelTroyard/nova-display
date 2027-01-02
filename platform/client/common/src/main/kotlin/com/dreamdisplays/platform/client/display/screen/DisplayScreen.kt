@file:OptIn(Experimental::class)

package com.dreamdisplays.platform.client.display.screen

import com.dreamdisplays.platform.client.compat.minecraft.client.ClientCompat
import com.dreamdisplays.platform.client.display.mode.DisplayMode
import com.dreamdisplays.platform.client.display.mode.isPoppedOut
import com.dreamdisplays.platform.client.display.placement.MovedDisplays
import com.dreamdisplays.platform.client.display.playback.CLIENT_DISTANCE_QUALITY_TUNING
import com.dreamdisplays.platform.client.display.playback.CLIENT_TIMELINE_TUNING
import com.dreamdisplays.platform.client.display.playback.FramePump
import com.dreamdisplays.platform.client.display.playback.LinkedPlayback
import com.dreamdisplays.platform.client.display.playback.ScreenMedia
import com.dreamdisplays.platform.client.display.playback.ReplayCache
import com.dreamdisplays.platform.client.display.playback.ScreenTimeline
import com.dreamdisplays.platform.client.display.playback.ScreenWatchParty
import com.dreamdisplays.platform.client.display.registry.LiveDisplays
import com.dreamdisplays.api.media.player.LoopStart
import com.dreamdisplays.api.Experimental
import com.dreamdisplays.api.display.geometry.DisplayBox
import com.dreamdisplays.api.display.model.property.DisplayFacing
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.display.model.property.DisplayRotation
import com.dreamdisplays.api.display.transform.StoredDisplay
import com.dreamdisplays.api.media.audio.AcousticQuality
import com.dreamdisplays.api.media.audio.ListenerPose
import com.dreamdisplays.api.media.audio.SourceAcousticState
import com.dreamdisplays.api.media.audio.SourcePlane
import com.dreamdisplays.api.media.model.DreamMediaException
import com.dreamdisplays.api.media.model.FramePixelFormat
import com.dreamdisplays.api.media.model.VideoQuality
import com.dreamdisplays.api.media.stream.MediaStream
import com.dreamdisplays.api.media.stream.SubtitleTrack
import com.dreamdisplays.api.playback.model.*
import com.dreamdisplays.api.watchparty.WatchPartySession
import com.dreamdisplays.core.audio.AcousticEnvironmentTracker
import com.dreamdisplays.core.audio.ProbeSource
import com.dreamdisplays.core.audio.joinedPlane
import com.dreamdisplays.core.display.DistanceQualityLadder
import com.dreamdisplays.core.display.acceptedCustomData
import com.dreamdisplays.core.overlay.PipCorner
import com.dreamdisplays.core.playback.LoopRestart
import com.dreamdisplays.core.playback.SharedPlayback
import com.dreamdisplays.core.playback.TimelineFollower
import com.dreamdisplays.core.protocol.common.hasFeature
import com.dreamdisplays.core.protocol.common.ZERO_UUID
import com.dreamdisplays.core.protocol.common.packets.*
import com.dreamdisplays.core.runtime.CoreServices
import com.dreamdisplays.core.watchparty.WatchPartyCommands
import com.dreamdisplays.media.player.MediaPlayer
import com.dreamdisplays.media.runtime.download.SourceLoader
import com.dreamdisplays.platform.client.DreamDisplaysInit
import com.dreamdisplays.platform.client.acoustics.CLIENT_ACOUSTIC_PROBE_TUNING
import com.dreamdisplays.platform.client.acoustics.CameraListener
import com.dreamdisplays.platform.client.acoustics.SpeakerBalance
import com.dreamdisplays.platform.client.config.SpeakerLevel
import com.dreamdisplays.platform.client.acoustics.SpeakerTracker
import com.dreamdisplays.platform.client.acoustics.VoxelProbe
import com.dreamdisplays.platform.client.acoustics.WorldSpeakers
import com.dreamdisplays.platform.client.compat.render.Identifier
import com.dreamdisplays.platform.client.compat.render.RenderType
import com.dreamdisplays.platform.client.network.packet.Packets
import com.dreamdisplays.platform.client.runtime.ClientState
import com.dreamdisplays.platform.client.feature.popout.ScreenPopout
import com.dreamdisplays.platform.client.render.subtitle.SubtitleOverlayTexture
import com.dreamdisplays.platform.client.render.upload.UploadPixelFormat
import com.dreamdisplays.platform.client.render.upload.toUploadFormat
import com.dreamdisplays.platform.client.render.texture.DisplayTextureResource
import com.dreamdisplays.platform.client.render.texture.PreviewFrameTexture
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.runtime.Stores
import com.dreamdisplays.platform.client.ui.DisplayMenu
import com.dreamdisplays.platform.client.ui.widgets.SuggestionsController
import com.dreamdisplays.platform.client.compat.minecraft.client.Screens
import com.dreamdisplays.shared.capability.ServerFeature
import com.dreamdisplays.shared.playback.AudioRangeGain
import com.dreamdisplays.shared.playback.FullscreenMode
import com.dreamdisplays.shared.playback.PlaybackContext
import com.dreamdisplays.shared.playback.PlaybackPermissions
import com.dreamdisplays.util.FacingUtil
import net.minecraft.client.Minecraft
import com.dreamdisplays.platform.client.compat.render.texture.DynamicTexture
import net.minecraft.core.BlockPos
import org.slf4j.LoggerFactory
import java.nio.ByteBuffer
import java.util.*
import kotlin.math.abs
import kotlin.math.ceil

/**
 * Represents a video display screen in the game world.
 */
class DisplayScreen(
    var x: Int,
    var y: Int,
    var z: Int,
    val uuid: UUID,
    val ownerUuid: UUID,
    var facing: DisplayFacing,
    var width: Int,
    var height: Int,
    var mode: PlaybackMode,
    var qualityCap: Int = 0,
    var rotation: DisplayRotation = DisplayRotation.NONE,
    val dimensionKey: String = "",
    var depth: Int = 1,
    var conforming: Boolean = false,
) {
    private var clientUrlOverride: Boolean = false

    internal val media = ScreenMedia(this)
    private val popoutManager = ScreenPopout(this)
    private val textureResource = DisplayTextureResource(uuid)

    @Transient
    private var previewFrameCache: PreviewFrameTexture? = null

    @Transient
    private var subtitleOverlayCache: SubtitleOverlayTexture? = null

    @Transient
    private var failedLoadOverlayCache: SubtitleOverlayTexture? = null

    /** When this display started waiting for its first frame (0 = not waiting); see [checkLoadTimeout]. */
    private var loadWaitStartNanos = 0L
    private var loadWaitLastTickNanos = 0L

    @Transient
    private var blockPos: BlockPos? = null

    private var viewerInRegion: Boolean = false
    private var lastPacketLang: String? = null

    /**
     * The linked display whose player this one shows, or `null` when it has its own (#77); see
     * [LinkedPlayback]. An owner never shares from another display, so this is always one step.
     */
    @Volatile
    internal var sharedFrom: DisplayScreen? = null; private set

    /** The linked display that shows this one's player, if any; the other end of [sharedFrom]. */
    @Volatile
    internal var sharedTo: DisplayScreen? = null; private set

    /** Client ticks in a row in which this display and [sharedFrom] no longer matched. */
    internal var unmatchedTicks = 0

    /** Set when [sharedFrom] was unloaded: this display has to start a player itself. */
    internal var needsOwnPlayer = false

    /** After a split, the display whose picture stays up here until the new player shows its first one. */
    @Volatile
    private var heldPicture: DisplayScreen? = null

    /** Where the shared player was when this display stopped using it, so its own can go on from there. */
    private var splitPositionNanos = 0L

    /** `true` while the shared sound comes from [sharedTo] instead of this display. */
    @Volatile
    private var soundFromPartner = false

    /** `true` while the shared sound is spread over both displays; see [pairPlane]. */
    private var soundsAsPair = false
    private var popoutSink: ((ByteBuffer, Int, Int, FramePixelFormat) -> Unit)? = null
    private var previewSink: ((ByteBuffer, Int, Int, FramePixelFormat) -> Unit)? = null

    /** When the last timeline packet for this display arrived (0 = none yet). */
    private var lastSyncNanos = 0L

    private val mediaPlayer: MediaPlayer? get() = (sharedFrom ?: this).media.player
    private val pictures: DisplayTextureResource get() = (sharedFrom ?: this).textureResource
    private val soundSource: DisplayScreen get() = sharedTo?.takeIf { soundFromPartner } ?: this
    private var qualityWriteIsViewerAction = false
    private var focusMuted: Boolean = false
    private val watchPartyCommands = WatchPartyCommands(ScreenWatchParty(this))
    private val distanceQuality = DistanceQualityLadder(CLIENT_DISTANCE_QUALITY_TUNING)

    private val voxelProbe = VoxelProbe(CLIENT_ACOUSTIC_PROBE_TUNING)
    private val acousticTracker = AcousticEnvironmentTracker(
        voxelProbe,
        CLIENT_ACOUSTIC_PROBE_TUNING,
        uuid.hashCode(),
    )
    private val speakerTracker = SpeakerTracker(voxelProbe, CLIENT_ACOUSTIC_PROBE_TUNING.envIntervalTicks)

    @Transient
    @Volatile
    private var hasEverRendered = false

    @Transient
    @Volatile
    private var firstFrameNanos = 0L

    private val frameUploader = FramePump(uuid)
    private val onRendered: () -> Unit = ::markRendered
    private var dormantSinceNanos = 0L

    @Transient
    @Volatile
    private var waitingForInitialTimeline = false

    @Transient
    @Volatile
    private var waitingSinceNanos = 0L

    private val savedSettings = Stores.settings.getSettings(uuid, defaultVolume())
    private var pendingAudioTrackLangRestore: String? = savedSettings.audioTrackLang

    private var pendingSubtitleLangRestore: String? =
        savedSettings.subtitleTrackLang.takeIf { savedSettings.subtitlesEnabled }

    private var publishedVideoStarted = false
    private var cachedPlane: SourcePlane? = null
    private var planeKey: StoredDisplay? = null

    @Transient
    private var storedCache: StoredDisplay? = null

    private val effectiveLocked: Boolean get() = PlaybackPermissions.isEffectivelyLocked(effectiveMode, lockedForMe())
    private val effectiveVolume: Float get() = if (muted || focusMuted) 0f else volume

    internal var paused: Boolean = savedSettings.paused
    internal val timelineFollower = TimelineFollower(ScreenTimeline(this), CLIENT_TIMELINE_TUNING)
    internal val videoStarted: Boolean get() = (sharedFrom ?: this).media.videoStarted

    @Volatile
    internal var lastFullscreenState: FullscreenState? = null

    internal val playbackQuality: VideoQuality get() = effectiveQuality()
    internal val isWaitingForInitialTimeline: Boolean get() = stillWaitingForInitialTimeline()
    internal val mediaGeneration: Long get() = media.generationNow

    var videoUrl: String? = null; private set
    var lang: String? = null; private set

    /** The language the server announced; [lang] can be the viewer's own audio track instead. */
    val announcedLang: String get() = lastPacketLang ?: lang ?: ""
    val canSetVideoHere: Boolean get() = PlaybackPermissions.canSetVideo(ctx())
    val texture: DynamicTexture? get() = pictures.current?.rgba()
    var virtual: Boolean = false
    var customData: Map<String, ByteArray> = emptyMap()
    var isLocked: Boolean? = null
    /** The access level that counts right now; the server says Server Staff during its lockout. */
    var access: DisplayAccess? = null

    /** The display's own access level while the server-wide lockout overrides it in [access], else `null`. */
    var savedAccess: DisplayAccess? = null

    /** The display's own access level, which the menu shows and sets, also during the lockout. */
    val ownAccess: DisplayAccess? get() = savedAccess ?: access

    /** Whether the server-wide lockout keeps this viewer from controlling the display. */
    val lockedOut: Boolean get() = savedAccess != null && !isAdmin
    var loop: Boolean = true

    /**
     * Whether the display is turned on. While `false`, the screen blanks and its local
     * [MediaPlayer] is torn down (same as [retryVideo]'s reload path, run in reverse); the
     * stored [videoUrl] is untouched, so flipping this back to `true` resumes the same video
     * right where the authoritative timeline (if any) says it should be.
     */
    var powered: Boolean = true
        set(value) {
            if (field == value) return
            field = value
            if (!value) {
                LinkedPlayback.leave(this)
                val currentPlayer = media.shutdown()
                currentPlayer?.stop()
            } else {
                videoUrl?.let { url -> media.load(url, lang ?: "") }
            }
        }
    var audioRange: Int? = null

    /** The display's Queue (video URLs, in play order) as the server last sent it. */
    var queue: List<String> = emptyList()

    /** This display's Sync Group partner, or `null` when it isn't linked. */
    var linkedTo: UUID? = null

    /** The Sync Group partner's name (or short id) for the menu; blank when unlinked. */
    var linkedName: String = ""

    /**
     * Whether the server sends [queue] / [linkedTo] and accepts the menu's queue and unlink
     * packets. Older servers leave it `false`, and the menu then hides those controls.
     */
    var menuControls: Boolean = false
    var inRegion: Boolean = false
    var scheduledStartEpochMillis: Long = 0
    var scheduledAction: Int = -1
    var owner: Boolean = isLocalPlayer(ownerUuid)
    var savedTimeNanos: Long = 0

    @Volatile
    var watchParty: WatchPartySession? = null; internal set

    @Volatile
    var localWatchPartyReady: Boolean = false; internal set

    val isPaused: Boolean get() = (sharedFrom ?: this).paused
    val canControlPlayback: Boolean get() = PlaybackPermissions.canPlayPause(ctx())
    val canSeekHere: Boolean get() = PlaybackPermissions.canSeek(ctx())

    var quality: VideoQuality = VideoQuality.parse(savedSettings.quality).limited()
        set(value) {
            field = value.limited()
            val owner = sharedFrom
            if (owner == null) {
                mediaPlayer?.setQuality(effectiveQuality(field), userInitiated = qualityWriteIsViewerAction)
            } else {
                owner.reloadQuality()
            }
            persistSettings()
        }

    var muted: Boolean = savedSettings.muted

    var volume: Float = savedSettings.volume
        set(value) {
            field = value
            applyEffectiveVolume()
            persistSettings()
        }

    var brightness: Float = savedSettings.brightness
        set(value) {
            field = value.coerceIn(0f, 2f)
            media.player?.setBrightness(field)
            persistSettings()
        }

    val canSetModeHere: Boolean get() = PlaybackPermissions.canSetMode(ctx())
    val currentTimeNanos: Long get() = mediaPlayer?.getResumePositionNanos() ?: 0L
    val pos: BlockPos; get() = blockPos ?: BlockPos(x, y, z).also { blockPos = it }
    val displayMode: DisplayMode get() = popoutManager.mode
    val renderDistance: Int get() = clientRenderDistanceBlocks()
    var acousticsEnabled: Boolean = savedSettings.acousticsEnabled

    /** Which of this display's speakers the viewer listens to. Saved for each display, and starts without any. */
    var speakerLevel: SpeakerLevel = SpeakerLevel.parse(savedSettings.speakerLevel)
        set(value) {
            field = value
            Stores.settings.setSpeakerLevel(uuid, value.token)
        }

    val stored: StoredDisplay get() {
            val w = width.coerceAtLeast(1)
            val h = height.coerceAtLeast(1)
            val d = depth.coerceAtLeast(1)
            storedCache?.let { cached ->
                val b = cached.box
                if (b.minX == x && b.minY == y && b.minZ == z && b.width == w && b.height == h && b.depth == d &&
                    b.facing == facing
                ) return cached
            }
            return StoredDisplay(DisplayId(uuid), dimensionKey, DisplayBox(x, y, z, w, h, facing, d))
                .also { storedCache = it }
        }

    val box: DisplayBox get() = stored.box
    val canPopoutHere: Boolean get() = PlaybackPermissions.canPopout(ctx())
    val textureWidth: Int get() = pictures.let { it.pending?.width ?: it.width }
    val textureHeight: Int get() = pictures.let { it.pending?.height ?: it.height }

    @Volatile
    var videoContentAspect: Double = 0.0
        get() = sharedFrom.let { if (it == null) field else it.videoContentAspect }

    val isLive: Boolean get() = mediaPlayer?.isLive() == true

    @Volatile
    var isDormant: Boolean = false; private set

    val effectiveMode: PlaybackMode get() = if (watchParty != null) PlaybackMode.WATCH_PARTY else mode
    val audioTrackList: List<MediaStream> get() = mediaPlayer?.getAvailableAudioTracks() ?: []
    val currentAudioTrackUrl: String get() = mediaPlayer?.getCurrentAudioTrack() ?: ""

    var audioTrack: String = ""
        set(value) {
            field = value
            pendingAudioTrackLangRestore = null
            mediaPlayer?.setAudioTrack(value)
        }

    val subtitleTrackList: List<SubtitleTrack> get() = mediaPlayer?.getAvailableSubtitleTracks() ?: []

    var subtitleTrack: String? = null
        set(value) {
            field = value
            pendingSubtitleLangRestore = null
            mediaPlayer?.setSubtitleTrack(value)
        }

    val isVideoStarted: Boolean
        get() {
            sharedFrom?.let { return it.isVideoStarted }
            return !stillWaitingForInitialTimeline() && (hasEverRendered || mediaPlayer?.textureFilled() == true)
        }
    val isAdmin: Boolean get() = ClientState.current.isAdmin

    @Volatile
    var mediaError: DreamMediaException? = null
        get() = sharedFrom.let { if (it == null) field else it.mediaError }

    val suggestionsController = SuggestionsController()
    val defaultAccess: DisplayAccess get() = if (inRegion) DisplayAccess.REGION else DisplayAccess.DEFAULT
    val supportsRegionAccess: Boolean get() = Packets.current.serverSnapshot.hasFeature(ServerFeature.REGION_ACCESS)

    /** Whether the server accepts the Queue tab's Clear button; older servers would ignore it. */
    val supportsQueueClear: Boolean get() = Packets.current.serverSnapshot.hasFeature(ServerFeature.QUEUE_CLEAR)
    val errored: Boolean get() = mediaError != null
    // Staff access excludes the owner entirely -- same suppression as the server's
    // PlaybackContexts.of, so the UI's own "can I edit this" mirror matches the enforced one.
    private val effectiveOwner: Boolean get() = owner && access != DisplayAccess.STAFF
    val canEdit: Boolean get() = effectiveOwner || isAdmin || !effectiveLocked
    val isSync: Boolean get() = mode == PlaybackMode.SYNCED
    val canChangeQualityHere: Boolean get() = PlaybackPermissions.canChangeQuality(ctx())
    val canToggleLockHere: Boolean get() = PlaybackPermissions.canToggleLock(ctx())
    val canToggleLoopHere: Boolean get() = PlaybackPermissions.canToggleLoop(ctx())
    val canTogglePowerHere: Boolean get() = PlaybackPermissions.canTogglePower(ctx())
    val canChangeAudioRangeHere: Boolean get() = PlaybackPermissions.canChangeAudioRange(ctx())
    val canLinkHere: Boolean get() = PlaybackPermissions.canLink(ctx())
    val canStartWatchPartyHere: Boolean get() = PlaybackPermissions.canStartWatchParty(ctx())
    val canCloseWatchPartyHere: Boolean get() = PlaybackPermissions.canCloseWatchParty(ctx())
    val textureId: Identifier? get() = pictures.current?.rgbaId
    val renderType: RenderType? get() = pictures.current?.renderType
    val hasTexture: Boolean get() = (pictures.current != null)
    val isYuvTexture: Boolean get() = (pictures.current?.isYuv == true)
    val mediaPlayerDurationNanos: Long get() = mediaPlayer?.getDuration() ?: 0L
    val scrubPreviewRawUrl: String? get() = mediaPlayer?.capturedStreamRawUrl()
    val scrubPreviewSeeksByDecoding: Boolean get() = mediaPlayer?.capturedStreamSeeksByDecoding() == true
    val qualityList: List<Int> get() = mediaPlayer?.getAvailableQualities() ?: []
    val currentSubtitleLang: String? get() = mediaPlayer?.getCurrentSubtitleLang()
    val subtitlesEnabled: Boolean get() = mediaPlayer?.isSubtitlesEnabled() == true
    val currentSubtitleText: String? get() = mediaPlayer?.getCurrentSubtitleText()

    /**
     * The display whose picture is drawn on this screen: the owner of a shared player, the former owner
     * right after a split, else this one.
     */
    internal val pictureSource: DisplayScreen
        get() = sharedFrom
            ?: heldPicture?.takeIf { it.media.player != null && it.videoUrl == videoUrl && !errored }
            ?: this

    /** `true` when this display, or the one it shares a player with, is popped out. */
    internal val isPairPoppedOut: Boolean
        get() = displayMode.isPoppedOut || (sharedFrom ?: sharedTo)?.displayMode?.isPoppedOut == true

    /** The loop choice of a fullscreen overlay showing this display's player, or `null` without one. */
    internal val fullscreenLoop: Boolean?
        get() = (displayMode as? DisplayMode.Fullscreen ?: sharedTo?.displayMode as? DisplayMode.Fullscreen)?.loop

    init {
        // Ask the server for the current timeline / session; it replies only if it has one
        sendRequestSyncPacket()
    }

    /**
     * Loads a new video from [videoUrl].
     */
    fun loadVideo(videoUrl: String, lang: String) {
        if (!clientUrlOverride) Stores.settings.setUrlOverride(uuid, null, null)
        media.load(videoUrl, lang)
    }

    /**
     * Loads the video a new or restored display was announced with, and remembers that announcement, so the
     * server repeating it a second later doesn't load the same video again (#203). It starts unpaused: a display
     * without saved settings counts as paused and would stay on its loading bar.
     */
    fun loadAnnouncedVideo(videoUrl: String, lang: String) {
        lastPacketLang = lang
        paused = false
        loadVideo(videoUrl, Stores.settings.getSettings(uuid).audioTrackLang ?: lang)
    }

    /**
     * Re-attempts current video after failure.
     */
    fun retryVideo() {
        sharedFrom?.let { return it.retryVideo() }
        val url = videoUrl ?: return
        media.load(url, lang ?: "")
    }

    /**
     * Requests a server-authoritative video change from a picked suggestion.
     */
    fun playSuggestedVideo(videoUrl: String, lang: String): Boolean {
        if (!canSetVideoHere) return false
        clientUrlOverride = false
        Stores.settings.setUrlOverride(uuid, null, null)
        DreamDisplaysInit.sendPacket(SetVideo(uuid, videoUrl, lang))
        return true
    }

    /**
     * Stops the media player, releases GPU texture, closes any popout, and closes
     * the display menu if open.
     */
    fun unregister() {
        captureReplayCache()
        popoutManager.unregister(mediaPlayer)
        LinkedPlayback.release(this)
        heldPicture = null
        val currentPlayer = media.shutdown()
        currentPlayer?.stop()

        textureResource.releaseAsync()
        previewFrameCache?.closeAsync()
        previewFrameCache = null
        subtitleOverlayCache?.dispose()
        subtitleOverlayCache = null
        failedLoadOverlayCache?.dispose()
        failedLoadOverlayCache = null

        val mc = Minecraft.getInstance()
        val screen = Screens.currentScreen(mc)
        if (screen is DisplayMenu && screen.displayScreen === this) screen.onClose()
    }

    /**
     * Copies the queue and Sync Group fields the display menu shows from [packet].
     */
    fun applyMenuData(packet: DisplayInfo) {
        menuControls = packet.menuControls
        queue = if (packet.menuControls) packet.queue else emptyList()
        linkedTo = packet.linkedTo.takeIf { packet.menuControls && it != ZERO_UUID }
        linkedName = if (linkedTo != null) packet.linkedName else ""
    }

    /**
     * Updates position, dimensions, and video URL from an incoming [DisplayInfo] packet.
     */
    fun updateData(packet: DisplayInfo) {
        virtual = packet.virtual
        customData = acceptedCustomData(packet)
        x = packet.x
        y = packet.y
        z = packet.z
        blockPos = null
        facing = FacingUtil.fromPacket(packet.facing.toByte()).toDisplayFacing()
        rotation = DisplayRotation.fromQuarterTurns(packet.rotation)
        width = packet.width
        height = packet.height
        depth = packet.depth.coerceAtLeast(1)
        conforming = packet.conforming

        mode = if (packet.mode == PlaybackMode.LOCAL.wire && packet.isSync) PlaybackMode.SYNCED
        else PlaybackMode.fromWire(packet.mode)

        qualityCap = packet.qualityCap
        isLocked = packet.isLocked
        access = DisplayAccess.fromWire(packet.access)
        savedAccess = packet.savedAccess.takeIf { it >= 0 }?.let(DisplayAccess::fromWire)
        loop = packet.loop
        powered = packet.powered
        audioRange = packet.audioRange.takeIf { it > 0 }
        applyMenuData(packet)
        inRegion = packet.inRegion
        viewerInRegion = packet.viewerInRegion
        scheduledStartEpochMillis = packet.scheduledStartEpochMillis
        scheduledAction = packet.scheduledAction
        owner = isLocalPlayer(packet.ownerId)

        if (videoUrl != packet.url || lastPacketLang != packet.lang) {
            val previousUrl = videoUrl
            lastPacketLang = packet.lang
            if (clientUrlOverride && canSetVideoHere) return
            if (clientUrlOverride) {
                clientUrlOverride = false
                Stores.settings.setUrlOverride(uuid, null, null)
            }

            val ds = Stores.settings.getSettings(uuid)
            val override = ds.urlOverride

            if (!override.isNullOrEmpty() && canSetVideoHere) {
                clientUrlOverride = true
                val overrideLang = ds.langOverride ?: packet.lang
                paused = false
                if (override != previousUrl) savedTimeNanos = 0L
                loadVideo(override, overrideLang)
                return
            } else if (!override.isNullOrEmpty()) {
                Stores.settings.setUrlOverride(uuid, null, null)
            }

            paused = false
            if (packet.url != previousUrl) savedTimeNanos = 0L
            loadVideo(packet.url, ds.audioTrackLang ?: packet.lang)
            sendRequestSyncPacket()
        }
    }

    /**
     * Applies the authoritative server timeline: matches pause state and corrects drift.
     */
    fun updateData(packet: DisplaySync) {
        if (watchParty != null) return
        val now = System.nanoTime()
        sharedFrom?.let { owner ->
            // The owner gets its own copy of the pair's clock. Only when it is too far from the player for
            // the server to send that does this display's copy steer the shared player.
            val silent = owner.lastSyncNanos == 0L || now - owner.lastSyncNanos > OWNER_SYNC_SILENCE_NANOS
            if (silent && owner.videoUrl == videoUrl) {
                owner.timelineFollower.apply(packet.currentTimeMs, packet.serverTimeMs, packet.isPaused, packet.loop)
            }
            return
        }
        lastSyncNanos = now
        timelineFollower.apply(packet.currentTimeMs, packet.serverTimeMs, packet.isPaused, packet.loop)
    }

    /**
     * Applies watch-party snapshot: tracks session, loads host video, follows timeline.
     */
    fun updateWatchParty(packet: WatchPartyState) {
        if (packet.sessionId.isEmpty()) {
            watchParty = null
            localWatchPartyReady = false
            sendRequestSyncPacket() // Pull the base-mode timeline back
            return
        }
        if (watchParty?.sessionId != packet.sessionId) localWatchPartyReady = false
        val localId = Minecraft.getInstance().player?.gameProfile?.id
        val state = WatchPartySessionState.fromWire(packet.state)
        watchParty = WatchPartySession(
            sessionId = packet.sessionId,
            state = state,
            isHost = localId != null && localId == packet.hostId,
            hostName = packet.hostName,
            readyCount = packet.readyCount,
            nearbyCount = packet.nearbyCount,
            positionMs = packet.positionMs,
            // Both stamps are server-time, so this is immune to client / server wall-clock skew
            countdownRemainingMs = (packet.countdownStartEpochMs - packet.serverTimeMs)
                .takeIf { state == WatchPartySessionState.COUNTDOWN && it > 0 },
        )

        // A party runs on its own clock, so this display needs its own player for it
        val needsPlayer = LinkedPlayback.split(this)

        if (packet.url.isNotEmpty() && packet.url != videoUrl) loadVideo(packet.url, packet.lang)
        else if (needsPlayer) retryVideo()

        when (state) {
            WatchPartySessionState.PLAYING, WatchPartySessionState.PAUSED ->
                timelineFollower.apply(packet.positionMs, packet.serverTimeMs, packet.paused, loop = false)

            else -> if (!isPaused && videoStarted) applyServerPaused(true)
        }
    }

    /**
     * User intent to pause / resume: applied locally for instant feedback and
     * emitted upstream per mode.
     */
    fun setPaused(paused: Boolean) {
        if (!canControlPlayback) return
        applyPausedLocal(paused)
        emitPlaybackIntent(if (paused) PlaybackAction.PAUSE else PlaybackAction.PLAY)
    }

    /**
     * Seeks [seconds] seconds relative to the current playback position
     * (negative = backward).
     */
    fun seekVideoRelative(seconds: Double) {
        if (!canSeekHere) return
        val mp = mediaPlayer ?: return
        if (mp.canSeek()) mp.seekRelative(seconds)
    }

    /**
     * Seeks to [ms] and fires the seek event so [afterSeek] emits the intent upstream.
     */
    fun seekToMillis(ms: Long) {
        if (!canSeekHere) return
        val mp = mediaPlayer ?: return
        if (mp.canSeek()) mp.seekTo(ms * 1_000_000L, true)
    }

    /**
     * Sets the quality to [value].
     */
    fun setQualityByViewer(value: VideoQuality) {
        qualityWriteIsViewerAction = true
        try {
            quality = value
        } finally {
            qualityWriteIsViewerAction = false
        }
    }

    /**
     * Mutes or unmutes the screen; no-op if already in the requested state.
     */
    fun mute(status: Boolean) {
        if (muted == status) return
        muted = status
        applyEffectiveVolume()
        persistSettings()
    }

    /**
     * Applies temporary focus mute without changing the user's persisted
     * mute setting.
     */
    fun setFocusMuted(status: Boolean) {
        if (focusMuted == status) return
        focusMuted = status
        applyEffectiveVolume()
    }

    /**
     * Switches the persistent base mode.
     */
    fun requestMode(newMode: PlaybackMode) {
        if (!canSetModeHere) return
        if (PlaybackMode.isBaseMode(newMode)) {
            DreamDisplaysInit.sendPacket(SetMode(uuid, newMode.wire, currentTimeNanos / 1_000_000L))
        }
    }

    /**
     * Starts a watch party here with the current (or given) video;
     * the local player becomes host.
     */
    fun startWatchParty(url: String = videoUrl ?: "", lang: String = this.lang ?: "") =
        watchPartyCommands.start(url, lang)

    /**
     * Marks the local player ready / not-ready in the active watch party.
     */
    fun setWatchPartyReady(ready: Boolean) = watchPartyCommands.setReady(ready)

    /**
     * Host action: starts the countdown for the active watch party.
     */
    fun beginWatchParty() = watchPartyCommands.begin()

    /**
     * Host action: restarts an ended watch party from preparation.
     */
    fun restartWatchParty() = watchPartyCommands.restart()

    /**
     * Host action: ends the active watch party (freezes on the final frame).
     */
    fun endWatchParty() = watchPartyCommands.end()

    /**
     * Closes the watch party, handing the display back to its base mode
     * (host / owner / admin).
     */
    fun closeWatchParty() = watchPartyCommands.close()

    /**
     * Seeks to the saved playback position after reconnection;
     * only meaningful for Local displays.
     */
    fun restoreSavedTime() {
        if (mode != PlaybackMode.LOCAL) return
        val mp = mediaPlayer ?: return
        if (abs(mp.getCurrentTime() - savedTimeNanos) <= RESTORE_SEEK_TOLERANCE_NS) return
        if (savedTimeNanos > 0) mp.seekTo(savedTimeNanos, false)
    }

    /**
     * Stages new-resolution texture; live frame renders until first
     * new frame (render thread only).
     */
    fun beginQualityHandoff() {
        if (sharedFrom != null) return
        textureResource.allocatePending(width, height, parseQualityOrDefault())
    }

    /**
     * Drops any staged quality-handoff texture (e.g. when a full session
     * restart supersedes it).
     */
    fun cancelQualityHandoff() {
        textureResource.discardPendingAsync()
    }

    /**
     * Pushes the current quality setting to the media player.
     */
    fun reloadQuality() {
        if (sharedFrom != null) return
        mediaPlayer?.setQuality(VideoQuality.Fixed(effectiveQuality().targetHeight ?: DEFAULT_QUALITY))
    }

    /**
     * Called every game tick to update distance-based volume attenuation from [pos].
     */
    fun tick(pos: BlockPos) {
        if (sharedFrom != null) {
            // The owner's tick covers the shared player: sound, quality steps and the load timeout
            publishStartedFlip()
            return
        }
        chooseSoundSource(pos)
        val source = soundSource
        val pairPlane = pairPlane()
        val distance = if (pairPlane != null) getPairDistance(pos) else source.getDistanceToScreen(pos)
        val maxRadius = source.maxAudibleRadius()
        mediaPlayer?.tick(source.flatDistance(distance, maxRadius), maxRadius)
        checkLoadTimeout()
        restoreAudioTrackIfPending()
        restoreSubtitleTrackIfPending()
        publishStartedFlip()
        if (isPairPoppedOut) {
            if (distanceQuality.reset()) reloadQuality()
        } else {
            updateDistanceQuality((getPairDistance(pos) / renderDistance.coerceAtLeast(1)).toFloat())
        }
        if (ClientState.current.config.audioAcoustics == AcousticQuality.OFF) return
        val plane = pairPlane ?: source.sourcePlane()
        if (soundsAsPair != (pairPlane != null)) {
            soundsAsPair = pairPlane != null
            source.acousticTracker.onPlaneChanged()
        }
        // The 3D path has its own distance falloff and never sees the legacy attenuation, so the
        // display's Audio range (and this viewer's max audible radius) is applied here as a cap.
        val rangeGain = AudioRangeGain.of(distance, maxRadius).toFloat()
        val listener = CameraListener.currentPose(Minecraft.getInstance())
        val allAround = source.speakerLevel == SpeakerLevel.ADVANCED
        val balance = source.speakerBalance(listener, maxRadius)
        val probed = source.acousticTracker.update(
            tier = ClientState.current.config.audioAcoustics,
            enabled = !source.displayMode.isPoppedOut && source.acousticsEnabled,
            silent = source.muted || source.focusMuted || source.volume <= 0f || (rangeGain <= 0f && balance.speakers.isEmpty()),
            distance = distance,
        ) { source.resolveProbe(plane) }
        DreamServices.registry.getOrNull(CoreServices.ACOUSTICS)?.updateSource(
            uuid,
            SourceAcousticState(
                plane = plane,
                userVolume = source.volume * rangeGain,
                muted = source.muted || source.focusMuted,
                bypassSpatial = source.displayMode.isPoppedOut,
                acousticsEnabled = source.acousticsEnabled,
                environment = probed,
                speakers = source.speakerTracker.update(
                    balance.speakers, listener, source.volume, behindCue = allAround,
                ),
                screenGain = balance.screenGain,
                screenMono = balance.screenMono,
                allAround = allAround && balance.speakers.isNotEmpty(),
                screenLeft = if (allAround) balance.screenLeft else 1f,
                screenRight = if (allAround) balance.screenRight else 1f,
                // The screen is the center speaker, except near the end of its range and behind a wall.
                centerToScreen = if (!allAround) 0f
                else (rangeGain * 4f).coerceAtMost(1f) * (1f - probed.occlusion.coerceIn(0f, 1f)),
            ),
        )
    }

    /**
     * Whether this display can have speakers. Linked displays stay without them: speakers belong to one
     * display, and the sound of a shared player to two.
     */
    internal val canHaveSpeakers: Boolean get() = linkedTo == null && sharedFrom == null && sharedTo == null

    /**
     * The add-on with this display's speakers, or `null` when none may play: a popped-out display has no place
     * in the world, and some can't have speakers at all ([canHaveSpeakers]).
     */
    private fun worldSpeakers(): WorldSpeakers? =
        WorldSpeakers.current.takeIf { !displayMode.isPoppedOut && canHaveSpeakers }

    /**
     * How the screen and its speakers share the sound right now.
     */
    private fun speakerBalance(listener: ListenerPose, maxRadius: Double): SpeakerBalance {
        val speakers = worldSpeakers()
        val level = speakerLevel
        if (speakers == null || !acousticsEnabled || level == SpeakerLevel.STANDARD) return SpeakerBalance.SCREEN_ONLY
        val allAround = level == SpeakerLevel.ADVANCED
        val balance = speakers.mix(uuid, listener.x, listener.y, listener.z, rear = allAround) { AudioRangeGain.of(it, maxRadius) }
        return if (allAround) balance.allAround() else balance
    }

    /**
     * The distance that decides how loud this display is with 3D audio off. That sound has no direction, so
     * a speaker plays exactly what the screen plays: whichever is closer counts. [toScreen] without speakers.
     */
    private fun flatDistance(toScreen: Double, maxRadius: Double): Double {
        val flat = ClientState.current.config.audioAcoustics == AcousticQuality.OFF || !acousticsEnabled
        if (!flat) return toScreen
        val speakers = worldSpeakers() ?: return toScreen
        val listener = CameraListener.currentPose(Minecraft.getInstance())
        return speakers.mix(uuid, listener.x, listener.y, listener.z, rear = true) { AudioRangeGain.of(it, maxRadius) }
            .nearest(toScreen, listener.x, listener.y, listener.z)
    }

    /**
     * Gives up on a video that never shows a picture: after [LOAD_TIMEOUT_NANOS] of loading (playing, powered,
     * no frame yet) the player is stopped and the display shows "Failed to load" with a timeout reason, instead
     * of the loading bar running forever. Paused time and tool downloads on the first launch don't count, and a gap
     * in ticks (out of range, world paused) restarts the wait rather than failing the moment ticks resume.
     */
    private fun checkLoadTimeout() {
        val now = System.nanoTime()
        val waiting = mediaPlayer != null && powered && !paused && !errored && !isVideoStarted &&
            !SourceLoader.isInstalling
        if (!waiting || now - loadWaitLastTickNanos > LOAD_WAIT_TICK_GAP_NANOS) loadWaitStartNanos = 0L
        loadWaitLastTickNanos = now
        if (!waiting) return
        if (loadWaitStartNanos == 0L) {
            loadWaitStartNanos = now
            return
        }
        if (now - loadWaitStartNanos < LOAD_TIMEOUT_NANOS) return
        loadWaitStartNanos = 0L
        val seconds = LOAD_TIMEOUT_NANOS / 1_000_000_000L
        logger.warn(
            "Display {} showed no picture after {} s of loading {} (player: {}); giving up.",
            uuid, seconds, videoUrl, mediaPlayer?.stateName,
        )
        mediaError = DreamMediaException.Timeout("The video didn't start within $seconds seconds.")
        media.shutdown()?.stop()
    }

    /**
     * Called after a user-initiated seek completes; emits the seek intent
     * upstream per mode.
     */
    fun afterSeek() {
        // On a shared player the seek may come from the menu of either display
        val from = if (canSeekHere) this else sharedTo?.takeIf { it.canSeekHere } ?: return
        from.emitPlaybackIntent(PlaybackAction.SEEK)
    }

    /**
     * Called after a looping video started over by itself; see [LoopRestart].
     */
    fun afterLoopRestart() {
        if (LoopRestart.movesServerClock(effectiveMode, loop)) afterSeek()
    }

    /**
     * Where a looping video that just ended starts over; see [TimelineFollower.nextLoopStart].
     */
    fun nextLoopStart(): LoopStart =
        if (LoopRestart.movesServerClock(effectiveMode, loop)) LoopStart.NOW else timelineFollower.nextLoopStart()

    /**
     * Attaches or clears the menu preview raw-frame sink on the current player.
     */
    fun setPreviewFrameSink(sink: ((ByteBuffer, Int, Int, UploadPixelFormat) -> Unit)?) {
        previewSink = if (sink == null) null else { buf, w, h, fmt -> sink(buf, w, h, fmt.toUploadFormat()) }
        mediaPlayer?.setPreviewSink(previewSink)
    }

    /**
     * Allocates (or reallocates) the GPU texture and render type for
     * the current quality setting.
     */
    fun createTexture() {
        if (sharedFrom != null) return
        hasEverRendered = false
        firstFrameNanos = 0L
        textureResource.allocate(width, height, parseQualityOrDefault())
    }

    /**
     * Uploads the latest decoded frame to the GPU texture(s).
     *
     * Called on the render thread once per frame.
     */
    fun fitTexture() {
        val shown = pictureSource
        if (shown !== this) shown.fitTexture()
        if (sharedFrom != null) return
        val mp = mediaPlayer ?: return
        frameUploader.upload(mp, textureResource, onRendered)
    }

    /**
     * Uploads the latest decoded frame to the GPU texture(s) if a new frame is pending.
     */
    fun fitTextureWhileHidden() {
        if (sharedFrom == null && textureResource.pending != null) fitTexture()
    }

    /**
     * @return `true` if the block [pos] is one of the screen's blocks.
     */
    fun isInScreen(pos: BlockPos): Boolean = box.contains(pos.x, pos.y, pos.z)

    /**
     * @return the shortest Euclidean distance from [pos] to the screen's blocks,
     * where they really are.
     */
    fun getDistanceToScreen(pos: BlockPos): Double =
        if (virtual) box.distanceTo(pos.x, pos.y, pos.z) else MovedDisplays.distance(stored, pos)

    /**
     * [getDistanceToScreen] for the display and the one it shares a player with, whichever is nearer:
     * the two load, unload and count against the display limit as one.
     */
    internal fun getPairDistance(pos: BlockPos): Double {
        val own = getDistanceToScreen(pos)
        val partner = sharedFrom ?: sharedTo ?: return own
        return minOf(own, partner.getDistanceToScreen(pos))
    }

    /**
     * Returns true if the media player is ready and the stream supports seeking.
     */
    fun canSeek(): Boolean = mediaPlayer?.canSeek() == true

    /**
     * Runs [action] once the current media player is initialized;
     * guards against stale generations.
     */
    fun waitForMFInit(action: () -> Unit) = media.whenInitialized(action)

    /**
     * Renders frame to popout; call after all Minecraft / mod rendering
     * to avoid GL-context corruption.
     */
    fun renderPopout() {
        popoutManager.renderFrame()
    }

    /**
     * Opens or focuses the `GLFW` window mode.
     */
    fun activateWindowMode() {
        if (!canPopoutHere) return
        val mp = mediaPlayer ?: return
        popoutManager.activateWindowMode(mp, textureWidth, textureHeight) { videoContentAspect }
    }

    /**
     * Shows the in-game picture-in-picture overlay at [corner].
     */
    fun activatePipMode(corner: PipCorner = PipCorner.BOTTOM_RIGHT) {
        if (!canPopoutHere) return
        val mp = mediaPlayer ?: return
        popoutManager.activatePipMode(mp, corner) { videoContentAspect }
    }

    /**
     * Closes whichever popout mode is active.
     */
    fun deactivatePopout() {
        popoutManager.deactivate(mediaPlayer)
    }

    /**
     * Shows this display's video as a fullscreen overlay in [mode].
     */
    fun activateFullscreenMode(
        mode: FullscreenMode = FullscreenMode.STANDARD,
        forced: Boolean = false,
        sessionId: String? = null,
        loop: Boolean = false,
    ) {
        if (!canPopoutHere && !forced) return
        val mp = mediaPlayer ?: return
        popoutManager.activateFullscreenMode(mp, mode, forced, sessionId, loop) { videoContentAspect }
    }

    /**
     * Closes the fullscreen overlay, keeping other popout surfaces alive.
     */
    fun deactivateFullscreen() {
        popoutManager.deactivateFullscreen(mediaPlayer)
    }

    /**
     * Swaps fullscreen to non-interactive picture-in-picture mode.
     */
    fun minimizeFullscreenToPip() {
        popoutManager.minimizeFullscreenToPip(mediaPlayer, interactive = false)
    }

    /**
     * Whether this display can be parked warm when it leaves render distance.
     */
    fun canWarmPark(): Boolean =
        mode == PlaybackMode.LOCAL && watchParty == null && !isLive && mediaPlayer?.canPark() == true

    /**
     * Parks the display warm.
     */
    fun goDormant() {
        if (isDormant) return
        mediaPlayer?.park()
        dormantSinceNanos = System.nanoTime()
        isDormant = true
    }

    /**
     * Wakes a [goDormant] display.
     */
    fun wake() {
        if (!isDormant) return
        mediaPlayer?.unpark()
        isDormant = false
    }

    /**
     * `true` once a dormant display has sat parked longer than [ttlNanos]
     * (caller then tears it down).
     */
    fun dormantExpired(ttlNanos: Long): Boolean = isDormant && System.nanoTime() - dormantSinceNanos > ttlNanos

    /**
     * Monotonic timestamp when this display entered full warm park,
     * or [Long.MAX_VALUE] when active.
     */
    fun dormantSinceNanos(): Long = if (isDormant) dormantSinceNanos else Long.MAX_VALUE

    /**
     * Approximate GPU texture bytes held by this display,
     * including staged quality-handoff textures.
     */
    fun estimatedTextureBytes(): Long = textureResource.estimatedBytes()

    /**
     * Primes the player to begin at [positionNanos] so the first frame lands
     * on the synced position.
     */
    internal fun primeTimelineStart(positionNanos: Long) {
        mediaPlayer?.primeStartPosition(positionNanos.coerceAtLeast(0L))
    }

    /**
     * Clears the initial-timeline gate so the video may render.
     */
    internal fun markInitialTimelineReady() {
        waitingForInitialTimeline = false
        waitingSinceNanos = 0L
    }

    /**
     * Forces the pause state and starts playback; used by the sync controller
     * before the video has started.
     */
    internal fun beginPlaybackPaused(desiredPaused: Boolean) {
        paused = desiredPaused
        media.start()
    }

    /**
     * Applies the server's pause state without emitting any upstream intent
     * (timeline-follower path).
     */
    internal fun applyServerPaused(paused: Boolean) = applyPausedLocal(paused)

    /**
     * True if the media player's playback clock is currently advancing.
     */
    internal fun isClockRunning(): Boolean = mediaPlayer?.isClockRunning() == true

    /**
     * Seeks to an absolute position [nanos] without firing the sync event
     * (used for incoming sync packets).
     */
    internal fun seekVideoTo(nanos: Long) {
        val mp = mediaPlayer ?: return
        if (mp.canSeek()) mp.seekTo(nanos, false)
    }

    /**
     * Drops the rendered frame so the screen fades in at the first timeline position after a load.
     */
    internal fun clearRenderedFrameForTimeline() {
        hasEverRendered = false
        firstFrameNanos = 0L
        mediaPlayer?.clearFrame()
    }

    /**
     * Marks a local VOD as finished without emitting playback commands upstream;
     * also auto-closes a non-looping fullscreen overlay.
     */
    internal fun onPlaybackEnded(positionNanos: Long) {
        for (screen in listOfNotNull(this, sharedTo)) {
            val shown = screen.displayMode
            if (shown is DisplayMode.Fullscreen && !shown.loop) screen.deactivateFullscreen()
        }

        if (effectiveMode != PlaybackMode.LOCAL) return
        savedTimeNanos = positionNanos.coerceAtLeast(0L)
        if (paused) return
        paused = true
        persistSettings()
    }

    /**
     * Records the new [videoUrl] and [lang] when the media controller swaps players.
     */
    internal fun onVideoSwapped(videoUrl: String, lang: String) {
        this.videoUrl = videoUrl
        this.lang = lang
        waitingForInitialTimeline = requiresServerTimeline()
        waitingSinceNanos = if (waitingForInitialTimeline) System.nanoTime() else 0L
        pendingAudioTrackLangRestore = savedSettings.audioTrackLang
        pendingSubtitleLangRestore = savedSettings.subtitleTrackLang.takeIf { savedSettings.subtitlesEnabled }
    }

    /**
     * Applies effective volume (0 if muted/unfocused, else user volume).
     */
    internal fun applyEffectiveVolume() {
        sharedFrom?.let { return it.applyEffectiveVolume() }
        mediaPlayer?.setVolume(soundSource.effectiveVolume)
    }

    /**
     * Primes player volume before prelude audio to avoid blast on return.
     */
    internal fun primeNewPlayerVolume(mp: MediaPlayer) {
        val player = Minecraft.getInstance().player ?: return
        val pos = player.blockPosition()
        chooseSoundSource(pos)
        val source = soundSource
        val distance = if (pairPlane() != null) getPairDistance(pos) else source.getDistanceToScreen(pos)
        val maxRadius = source.maxAudibleRadius()
        mp.primeVolume(source.effectiveVolume, source.flatDistance(distance, maxRadius), maxRadius)
    }

    /**
     * Sizes the GPU texture buffers for the current dimensions and quality before
     * the first frame.
     */
    internal fun prepareTextureDimensions() {
        textureResource.prepareDimensions(width, height, parseQualityOrDefault())
    }

    /**
     * First-frame fade-in progress (0..1 eased); 1 = no fade or replay reappear.
     */
    internal fun appearProgress(): Float {
        val start = firstFrameNanos
        if (start == 0L || mediaPlayer?.isResumingFromReplay() == true) return 1f
        val dt = System.nanoTime() - start
        if (dt >= APPEAR_FADE_NANOS) return 1f
        val t = (dt.toFloat() / APPEAR_FADE_NANOS).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t) // Smoothstep
    }

    /**
     * The display's persistent preview texture, created on first use and
     * released in [unregister].
     */
    internal fun previewFrameTexture(): PreviewFrameTexture =
        previewFrameCache ?: PreviewFrameTexture(uuid).also { previewFrameCache = it }

    /**
     * Subtitle overlay texture.
     */
    internal fun subtitleOverlayTexture(): SubtitleOverlayTexture =
        subtitleOverlayCache ?: SubtitleOverlayTexture().also { subtitleOverlayCache = it }

    /**
     * The "Failed to load" text drawn on the screen while its video has failed; same rasterizer as subtitles.
     */
    internal fun failedLoadOverlayTexture(): SubtitleOverlayTexture =
        failedLoadOverlayCache ?: SubtitleOverlayTexture().also { failedLoadOverlayCache = it }

    /**
     * Re-attaches the popout sink chain to a freshly created [player].
     */
    internal fun attachPopout(player: MediaPlayer) {
        popoutManager.attachTo(player) { videoContentAspect }
        sharedTo?.let { partner -> partner.popoutManager.attachTo(player) { partner.videoContentAspect } }
    }

    /**
     * Connects this display's popout surfaces to [player]. A shared player has one sink for both
     * displays, so each keeps its own part here and the owner joins them.
     */
    internal fun setPopoutSink(player: MediaPlayer, sink: ((ByteBuffer, Int, Int, FramePixelFormat) -> Unit)?) {
        popoutSink = sink
        val owner = sharedFrom ?: this
        if (player === owner.media.player) owner.wirePopoutSinks() else player.setPopoutSink(sink)
    }

    private fun wirePopoutSinks() {
        val player = media.player ?: return
        val own = popoutSink
        val partner = sharedTo?.popoutSink
        player.setPopoutSink(
            if (own == null || partner == null) own ?: partner
            else { buf, w, h, format -> own(buf, w, h, format); partner(buf, w, h, format) },
        )
    }

    /**
     * Shows [owner]'s player on this display from now on. This display's own player must already be
     * shut down. Client thread only; see [LinkedPlayback].
     */
    internal fun shareFrom(owner: DisplayScreen) {
        heldPicture = null
        mediaError = null
        timelineFollower.reset()
        sharedFrom = owner
        owner.sharedTo = this
        owner.soundFromPartner = false
        textureResource.releaseAsync()
        owner.media.player?.let { player ->
            popoutManager.attachTo(player) { videoContentAspect }
            previewSink?.let(player::setPreviewSink)
        }
        owner.applyEffectiveVolume()
    }

    /**
     * Ends [shareFrom] and returns the former owner. The caller starts a player here if one is needed;
     * with [holdPicture] the owner's picture stays up until that player shows its first one.
     */
    internal fun endSharing(holdPicture: Boolean): DisplayScreen? {
        val owner = sharedFrom ?: return null
        if (previewSink != null) owner.media.player?.setPreviewSink(owner.previewSink)
        val aspect = owner.videoContentAspect
        splitPositionNanos = if (owner.videoUrl == videoUrl) owner.currentTimeNanos else 0L
        sharedFrom = null
        owner.sharedTo = null
        owner.soundFromPartner = false
        paused = owner.paused
        videoContentAspect = aspect
        hasEverRendered = false
        firstFrameNanos = 0L
        heldPicture = owner.takeIf { holdPicture }
        owner.wirePopoutSinks()
        owner.applyEffectiveVolume()
        return owner
    }

    /**
     * Starts this display's own player for its current video, in step with the server.
     */
    internal fun startOwnPlayer() {
        if (!powered) return
        val url = videoUrl?.takeIf { it.isNotEmpty() } ?: return
        media.load(url, lang ?: "")
        // Until the server's timeline arrives; without it the video started over at its first picture
        primeTimelineStart(splitPositionNanos)
        splitPositionNanos = 0L
        sendRequestSyncPacket()
    }

    /**
     * Takes a one-shot replay bootstrap matching [url] and this screen's saved restore position.
     */
    internal fun takeReplayBootstrap(url: String): MediaPlayer.ReplayBootstrap? {
        if (mode != PlaybackMode.LOCAL || watchParty != null || savedTimeNanos <= 0L) return null
        return ReplayCache.take(uuid, url, savedTimeNanos)
    }

    private fun persistSettings() {
        Stores.settings.updateSettings(uuid, volume, quality, brightness, muted, paused)
        LiveDisplays.current.recordScreen(this)
    }

    private fun requiresServerTimeline(): Boolean =
        mode == PlaybackMode.SYNCED || mode == PlaybackMode.BROADCAST || watchParty != null

    private fun sendRequestSyncPacket() {
        DreamDisplaysInit.sendPacket(RequestSync(uuid))
    }

    private fun applyPausedLocal(paused: Boolean) {
        sharedFrom?.let { return it.applyPausedLocal(paused) }
        if (!videoStarted) {
            this.paused = paused
            LiveDisplays.current.recordScreen(this)
            waitForMFInit { media.start() }
            return
        }
        if (this.paused == paused) return
        this.paused = paused
        if (paused) mediaPlayer?.pause() else mediaPlayer?.play()
        persistSettings()
    }

    private fun emitPlaybackIntent(action: PlaybackAction, positionMs: Long = currentTimeNanos / 1_000_000L) {
        when (effectiveMode) {
            PlaybackMode.SYNCED -> DreamDisplaysInit.sendPacket(PlaybackCommand(uuid, action.wire, positionMs))
            PlaybackMode.WATCH_PARTY -> if (watchParty?.isHost == true)
                DreamDisplaysInit.sendPacket(WatchPartyControl(uuid, action.toWatchPartyAction().wire, positionMs))

            else -> {}
        }
    }

    private fun PlaybackAction.toWatchPartyAction(): WatchPartyAction = when (this) {
        PlaybackAction.PLAY -> WatchPartyAction.RESUME
        PlaybackAction.PAUSE -> WatchPartyAction.PAUSE
        PlaybackAction.SEEK -> WatchPartyAction.SEEK
        PlaybackAction.RESTART -> WatchPartyAction.RESTART
    }

    private fun restoreAudioTrackIfPending() {
        val wanted = pendingAudioTrackLangRestore ?: return
        val tracks = audioTrackList
        if (tracks.isEmpty()) return
        val match = tracks.firstOrNull { it.audioIdentity == wanted }
        pendingAudioTrackLangRestore = null
        if (match != null && match.url != currentAudioTrackUrl) audioTrack = match.url
    }

    private fun restoreSubtitleTrackIfPending() {
        val wanted = pendingSubtitleLangRestore ?: return
        val tracks = subtitleTrackList
        if (tracks.isEmpty()) return
        val match = tracks.firstOrNull { it.lang == wanted }
        pendingSubtitleLangRestore = null
        if (match != null) subtitleTrack = match.lang
    }

    private fun stillWaitingForInitialTimeline(): Boolean {
        sharedFrom?.let { return it.stillWaitingForInitialTimeline() }
        if (waitingForInitialTimeline && waitingSinceNanos != 0L &&
            System.nanoTime() - waitingSinceNanos > WAITING_FOR_TIMELINE_TIMEOUT_NANOS
        ) {
            markInitialTimelineReady()
        }
        return waitingForInitialTimeline
    }

    private fun publishStartedFlip() {
        val started = isVideoStarted
        if (started == publishedVideoStarted) return
        publishedVideoStarted = started
        LiveDisplays.current.recordScreen(this)
    }

    private fun markRendered() {
        // No fade-in over a picture that was held through a split
        if (!hasEverRendered) firstFrameNanos = if (heldPicture == null) System.nanoTime() else 0L
        hasEverRendered = true
        heldPicture = null
    }

    /**
     * Picks which display of a pair on one player the sound comes from; see [SharedPlayback.movesVoice].
     */
    private fun chooseSoundSource(pos: BlockPos) {
        val partner = sharedTo ?: return
        fun voice(screen: DisplayScreen) = SharedPlayback.Voice(
            distance = screen.getDistanceToScreen(pos),
            silent = screen.muted || screen.volume <= 0f,
            poppedOut = screen.displayMode.isPoppedOut,
        )
        val current = soundSource
        if (!SharedPlayback.movesVoice(voice(current), voice(if (current === this) partner else this))) return
        soundFromPartner = !soundFromPartner
        applyEffectiveVolume()
    }

    private fun maxAudibleRadius(): Double = if (displayMode.isPoppedOut) {
        Double.MAX_VALUE
    } else {
        // The display's own audioRange only ever narrows this viewer's own cap -- it never lets
        // a display's audio reach farther than this client's own render-distance-derived ceiling.
        minOf(audioRange?.toDouble() ?: Double.MAX_VALUE, audibleRadius())
    }

    /**
     * The smallest Audio range that lets a viewer near the screen hear its speakers well, or `null` when the display's
     * own range is enough or not set. A speaker's sound starts to fade at half the range.
     */
    internal fun missingAudioRange(): Int? {
        val range = audioRange ?: return null
        if (!canHaveSpeakers) return null
        val farthest = WorldSpeakers.current?.ofDisplay(uuid).orEmpty()
            .maxOfOrNull { getDistanceToScreen(BlockPos(it.x, it.y, it.z)) } ?: return null
        val wanted = ceil(farthest * 1.5).toInt().coerceIn(AudioRange.MIN, AudioRange.MAX)
        return wanted.takeIf { range < it }
    }

    private fun effectiveQuality(requested: VideoQuality = wantedQuality()): VideoQuality {
        val base = if (qualityCap > 0) VideoQuality.Fixed(qualityCap) else requested
        return distanceQuality.apply(base).limited()
    }

    // A popped-out display can carry its own quality (a server's fullscreen session sets one)
    private fun wantedQuality(): VideoQuality =
        sharedTo?.takeIf { it.displayMode.isPoppedOut && !displayMode.isPoppedOut }?.quality ?: quality

    private fun parseQualityOrDefault(): Int = effectiveQuality().targetHeight ?: DEFAULT_QUALITY

    private fun updateDistanceQuality(fraction: Float) {
        if (distanceQuality.update(fraction)) reloadQuality()
    }

    private fun sourcePlane(): SourcePlane {
        MovedDisplays.screenTransform(this, MovedDisplays.partialTick())
            ?.let { return MovedDisplays.sourcePlane(this, it) }
        val key = stored
        cachedPlane?.takeIf { planeKey === key }?.let { return it }
        planeKey = key
        acousticTracker.onPlaneChanged()
        return toSourcePlane().also { cachedPlane = it }
    }

    /**
     * The one screen this display forms with the one it shares its player with, or `null` when the sound has
     * to come from a single display: they aren't side by side, or one is silent or popped out.
     */
    private fun pairPlane(): SourcePlane? {
        val partner = sharedTo ?: return null
        if (isPairPoppedOut || effectiveVolume <= 0f || partner.effectiveVolume <= 0f) return null
        return joinedPlane(sourcePlane(), partner.sourcePlane())
    }

    private fun toSourcePlane(): SourcePlane {
        val pose = box.pose()
        return SourcePlane(
            pose.centerX, pose.centerY, pose.centerZ,
            pose.normalX, pose.normalY, pose.normalZ,
            pose.uAxisX, pose.uAxisY, pose.uAxisZ,
            pose.vAxisX, pose.vAxisY, pose.vAxisZ,
            width.toDouble(), height.toDouble(),
        )
    }

    private fun resolveProbe(plane: SourcePlane): ProbeSource {
        val listener = CameraListener.currentPose(Minecraft.getInstance())
        val local = MovedDisplays.localProbe(this, listener)
        return ProbeSource(local?.plane ?: plane, local?.listener ?: listener, box.depth.toDouble())
    }

    private fun captureReplayCache() {
        if (mode != PlaybackMode.LOCAL || watchParty != null || isLive) return
        val url = videoUrl ?: return
        val mp = media.player ?: return
        val position = currentTimeNanos
        val started = System.nanoTime()
        val snapshot = mp.captureReplaySnapshot() ?: return
        ReplayCache.put(uuid, url, position, snapshot, mp.capturePreparedMedia())
        val elapsedMs = (System.nanoTime() - started) / 1_000_000.0
        logger.debug(
            "{} captured replay snapshot bytes={} at {} ms in {} ms.",
            uuid,
            snapshot.size,
            "%.1f".format(position / 1_000_000.0),
            "%.1f".format(elapsedMs)
        )
    }

    private fun ctx(): PlaybackContext = PlaybackContext(
        mode = effectiveMode,
        isOwner = effectiveOwner,
        isAdmin = isAdmin,
        isLocked = effectiveLocked,
        hasActiveParty = watchParty != null,
        isPartyHost = watchParty?.isHost == true,
    )

    private fun isLocalPlayer(id: UUID): Boolean = Minecraft.getInstance().player?.gameProfile?.id == id

    private fun lockedForMe(): Boolean = when (access) {
        DisplayAccess.EVERYONE -> false
        DisplayAccess.STAFF -> !isAdmin
        DisplayAccess.REGION -> !viewerInRegion
        DisplayAccess.LOCKED -> true
        null -> isLocked == true // Pre-hello, or a server too old to send a level
    }

    companion object {
        private val logger = LoggerFactory.getLogger(javaClass)

        /** How long a display may load without showing a picture before it counts as failed. */
        private const val LOAD_TIMEOUT_NANOS = 60_000_000_000L

        /** A longer gap between ticks than this restarts the load wait (the display wasn't ticking). */
        private const val LOAD_WAIT_TICK_GAP_NANOS = 2_000_000_000L

        /** Timelines arrive every 5 s; an owner that missed two isn't being sent any. */
        private const val OWNER_SYNC_SILENCE_NANOS = 12_000_000_000L

        private const val DEFAULT_QUALITY = 1080
        private const val RESTORE_SEEK_TOLERANCE_NS = 250_000_000L
        private const val APPEAR_FADE_NANOS = 260_000_000L
        private const val WAITING_FOR_TIMELINE_TIMEOUT_NANOS = 5_000_000_000L
        private const val MAX_SERVER_DEFAULT_VOLUME = 1.0f
        private const val AUDIBLE_SHARE = 0.6

        internal fun defaultVolume(): Float {
            val serverDefault = Packets.current.serverSnapshot.defaultVolume
            if (serverDefault >= 0f) return serverDefault.coerceIn(0f, MAX_SERVER_DEFAULT_VOLUME) // No to bad servers
            return ClientState.current.config.newDisplayVolume.toFloat().coerceIn(0f, 1f)
        }

        internal fun audibleRadius(): Double =
            minOf(ClientState.current.config.defaultDistance.toDouble(), clientRenderDistanceBlocks() * AUDIBLE_SHARE)
                .coerceAtLeast(1.0)

        internal fun clientRenderDistanceBlocks(): Int {
            val minecraft = Minecraft.getInstance()
            val render = ClientCompat.renderDistanceChunks(minecraft)
            val simulation = minecraft.level?.serverSimulationDistance?.takeIf { it > 0 } ?: render
            val own = ClientState.current.config.displayDistanceChunks.takeIf { it > 0 } ?: render
            return minOf(render, simulation, own) * 16
        }
    }
}
