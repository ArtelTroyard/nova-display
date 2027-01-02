package com.dreamdisplays.platform.client.ui

import com.dreamdisplays.platform.client.display.mode.isPoppedOut
import com.dreamdisplays.platform.client.ui.kit.shown
import com.dreamdisplays.core.popout.WindowConfig
import com.dreamdisplays.platform.client.runtime.ServiceKeys
import com.dreamdisplays.platform.client.acoustics.SpeakerPlace
import com.dreamdisplays.platform.client.acoustics.WorldSpeakers
import com.dreamdisplays.platform.client.config.SpeakerLevel
import com.dreamdisplays.platform.client.compat.minecraft.window.WindowBackends

import com.dreamdisplays.platform.client.ui.kit.UiTheme
import com.dreamdisplays.platform.client.runtime.Stores
import com.dreamdisplays.platform.client.compat.minecraft.text.literalText
import com.dreamdisplays.platform.client.compat.minecraft.text.translatableText
//? if >=1.21.11 {
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
//?}
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.core.runtime.CoreServices
import com.dreamdisplays.api.media.model.VideoQuality
import com.dreamdisplays.api.media.audio.AcousticQuality
import com.dreamdisplays.api.media.search.MediaSearchResult
import com.dreamdisplays.shared.playback.FullscreenMode
import com.dreamdisplays.api.playback.model.AudioRange
import com.dreamdisplays.api.playback.model.PlaybackAction
import com.dreamdisplays.api.playback.model.DisplayAccess
import com.dreamdisplays.api.playback.model.PlaybackMode
import com.dreamdisplays.media.source.youtube.cache.VideoMetadataCache
import com.dreamdisplays.media.source.youtube.cache.VideoTitleCache
import com.dreamdisplays.platform.client.runtime.DreamServices
import com.dreamdisplays.platform.client.compat.minecraft.input.MouseButtons
import com.dreamdisplays.platform.client.display.registry.LiveDisplays
import com.dreamdisplays.platform.client.display.screen.DisplayScreen
import com.dreamdisplays.platform.client.runtime.ClientState
import com.dreamdisplays.core.popout.PopoutManager
import com.dreamdisplays.platform.client.render.scrub.ScrubPreview
import com.dreamdisplays.core.ui.UiRect
import com.dreamdisplays.platform.client.ui.kit.UiScreenBase
import com.dreamdisplays.platform.client.ui.kit.UiText
import com.dreamdisplays.platform.client.ui.kit.UiWidget
import com.dreamdisplays.platform.client.ui.kit.drawPanel
import com.dreamdisplays.platform.client.ui.kit.drawPanelSprite
import com.dreamdisplays.platform.client.ui.kit.fillVGradient
import com.dreamdisplays.platform.client.ui.kit.requestScrollCursor
import com.dreamdisplays.util.GeneralUtil
import com.dreamdisplays.platform.client.ui.menu.*
import com.dreamdisplays.platform.client.ui.widgets.*
import com.dreamdisplays.platform.client.compat.minecraft.client.Screens
import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The display configuration screen, split into tabs ([MenuTab]): Playback (video player, search,
 * Loop and Quality), Queue (Up next), Access & sync (Playback mode, Access, Sync Group), Audio
 * (3D audio, Audio range, speakers), Advanced (Brightness, Powered), Owner (Report and Delete) and
 * Coming soon (planned features). Only Audio, Advanced and Coming soon have a sidebar, and only while
 * they have to scroll; the rest use the full width (#122).
 */
class DisplayMenu private constructor(
    val displayScreen: DisplayScreen,
) : UiScreenBase(ClientMessage.UI_TITLE.component()) {

    private val modLabel = ModTitleLabel()
    private val lockoutBadge = StaffLockoutBadge()
    private val popout = DreamServices.registry.get(ServiceKeys.POPOUTS)
    private val dropdown = PopoutDropdown(
        onWindow = { popout.openWindow(DisplayId(displayScreen.uuid), WindowConfig(WindowBackends.detectDefault())) },
        onPip = { popout.openPip(DisplayId(displayScreen.uuid)) },
        onFullscreen = { popout.openFullscreen(DisplayId(displayScreen.uuid), FullscreenMode.STANDARD); onClose() },
        onBorderless = { popout.openFullscreen(DisplayId(displayScreen.uuid), FullscreenMode.IMMERSIVE); onClose() },
    )
    private val audioTrackDropdown = AudioTrackDropdown(
        getTracks = { displayScreen.audioTrackList },
        currentUrl = { displayScreen.currentAudioTrackUrl },
        // Routed through the playback service (client-local, per-viewer) like every other control.
        onSelect = {
            DreamServices.registry.get(CoreServices.PLAYBACK)
                .setAudioTrack(DisplayId(displayScreen.uuid), it.url)
        },
    )
    private val subtitleDropdown = SubtitleDropdown(
        getTracks = { displayScreen.subtitleTrackList },
        currentLang = { displayScreen.currentSubtitleLang.takeIf { displayScreen.subtitlesEnabled } },
        onSelect = {
            DreamServices.registry.get(CoreServices.PLAYBACK)
                .setSubtitleTrack(DisplayId(displayScreen.uuid), it?.lang)
        },
    )

    private lateinit var volume: ValueSlider
    private lateinit var quality: ValueSlider
    private lateinit var brightness: ValueSlider
    private lateinit var audioRange: ValueSlider
    private lateinit var audio3d: ModeSlider<Audio3dMode>
    private lateinit var sync: ModeSlider<PlaybackMode>
    private lateinit var access: ModeSlider<DisplayAccess>

    /** The controls the server-wide lockout takes away from everyone but staff. */
    private var lockoutControls: List<UiWidget> = emptyList()
    private lateinit var progress: SeekBar
    private lateinit var suggestions: SuggestionsPanel
    private lateinit var preview: PreviewSection
    private lateinit var settings: SettingsCards
    private lateinit var accessSettings: SettingsCards
    private lateinit var advancedSettings: SettingsCards
    private lateinit var comingSoon: SettingsCards
    private lateinit var audioPlanned: PlannedSection
    private val playbackColumn = ScrollColumn()
    private val accessColumn = ScrollColumn()
    private val advancedColumn = ScrollColumn()
    private val audioColumn = ScrollColumn()
    private lateinit var audioSettings: SettingsCards
    private var audioNav: List<SectionNav.Entry> = emptyList()
    private lateinit var speakerSection: SpeakerSection
    private val comingSoonColumn = ScrollColumn()
    private val sectionNav = SectionNav()
    private var advancedNav: List<SectionNav.Entry> = emptyList()
    private var comingSoonNav: List<SectionNav.Entry> = emptyList()
    private var previewWidgets: List<UiWidget> = emptyList()

    /** Height of the scrolling column last frame; caps the preview so settings stay in reach. */
    private var columnHeight = 0
    private var lastMouseX = 0
    private var lastMouseY = 0
    private lateinit var moderation: ActionSection
    private lateinit var queueSection: QueueSection
    private val tabButtons = mutableListOf<Pair<MenuTab, TabButton>>()
    private var buttonTooltips: List<Pair<IconButton, ClientMessage>> = emptyList()

    /** The open tab. Kept across [init] calls (a window resize re-runs it) so resizing never resets it. */
    private var tab: MenuTab = MenuTab.PLAYBACK
    private lateinit var settingsSearch: SettingsSearchBox
    private lateinit var errorPanel: ErrorPanel
    private lateinit var popoutButton: IconButton
    private lateinit var audioTrackButton: IconButton
    private lateinit var subtitleButton: IconButton
    private var lastSuggestedVideoId: String? = null
    private var prevQualityListSize = 0
    private var suggestionsRect: UiRect? = null

    override fun init() {
        super.init()
        val ds = displayScreen
        // Playback controls drive the display through the core PlaybackService instead of mutating
        // the DisplayScreen directly, so the UI no longer reaches into the live screen for these actions.
        val displayId = DisplayId(ds.uuid)
        val playback = DreamServices.registry.get(CoreServices.PLAYBACK)
        val watchParty = DreamServices.registry.get(CoreServices.WATCH_PARTY)
        val displays = DreamServices.registry.get(CoreServices.DISPLAY)
        val videoReady = { ds.isVideoStarted && !ds.errored }
        val notErrored = { !ds.errored }

        volume = addUi(
            ValueSlider(
                initial = ds.volume.toDouble(),
                label = { literalText("${(it * 200).roundToInt()}%") },
                // Volume's fraction maps to 0-200%, so a 5%-of-displayed-value stop is 0.025 of the fraction.
                step = 0.025,
            ) { playback.setVolume(displayId, it.toFloat()) })
        volume.enabledWhen = videoReady
        volume.visibleWhen = notErrored

        quality = addUi(
            ValueSlider(
                initial = qualityFraction(ds.quality.serialize()),
                label = {
                    when {
                        // Broadcast pins everyone to the highest quality within the cap; show that, not the saved setting
                        ds.qualityCap > 0 -> literalText("${broadcastQuality()}p")
                        ds.qualityList.isNotEmpty() -> literalText("${qualityFromFraction(it)}p")
                        else -> literalText("${ds.quality.serialize()}p")
                    }
                },
                // One stop per available quality, so the handle can only ever rest exactly on a real option
                step = qualityStep(ds.qualityList.size),
                // Commit on release: applying live would restart the decoder on every stop crossed
                // while dragging, which can drop videoReady() mid-drag and freeze the widget.
                live = false,
            ) {
                if (ds.qualityList.isNotEmpty()) playback.setQuality(
                    displayId,
                    VideoQuality.parse(qualityFromFraction(it))
                )
            })
        quality.enabledWhen = { ds.qualityList.isNotEmpty() && ds.canChangeQualityHere }
        quality.visibleWhen = notErrored

        brightness = addUi(
            ValueSlider(
                initial = ds.brightness.toDouble().coerceIn(0.0, 1.0),
                label = { literalText("${(it * 100).roundToInt()}%") },
                step = 0.05,
            ) { playback.setBrightness(displayId, it.toFloat()) })
        brightness.enabledWhen = { !ds.isSync || ds.canEdit }
        brightness.visibleWhen = notErrored

        audioRange = addUi(
            ValueSlider(
                initial = audioRangeFraction(ds.audioRange),
                label = {
                    // The slider's left end stands for Auto, but a typed range can be the smallest one too.
                    val shown = if (it == audioRangeFraction(ds.audioRange)) ds.audioRange else audioRangeFromFraction(it)
                    literalText(audioRangeLabel(shown))
                },
                step = AUDIO_RANGE_STEP_FRACTION,
                onTyped = { blocks ->
                    val range = AudioRange.clamp(blocks)
                    displays.setAudioRange(displayId, range)
                    audioRange.value = audioRangeFraction(range)
                },
            ) { frac -> displays.setAudioRange(displayId, audioRangeFromFraction(frac)) })
        audioRange.enabledWhen = { ds.canChangeAudioRangeHere }
        audioRange.visibleWhen = notErrored

        audio3d = addUi(
            ModeSlider(
                modes = audio3dModes(ds),
                initial = audio3dMode(ds),
                current = { audio3dMode(ds) },
                enabledFor = { audio3dWorks(it, ds) },
                label = { translatableText(audio3dModeLabel(it)) },
                onApply = { applyAudio3dMode(it, ds) },
            ))
        audio3d.visibleWhen = notErrored

        sync = addUi(
            ModeSlider(
                modes = SYNC_MODES,
                initial = ds.effectiveMode,
                current = { ds.effectiveMode },
                enabledFor = {
                    if (ds.watchParty != null) {
                        it == PlaybackMode.LOCAL && ds.canCloseWatchPartyHere
                    } else {
                        it != PlaybackMode.WATCH_PARTY && ds.canSetModeHere
                    }
                },
                label = { translatableText(syncModeLabel(it)) },
            ) { mode ->
                when {
                    mode == ds.effectiveMode -> Unit
                    ds.watchParty != null && mode == PlaybackMode.LOCAL -> watchParty.close(displayId)
                    PlaybackMode.isBaseMode(mode) -> playback.setMode(displayId, mode)
                }
            })
        sync.enabledWhen = {
            ds.canSetModeHere || (ds.watchParty != null && ds.canCloseWatchPartyHere)
        }
        sync.visibleWhen = notErrored

        access = addUi(
            ModeSlider(
                modes = accessModesFor(ds),
                initial = ds.ownAccess ?: DisplayAccess.DEFAULT,
                current = { ds.ownAccess ?: DisplayAccess.DEFAULT },
                enabledFor = { ds.canToggleLockHere },
                label = { translatableText(accessLevelLabel(it)) },
            ) { level ->
                if (level != ds.ownAccess) displays.setAccess(displayId, level)
            })
        access.enabledWhen = { ds.canToggleLockHere }
        access.visibleWhen = { ds.access != null && !ds.errored }

        val qualityReset = addUi(IconButton.resetGlyph {
            playback.setQuality(displayId, VideoQuality.DEFAULT)
            quality.value = qualityFraction(VideoQuality.DEFAULT.serialize())
        })
        qualityReset.enabledWhen = { ds.canChangeQualityHere && ds.quality != VideoQuality.DEFAULT }
        qualityReset.visibleWhen = notErrored

        val brightnessReset = addUi(IconButton.resetGlyph {
            playback.setBrightness(displayId, 1.0f)
            brightness.value = 1.0
        })
        brightnessReset.enabledWhen = { abs(brightness.value - 1.0) > 0.01 }
        brightnessReset.visibleWhen = notErrored

        val audioRangeReset = addUi(IconButton.resetGlyph {
            if (ds.canChangeAudioRangeHere) displays.setAudioRange(displayId, null)
            audioRange.value = 0.0
        })
        audioRangeReset.enabledWhen = { ds.canChangeAudioRangeHere && ds.audioRange != null }
        audioRangeReset.visibleWhen = notErrored

        val audio3dReset = addUi(IconButton.resetGlyph {
            applyAudio3dMode(Audio3dMode.STANDARD, ds)
        })
        audio3dReset.enabledWhen = { audio3dMode(ds) != Audio3dMode.STANDARD }
        audio3dReset.visibleWhen = notErrored

        val syncReset = addUi(IconButton.resetGlyph {
            if (ds.canSetModeHere) playback.setMode(displayId, PlaybackMode.LOCAL)
        })
        syncReset.enabledWhen = { ds.canSetModeHere && ds.effectiveMode != PlaybackMode.LOCAL }
        syncReset.visibleWhen = notErrored

        val accessReset = addUi(IconButton.resetGlyph {
            if (ds.canToggleLockHere) displays.setAccess(displayId, ds.defaultAccess)
        })
        accessReset.enabledWhen = { ds.canToggleLockHere && ds.ownAccess != ds.defaultAccess }
        accessReset.visibleWhen = { ds.access != null && !ds.errored }

        val loopButton = addUi(
            IconButton(
                icon = { IconButton.modIcon(if (ds.loop) "loop" else "loop_off") },
            ) { displays.setLoop(displayId, !ds.loop) })
        loopButton.enabledWhen = { ds.canToggleLoopHere && !ds.isLive }
        loopButton.visibleWhen = notErrored

        // Reset-to-default (off). While the current video is live there is no end to loop from, so
        // the whole control locks -- this slot shows a lock icon instead of the usual refresh one.
        val loopReset = addUi(
            IconButton.flatGlyph(
                icon = { if (ds.isLive) IconButton.modIcon("lock") else IconButton.modIcon("refresh") },
            ) {
                if (ds.canToggleLoopHere && !ds.isLive) displays.setLoop(displayId, false)
            })
        loopReset.enabledWhen = { ds.canToggleLoopHere && !ds.isLive && ds.loop }
        loopReset.visibleWhen = notErrored

        val poweredSwitch = addUi(ToggleSwitch(value = { ds.powered }, onToggle = { displays.setPowered(displayId, it) }))
        poweredSwitch.enabledWhen = { ds.canTogglePowerHere }
        poweredSwitch.visibleWhen = notErrored

        // Reset-to-default (on). Locked (shown as a lock icon instead of the usual refresh one)
        // while a watch party or broadcast session is live -- those already have their own
        // host-driven notion of when the display is "on".
        val poweredReset = addUi(
            IconButton.flatGlyph(
                icon = { if (!ds.canTogglePowerHere) IconButton.modIcon("lock") else IconButton.modIcon("refresh") },
            ) {
                if (ds.canTogglePowerHere) displays.setPowered(displayId, true)
            })
        poweredReset.enabledWhen = { ds.canTogglePowerHere && !ds.powered }
        poweredReset.visibleWhen = notErrored

        val muteButton = addUi(
            IconButton(
                icon = { IconButton.modIcon(if (ds.muted) "mute" else "sound") },
            ) { playback.mute(displayId, !ds.muted) })
        muteButton.enabledWhen = videoReady
        muteButton.visibleWhen = notErrored

        popoutButton = addUi(IconButton("popout") {
            if (ds.displayMode.isPoppedOut) {
                popout.close(displayId)
                dropdown.hide()
            } else {
                dropdown.toggle()
            }
        })
        popoutButton.enabledWhen = { videoReady() && (ds.canPopoutHere || ds.displayMode.isPoppedOut) }
        popoutButton.visibleWhen = notErrored

        audioTrackButton = addUi(IconButton("lang") { audioTrackDropdown.toggle() })
        audioTrackButton.enabledWhen = { videoReady() && ds.audioTrackList.size > 1 }
        audioTrackButton.visibleWhen = notErrored

        subtitleButton = addUi(IconButton("cc") { subtitleDropdown.toggle() })
        subtitleButton.enabledWhen = { videoReady() && ds.subtitleTrackList.isNotEmpty() }
        subtitleButton.visibleWhen = notErrored

        val pauseButton = addUi(
            IconButton(
                icon = { IconButton.modIcon(if (ds.isPaused) "play" else "pause") },
            ) { if (ds.isPaused) playback.play(displayId) else playback.pause(displayId) })
        pauseButton.enabledWhen = { ds.canControlPlayback }
        pauseButton.visibleWhen = notErrored

        progress = addUi(
            SeekBar(
                current = { ds.currentTimeNanos },
                duration = { ds.mediaPlayerDurationNanos },
                previewFrame = { nanos ->
                    if (ds.isLive) null else {
                        val key = ds.videoUrl
                        val rawUrl = ds.scrubPreviewRawUrl
                        val dur = ds.mediaPlayerDurationNanos
                        if (key != null && rawUrl != null) {
                            ScrubPreview.request(key, rawUrl, dur, ds.scrubPreviewSeeksByDecoding)
                        }
                        key?.let { ScrubPreview.frameAt(it, nanos) }
                    }
                },
                waitingLabel = { if (!ds.isVideoStarted) ClientMessage.UI_WAITING.component().string else null },
                scheduleLabel = { scheduleCountdownText() },
                chapters = { DisplayChapters.of(ds) },
            ) { nanos ->
                if (ds.canSeek() && !ds.isLive && ds.canSeekHere) {
                    playback.seek(displayId, nanos / 1_000_000L)
                }
            })
        progress.enabledWhen = { videoReady() && ds.canSeek() && !ds.isLive && ds.canSeekHere }
        progress.visibleWhen = notErrored

        val retryButton = addUi(IconButton("refresh") {
            playback.retry(displayId) // Local re-resolve; the error panel clears itself once it succeeds
        })
        // Only the error panel places it; keep it hidden in the normal menu so it never strays to (0,0)
        retryButton.visibleWhen = { ds.errored }

        val backToMenu = {
            // The display can be removed by someone else while a question is open.
            val stillThere = LiveDisplays.current.screens[ds.uuid] === ds
            Screens.setScreen(Minecraft.getInstance(), if (stillThere) this else null)
        }

        val deleteButton = addUi(
            IconButton(
                icon = { IconButton.modIcon("delete") },
                sprites = IconButton.RED_SPRITES,
            ) {
                confirmDelete(ds.linkedTo != null, onCancel = backToMenu) {
                    displays.delete(displayId)
                    Screens.setScreen(Minecraft.getInstance(), null)
                }
            })
        deleteButton.enabledWhen = { (ds.owner && !ds.lockedOut) || ds.isAdmin }
        // Placed by the Moderation tab, or by the error panel when the display has failed.
        deleteButton.visibleWhen = { ds.errored || tab == MenuTab.MODERATION }

        val reportButton = if (ClientState.current.isReportingEnabled) {
            addUi(
                IconButton(
                    icon = { IconButton.modIcon("report") },
                    sprites = IconButton.RED_SPRITES,
                ) {
                    confirmReport(onCancel = backToMenu) {
                        displays.report(displayId)
                        Screens.setScreen(Minecraft.getInstance(), null)
                    }
                })
        } else null
        // Placed by the Moderation tab, or by the error panel when the display has failed.
        reportButton?.visibleWhen = { ds.errored || tab == MenuTab.MODERATION }

        suggestions = addUi(SuggestionsPanel(::onPickSuggested, ds.suggestionsController, ::onQueueSuggested))
        suggestions.visibleWhen = { suggestionsRect != null }
        // Locked / Broadcast / Watch party displays only let the owner / admin change the video, so
        // the panel shows an "unavailable" notice to everyone else instead of pickable suggestions.
        suggestions.available = { ds.canSetVideoHere }
        suggestions.unavailableNotice = {
            (if (ds.lockedOut) ClientMessage.UI_LOCKOUT_NOTICE else ClientMessage.SUGGESTIONS_UNAVAILABLE).component().string
        }

        preview =
            PreviewSection(
                ds, muteButton, volume, popoutButton, audioTrackButton, subtitleButton, pauseButton, progress,
                dropdown, audioTrackDropdown, subtitleDropdown,
            )
        val allRows = settingsRows(
            qualityReset, brightnessReset, audio3dReset, syncReset, accessReset,
            loopButton, loopReset, poweredSwitch, poweredReset, audioRangeReset,
        )
        val accessRows = allRows.filter { it.labelKey in ACCESS_TAB_ROWS }
        val advancedRows = allRows.filter { it.labelKey in ADVANCED_TAB_ROWS }
        val audioRows = allRows.filter { it.labelKey in AUDIO_TAB_ROWS }
        val playbackRows = allRows - (accessRows + advancedRows + audioRows).toSet()

        // Queue and Sync Group controls. Only shown when the server sends queue / link data and
        // accepts the matching packets (DisplayScreen.menuControls); the server re-checks every
        // permission, these enabledWhen rules only keep the buttons honest.
        val queueControls = { !ds.errored && ds.menuControls }
        val queueRemoveButtons = (0 until QueueSection.MAX_VISIBLE_ENTRIES).map { i ->
            addUi(IconButton("cross") { displays.queueRemove(displayId, i + 1) }).also {
                it.enabledWhen = { ds.canSetVideoHere }
                it.visibleWhen = queueControls
            }
        }
        val queueSkip = addUi(IconButton("right") { displays.queueSkip(displayId) })
        queueSkip.enabledWhen = { ds.canSetVideoHere }
        queueSkip.visibleWhen = queueControls
        val queueClear = addUi(
            IconButton(icon = { IconButton.modIcon("delete") }, sprites = IconButton.RED_SPRITES) {
                displays.queueClear(displayId)
            })
        queueClear.enabledWhen = { ds.canSetVideoHere }
        queueClear.visibleWhen = { queueControls() && ds.supportsQueueClear }
        // The same two on the error panel, which has no tabs: while playlist videos wait, no other video can be
        // picked, so a video that can't load would leave no way on from the menu (#52). Clear is a cross here,
        // because the bin next to it deletes the display.
        val queueOnError = { ds.errored && ds.menuControls && ds.queue.isNotEmpty() }
        val errorSkip = addUi(IconButton("right") { displays.queueSkip(displayId) })
        errorSkip.enabledWhen = { ds.canSetVideoHere }
        errorSkip.visibleWhen = queueOnError
        val errorClear = addUi(
            IconButton(icon = { IconButton.modIcon("cross") }, sprites = IconButton.RED_SPRITES) {
                displays.queueClear(displayId)
            })
        errorClear.enabledWhen = { ds.canSetVideoHere }
        errorClear.visibleWhen = { queueOnError() && ds.supportsQueueClear }
        val unlinkButton = addUi(
            IconButton(icon = { IconButton.modIcon("cross") }, sprites = IconButton.RED_SPRITES) {
                displays.unlink(displayId)
            })
        unlinkButton.enabledWhen = { ds.canLinkHere }
        unlinkButton.visibleWhen = { queueControls() && ds.linkedTo != null }
        // The same action again on the Owner tab, next to Delete, where owners look for it.
        val ownerUnlinkButton = addUi(
            IconButton(icon = { IconButton.modIcon("cross") }, sprites = IconButton.RED_SPRITES) {
                displays.unlink(displayId)
            })
        ownerUnlinkButton.enabledWhen = { ds.canLinkHere }
        ownerUnlinkButton.visibleWhen = { queueControls() && ds.linkedTo != null }
        ownerUnlinkButton.onlyOnTab(MenuTab.MODERATION)
        val speakerButtons = SpeakerPlace.entries.associateWith { place ->
            addUi(IconButton(icon = { IconButton.modIcon("cross") }, sprites = IconButton.RED_SPRITES) { speakerSection.remove(place) })
        }
        for (button in speakerButtons.values) {
            button.visibleWhen = notErrored
            button.enabledWhen = { ds.canChangeAudioRangeHere }
            button.onlyOnTab(MenuTab.AUDIO)
        }
        speakerSection = SpeakerSection(ds, speakerButtons)

        lockoutControls = queueRemoveButtons + speakerButtons.values + listOf(
            queueSkip, queueClear, errorSkip, errorClear, unlinkButton, ownerUnlinkButton, deleteButton,
            pauseButton, progress, brightness, loopButton, loopReset, poweredSwitch, poweredReset,
            audioRange, audioRangeReset, sync, syncReset, access, accessReset,
        )
        queueSection = QueueSection(ds, queueRemoveButtons, queueSkip, queueClear, unlinkButton)
        buttonTooltips = queueRemoveButtons.map { it to ClientMessage.BUTTON_QUEUE_REMOVE } +
            speakerButtons.values.map { it to ClientMessage.UI_SPEAKERS_REMOVE } +
            listOf(
                queueSkip to ClientMessage.BUTTON_QUEUE_SKIP,
                queueClear to ClientMessage.BUTTON_QUEUE_CLEAR,
                errorSkip to ClientMessage.BUTTON_QUEUE_SKIP,
                errorClear to ClientMessage.BUTTON_QUEUE_CLEAR,
                unlinkButton to ClientMessage.BUTTON_UNLINK,
                muteButton to ClientMessage.BUTTON_MUTE,
                subtitleButton to ClientMessage.BUTTON_SUBTITLES,
                audioTrackButton to ClientMessage.BUTTON_AUDIO_TRACK,
                popoutButton to ClientMessage.BUTTON_POPOUT,
                pauseButton to ClientMessage.BUTTON_PLAY_PAUSE,
            ) + (playbackRows + accessRows + audioRows + advancedRows).map { it.reset to ClientMessage.BUTTON_RESET }
        (queueRemoveButtons + queueSkip + queueClear).forEach { it.onlyOnTab(MenuTab.QUEUE) }
        unlinkButton.onlyOnTab(MenuTab.ACCESS)
        settings = SettingsCards(cardSections(playbackRows, PLAYBACK_SECTIONS), showHints = false)
        // Hints show on hover on every tab, as in the renders, so no tab turns into a long scroll.
        accessSettings = SettingsCards(cardSections(accessRows, ACCESS_SECTIONS), showHints = false)
        advancedSettings = SettingsCards(cardSections(advancedRows, ADVANCED_SECTIONS), showHints = false)
        audioSettings = SettingsCards(cardSections(audioRows, AUDIO_SECTIONS), showHints = false)
        comingSoon = SettingsCards(cardSections(emptyList(), COMING_SOON_SECTIONS))
        audioPlanned = PlannedSection(AUDIO_PLANNED.map { SettingsCards.Planned(it.labelKey, "${it.labelKey}.hint") })
        preview.headerRows = playbackRows
        previewWidgets = listOf(muteButton, volume, popoutButton, audioTrackButton, subtitleButton, pauseButton, progress) +
            playbackRows.flatMap { listOf(it.control, it.reset) }
        buildColumns()
        moderation = ActionSection(
            listOfNotNull(
                reportButton?.let {
                    ActionSection.Row(
                        "${ClientMessage.BUTTON_REPORT.key}.tooltip.1", "${ClientMessage.BUTTON_REPORT.key}.tooltip.2", it,
                    )
                },
                ActionSection.Row(
                    ClientMessage.BUTTON_UNLINK_TOOLTIP_1.key, ClientMessage.BUTTON_UNLINK_TOOLTIP_2.key, ownerUnlinkButton,
                ),
                ActionSection.Row(
                    "${ClientMessage.BUTTON_DELETE.key}.tooltip.1", "${ClientMessage.BUTTON_DELETE.key}.tooltip.2", deleteButton,
                ),
            ),
        )
        errorPanel = ErrorPanel(
            retryButton, errorSkip, errorClear, deleteButton, reportButton, { ds.canSetVideoHere },
        ) { ds.mediaError }

        settingsSearch = addUi(SettingsSearchBox())
        settingsSearch.visibleWhen = notErrored

        // Each widget below only shows while its tab is open, on top of its own visibility rule.
        val playbackTabWidgets = listOf(
            muteButton, volume, popoutButton, audioTrackButton, subtitleButton, pauseButton, progress, suggestions,
        ) + playbackRows.flatMap { listOf(it.control, it.reset) }
        playbackTabWidgets.forEach { it.onlyOnTab(MenuTab.PLAYBACK) }
        accessRows.forEach { it.control.onlyOnTab(MenuTab.ACCESS); it.reset.onlyOnTab(MenuTab.ACCESS) }
        audioRows.forEach { it.control.onlyOnTab(MenuTab.AUDIO); it.reset.onlyOnTab(MenuTab.AUDIO) }
        advancedRows.forEach { it.control.onlyOnTab(MenuTab.ADVANCED); it.reset.onlyOnTab(MenuTab.ADVANCED) }

        tabButtons.clear()
        for (t in MenuTab.entries) {
            val button = addUi(
                TabButton(
                    label = { t.label.component() },
                    selected = { tab == t },
                    marked = { tabMatchesSearch(t) },
                ) { selectTab(t) })
            button.visibleWhen = notErrored
            tabButtons += t to button
        }
    }

    /** Wraps this widget's visibility rule so it also requires [t] to be the open tab. */
    private fun UiWidget.onlyOnTab(t: MenuTab) {
        val own = visibleWhen
        visibleWhen = { tab == t && own() }
    }

    private fun selectTab(t: MenuTab) {
        tab = t
        // A dropdown left open on the Playback tab would otherwise keep catching clicks while hidden.
        dropdown.hide()
        audioTrackDropdown.hide()
        subtitleDropdown.hide()
    }

    /** `true` while the settings search has text that matches a row on [t]. */
    private fun tabMatchesSearch(t: MenuTab): Boolean {
        if (!::settingsSearch.isInitialized) return false
        val query = settingsSearch.value
        return when (t) {
            MenuTab.PLAYBACK -> settings.hasMatch(query)
            MenuTab.ACCESS -> accessSettings.hasMatch(query)
            MenuTab.AUDIO -> audioSettings.hasMatch(query) || audioPlanned.hasMatch(query)
            MenuTab.ADVANCED -> advancedSettings.hasMatch(query)
            MenuTab.COMING_SOON -> comingSoon.hasMatch(query)
            MenuTab.QUEUE, MenuTab.MODERATION -> false
        }
    }

    private fun settingsRows(
        qualityReset: IconButton,
        brightnessReset: IconButton, audio3dReset: IconButton, syncReset: IconButton,
        accessReset: IconButton,
        loopButton: IconButton, loopReset: IconButton,
        poweredSwitch: ToggleSwitch, poweredReset: IconButton,
        audioRangeReset: IconButton,
    ): List<SettingsSection.Row> {
        val ds = displayScreen
        val rows: List<SettingsSection.Row> = [
            SettingsSection.Row(ClientMessage.BUTTON_QUALITY.key, quality, qualityReset) {
                [
                    tooltipTitle(ClientMessage.BUTTON_QUALITY_TOOLTIP_1.key),
                    tooltipBody(ClientMessage.BUTTON_QUALITY_TOOLTIP_2.key),
                    literalText(""),
                    tooltipValue(ClientMessage.BUTTON_QUALITY_TOOLTIP_4.key, qualityFromFraction(quality.value)),
                ]
            },
            SettingsSection.Row(ClientMessage.BUTTON_BRIGHTNESS.key, brightness, brightnessReset) {
                [
                    tooltipTitle(ClientMessage.BUTTON_BRIGHTNESS_TOOLTIP_1.key),
                    tooltipBody(ClientMessage.BUTTON_BRIGHTNESS_TOOLTIP_2.key),
                    literalText(""),
                    tooltipValue(ClientMessage.BUTTON_BRIGHTNESS_TOOLTIP_3.key, floor(brightness.value * 100).toInt()),
                ]
            },
            SettingsSection.Row(ClientMessage.BUTTON_LOOP.key, loopButton, loopReset) {
                buildList {
                    add(tooltipTitle(ClientMessage.BUTTON_LOOP_TOOLTIP_1.key))
                    add(tooltipBody(ClientMessage.BUTTON_LOOP_TOOLTIP_2.key))
                    add(literalText(""))
                    add(
                        tooltipValue(
                            ClientMessage.BUTTON_LOOP_TOOLTIP_3.key,
                            translatableText(if (ds.loop) ClientMessage.MODE_LOOP_ON.key else ClientMessage.MODE_LOOP_OFF.key),
                        ),
                    )
                    if (ds.isLive) {
                        add(literalText(""))
                        add(
                            ClientMessage.BUTTON_LOOP_TOOLTIP_4.component()
                                .withStyle { it.withColor(ChatFormatting.YELLOW) },
                        )
                    }
                }
            },
            SettingsSection.Row(ClientMessage.BUTTON_POWERED.key, poweredSwitch, poweredReset) {
                buildList {
                    add(tooltipTitle(ClientMessage.BUTTON_POWERED_TOOLTIP_1.key))
                    add(tooltipBody(ClientMessage.BUTTON_POWERED_TOOLTIP_2.key))
                    add(literalText(""))
                    add(
                        tooltipValue(
                            ClientMessage.BUTTON_POWERED_TOOLTIP_3.key,
                            translatableText(if (ds.powered) ClientMessage.MODE_POWERED_ON.key else ClientMessage.MODE_POWERED_OFF.key),
                        ),
                    )
                    if (ds.effectiveMode == PlaybackMode.WATCH_PARTY || ds.effectiveMode == PlaybackMode.BROADCAST) {
                        add(literalText(""))
                        add(
                            ClientMessage.BUTTON_POWERED_TOOLTIP_4.component()
                                .withStyle { it.withColor(ChatFormatting.YELLOW) },
                        )
                    }
                }
            },
            SettingsSection.Row(ClientMessage.BUTTON_AUDIO3D.key, audio3d, audio3dReset) {
                buildList {
                    val speakers = WorldSpeakers.current
                    add(tooltipTitle(ClientMessage.BUTTON_AUDIO3D_TOOLTIP_1.key))
                    add(tooltipBody(ClientMessage.BUTTON_AUDIO3D_TOOLTIP_2.key))
                    add(literalText(""))
                    add(tooltipModeBullet(ClientMessage.MODE_AUDIO_OFF.key, ClientMessage.BUTTON_AUDIO3D_TOOLTIP_3.key))
                    add(tooltipModeBullet(audio3dModeLabel(Audio3dMode.STANDARD), ClientMessage.BUTTON_AUDIO3D_TOOLTIP_4.key))
                    if (speakers != null && ds.canHaveSpeakers) {
                        add(tooltipModeBullet(ClientMessage.MODE_AUDIO_ENHANCED.key, ClientMessage.BUTTON_AUDIO3D_TOOLTIP_6.key))
                        add(tooltipModeBullet(ClientMessage.MODE_AUDIO_ADVANCED.key, ClientMessage.BUTTON_AUDIO3D_TOOLTIP_10.key))
                    }
                    add(literalText(""))
                    add(
                        tooltipValue(
                            ClientMessage.BUTTON_AUDIO3D_TOOLTIP_5.key,
                            translatableText(audio3dModeLabel(audio3d.mode)),
                        ),
                    )
                    val placed = speakers?.ofDisplay(ds.uuid).orEmpty()
                    val note = when {
                        speakers == null || !ds.canHaveSpeakers -> null
                        placed.isEmpty() -> ClientMessage.BUTTON_AUDIO3D_TOOLTIP_7.takeIf { audio3d.mode != Audio3dMode.OFF }
                        audio3d.mode < Audio3dMode.ENHANCED -> ClientMessage.BUTTON_AUDIO3D_TOOLTIP_8
                        placed.none { it.place.isRear } -> ClientMessage.BUTTON_AUDIO3D_TOOLTIP_11
                        else -> null
                    }
                    if (note != null) {
                        add(literalText(""))
                        add(
                            note.component()
                                .withStyle { it.withColor(ChatFormatting.YELLOW) },
                        )
                    }
                }
            },
            SettingsSection.Row(ClientMessage.BUTTON_AUDIO_RANGE.key, audioRange, audioRangeReset) {
                [
                    tooltipTitle(ClientMessage.BUTTON_AUDIO_RANGE_TOOLTIP_1.key),
                    tooltipBody(ClientMessage.BUTTON_AUDIO_RANGE_TOOLTIP_2.key),
                    tooltipBody(ClientMessage.BUTTON_AUDIO_RANGE_TOOLTIP_4.key),
                    literalText(""),
                    tooltipValue(
                        ClientMessage.BUTTON_AUDIO_RANGE_TOOLTIP_3.key,
                        audioRangeLabel(ds.audioRange),
                    ),
                ]
            },
            SettingsSection.Row(ClientMessage.BUTTON_SYNCHRONIZATION.key, sync, syncReset) {
                [
                    tooltipTitle(ClientMessage.BUTTON_SYNCHRONIZATION_TOOLTIP_1.key),
                    tooltipBody(ClientMessage.BUTTON_SYNCHRONIZATION_TOOLTIP_2.key),
                    literalText(""),
                    tooltipModeBullet(ClientMessage.MODE_LOCAL.key, ClientMessage.BUTTON_SYNCHRONIZATION_TOOLTIP_3.key),
                    tooltipModeBullet(ClientMessage.MODE_SYNCED.key, ClientMessage.BUTTON_SYNCHRONIZATION_TOOLTIP_4.key),
                    tooltipModeBullet(ClientMessage.MODE_BROADCAST.key, ClientMessage.BUTTON_SYNCHRONIZATION_TOOLTIP_6.key),
                    literalText(""),
                    tooltipValue(
                        ClientMessage.BUTTON_SYNCHRONIZATION_TOOLTIP_5.key,
                        translatableText(syncModeLabel(sync.mode)),
                    ),
                ]
            },
            SettingsSection.Row(ClientMessage.BUTTON_ACCESS.key, access, accessReset) {
                buildList {
                    add(tooltipTitle(ClientMessage.BUTTON_ACCESS_TOOLTIP_1.key))
                    add(tooltipBody(ClientMessage.BUTTON_ACCESS_TOOLTIP_2.key))
                    add(literalText(""))
                    add(tooltipModeBullet(ClientMessage.ACCESS_EVERYONE.key, ClientMessage.BUTTON_ACCESS_TOOLTIP_EVERYONE.key))
                    add(tooltipModeBullet(ClientMessage.ACCESS_STAFF.key, ClientMessage.BUTTON_ACCESS_TOOLTIP_3.key))
                    if (ds.supportsRegionAccess) {
                        add(tooltipModeBullet(ClientMessage.ACCESS_REGION.key, ClientMessage.BUTTON_ACCESS_TOOLTIP_4.key))
                    }
                    add(tooltipModeBullet(ClientMessage.ACCESS_LOCKED.key, ClientMessage.BUTTON_ACCESS_TOOLTIP_5.key))
                    if (ds.supportsRegionAccess && !ds.inRegion) {
                        add(literalText(""))
                        add(
                            ClientMessage.BUTTON_ACCESS_TOOLTIP_NO_REGION.component()
                                .withStyle { it.withColor(ChatFormatting.YELLOW) },
                        )
                    }
                    if (ds.effectiveMode == PlaybackMode.BROADCAST) {
                        add(
                            ClientMessage.UI_ACCESS_BROADCAST.component()
                                .withStyle { it.withColor(ChatFormatting.YELLOW) },
                        )
                    }
                    add(literalText(""))
                    add(
                        tooltipValue(
                            ClientMessage.BUTTON_ACCESS_TOOLTIP_6.key,
                            translatableText(accessLevelLabel(access.mode)),
                        ),
                    )
                }
            },
        ]
        return rows.map { row ->
            SettingsSection.Row(row.labelKey, row.control, row.reset, row.extraGapBefore) {
                if (stoppedByLockout(row.control)) row.tooltip() + literalText("") + lockoutNotice() else row.tooltip()
            }
        }
    }

    /** Whether [widget] is disabled because of the server-wide lockout. */
    private fun stoppedByLockout(widget: UiWidget): Boolean =
        displayScreen.lockedOut && widget in lockoutControls && !widget.enabledWhen()

    private fun lockoutNotice(): Component =
        ClientMessage.UI_LOCKOUT_NOTICE.component().withStyle { it.withColor(UiTheme.STAFF_LOCKOUT and 0xFFFFFF) }

    private fun scheduleCountdownText(): String? {
        val at = displayScreen.scheduledStartEpochMillis.takeIf { it > 0 } ?: return null
        val remainingMs = at - System.currentTimeMillis()
        if (remainingMs <= 0) return null
        val key = if (displayScreen.scheduledAction == PlaybackAction.PAUSE.wire) {
            ClientMessage.UI_SCHEDULE_PAUSE.key
        } else {
            ClientMessage.UI_SCHEDULE_PLAY.key
        }
        return translatableText(key, UiText.formatTime(remainingMs * 1_000_000L)).string
    }

    private fun tooltipTitle(key: String): Component =
        translatableText(key).withStyle { it.withColor(ChatFormatting.WHITE).withBold(true) }

    private fun tooltipBody(key: String): Component =
        translatableText(key).withStyle { it.withColor(ChatFormatting.GRAY) }

    private fun tooltipValue(key: String, arg: Any): Component =
        translatableText(key, arg).withStyle { it.withColor(ChatFormatting.GOLD) }

    private fun tooltipModeBullet(modeKey: String, descKey: String): Component =
        literalText("• ").withStyle { it.withColor(ChatFormatting.GRAY) }
            .append(translatableText(modeKey).withStyle { it.withColor(ChatFormatting.GRAY) })
            .append(literalText(": ").withStyle { it.withColor(ChatFormatting.GRAY) })
            .append(translatableText(descKey).withStyle { it.withColor(ChatFormatting.GRAY) })

    private fun onPickSuggested(info: MediaSearchResult) {
        val ds = displayScreen
        if (!ds.canSetVideoHere) return
        DreamServices.registry.get(CoreServices.DISPLAY).setUrl(DisplayId(ds.uuid), info.getWatchUrl(), ds.lang)

        // A pasted link exists nowhere else, so remember it locally the moment it is used
        if (info.isCustom) {
            Stores.custom.remember(info.getWatchUrl(), info.title)
            return
        }

        // Related videos, the title cache, and the metadata cache are all keyed by a YouTube video
        // id. A Twitch / Vimeo / Kick card has none — its id is a URL or a platform key — so feeding
        // those here would fire a bogus YouTube "related" lookup. Only real YouTube picks continue.
        val videoId = DreamServices.registry.getOrNull(CoreServices.SEARCH)?.extractVideoId(info.getWatchUrl())
            ?: return
        VideoTitleCache.put(videoId, info.title)
        VideoMetadataCache.put(videoId, info)
        lastSuggestedVideoId = videoId
        suggestions.setRelatedTo(videoId)
    }

    /**
     * Adds a suggested/searched result (or a pasted link) to the Queue instead of playing it now --
     * the small "+" badge on a [SuggestionsPanel] card. Same permission as [onPickSuggested]
     * (queueing is just a deferred video change); unlike picking, nothing here is playing yet, so
     * there's no related-video list to update.
     */
    private fun onQueueSuggested(info: MediaSearchResult) {
        val ds = displayScreen
        if (!ds.canSetVideoHere) return
        DreamServices.registry.get(CoreServices.DISPLAY).queueAdd(DisplayId(ds.uuid), info.getWatchUrl(), ds.lang)

        // A pasted link exists nowhere else, so remember it locally the moment it is used
        if (info.isCustom) {
            Stores.custom.remember(info.getWatchUrl(), info.title)
            return
        }
        // The Queue tab can then show the title at once, without looking it up.
        DreamServices.registry.getOrNull(CoreServices.SEARCH)?.extractVideoId(info.getWatchUrl())
            ?.let { VideoTitleCache.put(it, info.title) }
    }

    override fun drawScreen(g: GuiGraphicsCompat, mouseX: Int, mouseY: Int, partialTick: Float) {
        val ds = displayScreen
        drawWindow(g)

        modLabel.draw(g, UiTheme.SCREEN_PADDING, 6)
        lockoutBadge.draw(
            g, font, UiTheme.SCREEN_PADDING + modLabel.occupiedWidth + 8, 6, width - UiTheme.SCREEN_PADDING,
            on = ClientState.current.lockout == true,
        )
        resyncQualitySlider()
        resyncModeSlider()
        audio3d.modes = audio3dModes(ds)
        audio3d.syncToCurrent()

        if (ds.errored) {
            drawErrored(g, mouseX, mouseY, partialTick)
            return
        }

        val tabStripH = font.lineHeight + 7
        placeTabStrip(g, tabStripH)
        val query = settingsSearch.value
        settings.filter = query
        accessSettings.filter = query
        audioSettings.filter = query
        audioPlanned.filter = query
        advancedSettings.filter = query
        comingSoon.filter = query

        lastMouseX = mouseX
        lastMouseY = mouseY
        val (side, main) = contentAreas(tabStripH, hasSidebar = needsSidebar(tabStripH))
        drawFooter(g)
        if (tab != MenuTab.PLAYBACK) suggestionsRect = null

        when (tab) {
            MenuTab.PLAYBACK -> {
                columnHeight = main.h
                // No "nothing matches" line here: the preview stays at the top of this column.
                playbackColumn.render(g, main)
            }

            MenuTab.QUEUE -> {
                g.drawPanel(font, main, ClientMessage.UI_SETTINGS_QUEUE.component().string)
                queueSection.renderQueue(g, main)
            }

            MenuTab.ACCESS -> {
                g.drawPanelSprite(main)
                val inner = main.inset(UiTheme.PANEL_PADDING_X, UiTheme.PANEL_PADDING_Y)
                accessColumn.render(g, inner)
                if (accessSettings.nothingMatches()) drawSearchEmpty(g, inner)
            }

            MenuTab.AUDIO -> {
                val inner = drawSettingsPanel(g, side, main, audioNav, audioColumn)
                audioPlanned.startFrame()
                audioColumn.render(g, inner)
                if (audioSettings.nothingMatches() && !audioPlanned.hasMatch(query)) drawSearchEmpty(g, inner)
            }

            MenuTab.ADVANCED -> {
                val inner = drawSettingsPanel(g, side, main, advancedNav, advancedColumn)
                advancedColumn.render(g, inner)
                if (advancedSettings.nothingMatches()) drawSearchEmpty(g, inner)
            }

            MenuTab.MODERATION -> {
                g.drawPanel(font, main, ClientMessage.UI_SETTINGS_MODERATION.component().string)
                moderation.render(g, main)
            }

            MenuTab.COMING_SOON -> {
                val inner = drawSettingsPanel(g, side, main, comingSoonNav, comingSoonColumn)
                comingSoonColumn.render(g, inner)
                if (comingSoon.nothingMatches()) drawSearchEmpty(g, inner)
            }
        }

        drawChildren(g, mouseX, mouseY, partialTick)
        columnFor(tab)?.let { g.requestScrollCursor(it.scrollBar, mouseX, mouseY) }
        if (tab == MenuTab.PLAYBACK) {
            //? if <1.21.11 {
            suggestions.redrawSortDropdownOnTop(g, mouseX, mouseY)
            //?}
        }
        when (tab) {
            MenuTab.PLAYBACK -> settings
            MenuTab.ACCESS -> accessSettings
            MenuTab.AUDIO -> audioSettings
            MenuTab.ADVANCED -> advancedSettings
            else -> null
        }?.hoveredTooltip(mouseX, mouseY)?.let { showTooltip(g, it, mouseX, mouseY) }
        if (tab == MenuTab.AUDIO) audioPlanned.hovered(mouseX, mouseY)?.let {
            showTooltip(g, listOf(tooltipTitle(it.labelKey), tooltipBody(it.hintKey)), mouseX, mouseY)
        }
        renderButtonTooltip(g, mouseX, mouseY)
        lockoutBadge.hoverHint(mouseX, mouseY)?.let { showTooltip(g, it, mouseX, mouseY) }
        if (tab == MenuTab.PLAYBACK) renderSuggestionTooltip(g, mouseX, mouseY)
    }

    /**
     * The menu of a display whose video failed: the reason and its buttons and, for viewers who may
     * change the video, the search strip below it. Without the strip this screen came back every
     * time the menu was opened, with no way to pick another video from it.
     */
    private fun drawErrored(g: GuiGraphicsCompat, mouseX: Int, mouseY: Int, partialTick: Float) {
        // The strip belongs to the Playback tab, so the menu also continues there once a video loads.
        selectTab(MenuTab.PLAYBACK)
        val pad = UiTheme.SCREEN_PADDING
        val stripH = SuggestionsPanel.STRIP_CHROME_H + SuggestionsPanel.FULL_CARD_VIEWPORT_H
        val strip = UiRect(pad, height - pad - stripH, width - pad * 2, stripH).takeIf { displayScreen.canSetVideoHere }
        suggestionsRect = strip
        if (strip != null) {
            suggestions.shown = true
            suggestions.setVertical(false)
            suggestions.setCompactCards(false)
            suggestions.place(strip)
            refreshRelatedVideos()
        }
        errorPanel.render(g, width, strip?.y ?: height)
        drawChildren(g, mouseX, mouseY, partialTick)
        //? if <1.21.11 {
        suggestions.redrawSortDropdownOnTop(g, mouseX, mouseY)
        //?}
        renderButtonTooltip(g, mouseX, mouseY)
        lockoutBadge.hoverHint(mouseX, mouseY)?.let { showTooltip(g, it, mouseX, mouseY) }
        if (strip != null) renderSuggestionTooltip(g, mouseX, mouseY)
    }

    /**
     * The window behind everything: an opaque Nova red body and a title bar band behind the title
     * and the tab strip, as in the renders (#122). The world no longer shows through the menu.
     */
    private fun drawWindow(g: GuiGraphicsCompat) {
        g.fill(0, 0, width, height, UiTheme.WINDOW_BG)
        val bandBottom = tabStripY() + font.lineHeight + 7
        g.fillVGradient(0, 0, width, bandBottom, UiTheme.TITLE_BAR_TOP, UiTheme.TITLE_BAR_BOTTOM)
        g.fill(0, bandBottom - 1, width, bandBottom, UiTheme.TITLE_BAR_RULE)
    }

    /** The full title of a hovered search result that is cut off on its card (#142). */
    private fun renderSuggestionTooltip(g: GuiGraphicsCompat, mouseX: Int, mouseY: Int) {
        suggestions.hoverHint(mouseX, mouseY)?.let { showTooltip(g, listOf(literalText(it)), mouseX, mouseY) }
    }

    /**
     * Names the hovered icon-only button, or says that the lockout stops the hovered control; not
     * while a list opened from one of them covers that spot.
     */
    private fun renderButtonTooltip(g: GuiGraphicsCompat, mouseX: Int, mouseY: Int) {
        if (dropdown.visible || audioTrackDropdown.visible || subtitleDropdown.visible) return
        lockoutControls.firstOrNull { it.covers(mouseX, mouseY) && stoppedByLockout(it) }?.let { widget ->
            val name = buttonTooltips.firstOrNull { it.first === widget }?.let { tooltipTitle(it.second.key) }
            showTooltip(g, listOfNotNull(name, lockoutNotice()), mouseX, mouseY)
            return
        }
        val hovered = buttonTooltips.firstOrNull { (button, _) ->
            button.shown && button.isMouseOver(mouseX.toDouble(), mouseY.toDouble())
        } ?: return
        showTooltip(g, listOf(tooltipTitle(hovered.second.key)), mouseX, mouseY)
    }

    /** Top of the tab strip: directly under the title row ([modLabel] and the hover hint). */
    private fun tabStripY(): Int = 6 + font.lineHeight + 4

    /**
     * Places the tab buttons left to right under the title row and the settings-search box at the
     * right end of the same strip, then draws the strip's bottom rule.
     */
    private fun placeTabStrip(g: GuiGraphicsCompat, stripH: Int) {
        val y = tabStripY()
        val left = UiTheme.SCREEN_PADDING
        val right = width - UiTheme.SCREEN_PADDING
        g.fill(left, y + stripH - 1, right, y + stripH, UiTheme.PANEL_BORDER)
        var x = left
        for ((_, button) in tabButtons) {
            val w = button.preferredWidth(font)
            button.place(UiRect(x, y, w, stripH - 1))
            x += w + 2
        }
        placeSettingsSearch(x + 8, right, y, stripH)
    }

    /**
     * Splits the space between the tab strip and the footer into the section sidebar (left) and
     * the tab's content column (right), as in the UI renders. Both lie inside the panel drawn by
     * [drawSidebarPanel]. Without [hasSidebar] the content column takes the full width and the
     * sidebar rect is empty.
     */
    private fun contentAreas(stripH: Int, hasSidebar: Boolean): Pair<UiRect, UiRect> {
        val pad = UiTheme.SCREEN_PADDING
        val top = tabStripY() + stripH + 6
        val bottom = height - footerHeight() - 6
        val h = (bottom - top).coerceAtLeast(0)
        if (!hasSidebar) return UiRect(pad, top, 0, h) to UiRect(pad, top, (width - pad * 2).coerceAtLeast(0), h)
        val nav = when (tab) {
            MenuTab.COMING_SOON -> comingSoonNav
            MenuTab.AUDIO -> audioNav
            else -> advancedNav
        }
        // At most 3/10 of the window, so a small one keeps room for the settings.
        val maxW = (width * 3 / 10).coerceIn(SIDEBAR_MIN_W, SIDEBAR_MAX_W)
        val sideW = maxOf(width / 6, sectionNav.widthFor(nav) + PANEL_FRAME * 2).coerceIn(SIDEBAR_MIN_W, maxW)
        val side = UiRect(pad, top, sideW, h).inset(PANEL_FRAME)
        val mainX = side.right + UiTheme.PANEL_GAP
        val mainH = (h - UiTheme.PANEL_PADDING_Y * 2).coerceAtLeast(0)
        val mainW = (width - pad - UiTheme.PANEL_PADDING_X - mainX).coerceAtLeast(0)
        return side to UiRect(mainX, top + UiTheme.PANEL_PADDING_Y, mainW, mainH)
    }

    /**
     * Whether the open tab needs its sidebar. The sidebar only jumps to a setting, so it's left out
     * while every setting fits on the page at full width. Always measured at full width, so the
     * answer can't flip back and forth with the width it causes.
     */
    private fun needsSidebar(stripH: Int): Boolean {
        if (tab !in SIDEBAR_TABS) return false
        val full = contentAreas(stripH, hasSidebar = false).second
        return columnFor(tab)?.fitsWithoutScrolling(full.inset(UiTheme.PANEL_PADDING_X, UiTheme.PANEL_PADDING_Y)) == false
    }

    /**
     * Draws the panel of a [SIDEBAR_TABS] tab, with its sidebar unless [side] is empty, and returns
     * the area left for the settings.
     */
    private fun drawSettingsPanel(
        g: GuiGraphicsCompat, side: UiRect, main: UiRect, nav: List<SectionNav.Entry>, column: ScrollColumn,
    ): UiRect {
        if (side.w <= 0) {
            sectionNav.hide()
            g.drawPanelSprite(main)
            return main.inset(UiTheme.PANEL_PADDING_X, UiTheme.PANEL_PADDING_Y)
        }
        drawSidebarPanel(g, side, main)
        sectionNav.render(g, side, nav, column.firstDrawn)
        return main
    }

    /** The red panel around a tab's sidebar and content column, matching the tabs without one. */
    private fun drawSidebarPanel(g: GuiGraphicsCompat, side: UiRect, main: UiRect) {
        val x = side.x - PANEL_FRAME
        g.drawPanelSprite(UiRect(x, side.y - PANEL_FRAME, main.right + UiTheme.PANEL_PADDING_X - x, side.h + PANEL_FRAME * 2))
    }

    private fun footerHeight(): Int = font.lineHeight + 8

    /**
     * The footer bar: the credit to the original Dream Displays (LGPL attribution, kept visible on
     * every tab) and the mod version on the right. The renders' "Hover a setting" hint is left out:
     * each card now shows its explanation without hovering.
     */
    private fun drawFooter(g: GuiGraphicsCompat) {
        val top = height - footerHeight()
        g.fill(0, top, width, height, UiTheme.FOOTER_BG)
        g.fill(0, top, width, top + 1, UiTheme.PANEL_BORDER_DIM)
        val textY = top + (footerHeight() - font.lineHeight) / 2 + 1
        val bold = Style.EMPTY.withBold(true)
        val version = GeneralUtil.getPrettyModVersion()
        val versionX = width - UiTheme.SCREEN_PADDING - font.width(version)
        g.drawText(font, version, versionX, textY, UiTheme.ACCENT_VERSION, false)

        var x = UiTheme.SCREEN_PADDING
        val info = "\u24D8 "
        g.drawText(font, info, x, textY, UiTheme.TEXT_SECONDARY, false)
        x += font.width(info)
        val credit = ClientMessage.UI_FOOTER_CREDIT.component(
            literalText("Nova Display").withStyle(bold),
            literalText("Dream Displays").withStyle(bold),
            literalText("arnodoelinger").withStyle(bold),
        )
        val maxW = versionX - 12 - x
        if (font.width(credit) > maxW) {
            g.drawText(font, UiText.trim(font, credit.string, maxW), x, textY, UiTheme.TEXT_DIM, false)
            return
        }
        g.drawText(font, credit, x, textY, UiTheme.TEXT_DIM, false)
    }

    /** "No settings match" under the tab's (empty) column while a search finds nothing on it. */
    private fun drawSearchEmpty(g: GuiGraphicsCompat, main: UiRect) {
        g.drawText(
            font, ClientMessage.UI_SETTINGS_SEARCH_EMPTY.component().string,
            main.x, main.y + 4, UiTheme.TEXT_SECONDARY, false,
        )
    }

    /** Groups [rows] into card sections by label key, keeping [layout]'s order. */
    private fun cardSections(rows: List<SettingsSection.Row>, layout: List<SectionSpec>): List<SettingsCards.Section> {
        val byKey = rows.associateBy { it.labelKey }
        val placed = layout.flatMap { it.cards.map { c -> c.labelKey } }.toSet()
        val sections = layout.map { spec ->
            SettingsCards.Section(
                spec.titleKey,
                spec.cards.mapNotNull { c ->
                    if (c.planned) {
                        SettingsCards.Card(
                            null, c.subtitleKey, c.ownerOnly,
                            SettingsCards.Planned(c.labelKey, "${c.labelKey}.hint"),
                        )
                    } else {
                        byKey[c.labelKey]?.let {
                            val speakers = { c.novaAudio && WorldSpeakers.current != null && displayScreen.canHaveSpeakers }
                            SettingsCards.Card(
                                it, if (speakers()) ClientMessage.UI_SUBTITLE_AUDIO3D_SPEAKERS.key else c.subtitleKey, c.ownerOnly,
                                novaAudio = speakers,
                            )
                        }
                    }
                },
            )
        }.toMutableList()
        // A row no section names still gets a card, at the end, rather than silently vanishing.
        val leftover = rows.filter { it.labelKey !in placed }
        if (leftover.isNotEmpty()) {
            val last = sections.removeLastOrNull()
            sections += SettingsCards.Section(
                last?.titleKey ?: ClientMessage.UI_SETTINGS.key,
                (last?.cards ?: emptyList()) + leftover.map { SettingsCards.Card(it) },
            )
        }
        return sections.filter { it.cards.isNotEmpty() }
    }

    /**
     * Builds the scrolling columns: Playback (the video preview with Quality and Loop in its header,
     * then the search/suggestions strip), Access & sync (its cards, then the Sync Group block),
     * Advanced and Coming soon (their cards, listed in the sidebar too).
     */
    private fun buildColumns() {
        val playbackItems = mutableListOf<ScrollColumn.Item>()
        playbackItems += ScrollColumn.Item(
            measure = { w -> previewHeight(w) },
            draw = { g, r ->
                g.drawPanelSprite(r)
                preview.render(g, r, lastMouseX, lastMouseY)
            },
            hide = {
                previewWidgets.forEach { it.shown = false }
                dropdown.hide()
                audioTrackDropdown.hide()
                subtitleDropdown.hide()
            },
        )
        playbackItems += ScrollColumn.Item(
            // Sized to the room left under the preview (down to the smallest card that still shows a
            // thumbnail), so the search strip always fits on the first screen: at a full height it
            // didn't fit at GUI scale 3, and the column skipped it, so search vanished in game.
            measure = { w -> suggestionsHeight(w) },
            draw = { _, r ->
                suggestionsRect = r
                suggestions.shown = true
                suggestions.setVertical(false)
                suggestions.setCompactCards(false)
                suggestions.place(r)
                refreshRelatedVideos()
            },
            hide = {
                suggestionsRect = null
                suggestions.shown = false
            },
            visible = { !displayScreen.errored },
        )
        playbackColumn.items = playbackItems

        val accessItems = mutableListOf<ScrollColumn.Item>()
        accessSettings.appendTo(accessItems, mutableListOf())
        accessItems += ScrollColumn.Item(
            measure = { w -> queueSection.syncGroupHeight(w) },
            draw = { g, r -> queueSection.renderSyncGroup(g, r) },
            hide = { queueSection.hideSyncGroup() },
            visible = { settingsSearch.value.isBlank() },
        )
        accessColumn.items = accessItems

        val audioItems = mutableListOf<ScrollColumn.Item>()
        val audioNavList = mutableListOf<SectionNav.Entry>()
        audioSettings.appendTo(audioItems, audioNavList)
        speakerSection.appendTo(audioItems, audioNavList) {
            !displayScreen.errored && settingsSearch.value.isBlank()
        }
        audioPlanned.appendTo(audioItems, audioNavList)
        audioColumn.items = audioItems
        audioNav = audioNavList

        val advancedItems = mutableListOf<ScrollColumn.Item>()
        val advancedNavList = mutableListOf<SectionNav.Entry>()
        advancedSettings.appendTo(advancedItems, advancedNavList)
        advancedColumn.items = advancedItems
        advancedNav = advancedNavList

        val soonItems = mutableListOf<ScrollColumn.Item>()
        val soonNavList = mutableListOf<SectionNav.Entry>()
        soonItems += ScrollColumn.Item(
            measure = { font.lineHeight + 4 },
            draw = { g, r -> g.drawText(font, ClientMessage.UI_COMING_SOON_INTRO.component().string, r.x, r.y + 2, UiTheme.TEXT_SECONDARY, false) },
            visible = { settingsSearch.value.isBlank() },
        )
        comingSoon.appendTo(soonItems, soonNavList)
        comingSoonColumn.items = soonItems
        comingSoonNav = soonNavList
    }

    /** Search strip height: full cards when there's room under the preview, smaller cards when not. */
    private fun suggestionsHeight(width: Int): Int {
        val room = columnHeight - previewHeight(width) - ScrollColumn.GAP - SuggestionsPanel.STRIP_CHROME_H
        val viewport = room.coerceIn(SuggestionsPanel.MIN_CARD_VIEWPORT_H, SuggestionsPanel.FULL_CARD_VIEWPORT_H)
        return SuggestionsPanel.STRIP_CHROME_H + viewport
    }

    /**
     * The preview block: the video at 16:9 across the column plus its header and controls rows,
     * but never so tall that the search strip below doesn't fit, so the tab never needs scrolling.
     */
    private fun previewHeight(width: Int): Int {
        val chrome = PreviewSection.HEADER_H + UiTheme.PANEL_PADDING_Y + UiTheme.CONTROL_BUTTON + 6
        val natural = (width - UiTheme.PANEL_PADDING_X * 2) * 9 / 16 + chrome
        // What's left once the search strip has its full-size cards, but never below its own share.
        val besideSearch = columnHeight - ScrollColumn.GAP -
            SuggestionsPanel.STRIP_CHROME_H - SuggestionsPanel.FULL_CARD_VIEWPORT_H
        val cap = maxOf(PREVIEW_MIN_H, columnHeight * PREVIEW_MIN_SHARE / 100, besideSearch)
        return natural.coerceAtMost(cap)
    }

    /**
     * Right-aligns the settings-search box into the tab strip, between [minX] (just past the last
     * tab) and [maxX], so it never overlaps a tab label -- a narrow window gets a correspondingly
     * narrow box instead of clipping. [UiWidget.visibleWhen] (set once in [init], to [notErrored])
     * already covers the error-panel case; this only ever narrows that further for this one frame,
     * the same pattern [SettingsSection] itself uses to filter its rows.
     */
    private fun placeSettingsSearch(minX: Int, maxX: Int, stripY: Int, stripH: Int) {
        val boxH = font.lineHeight + 4
        val boxW = (maxX - minX).coerceIn(0, 110)
        if (boxW < 40) {
            // Too little room next to the tabs to be usable -- hide it rather than draw an
            // unreadably narrow sliver.
            settingsSearch.shown = false
            return
        }
        settingsSearch.place(UiRect(maxX - boxW, stripY + (stripH - boxH) / 2, boxW, boxH))
    }

    private fun resyncQualitySlider() {
        val ds = displayScreen
        val qualityList = ds.qualityList
        if (qualityList.size != prevQualityListSize) {
            prevQualityListSize = qualityList.size
            quality.step = qualityStep(qualityList.size)
            if (qualityList.isNotEmpty()) {
                // In Broadcast the handle should sit on the capped quality, not the user's saved value.
                quality.value = qualityFraction(
                    if (ds.qualityCap > 0) broadcastQuality().toString() else ds.quality.serialize()
                )
            }
        }
    }

    private fun resyncModeSlider() {
        sync.syncToCurrent()
        access.syncToCurrent()
    }

    private fun refreshRelatedVideos() {
        val ds = displayScreen
        val currentId = DreamServices.registry.getOrNull(CoreServices.SEARCH)?.extractVideoId(ds.videoUrl ?: "")
        if (currentId != null && currentId != lastSuggestedVideoId) {
            lastSuggestedVideoId = currentId
            suggestions.setRelatedTo(currentId)
        }
    }

    //? if >=1.21.11 {
    override fun keyPressed(event: KeyEvent): Boolean =
        handleHotkey(event.key(), event.modifiers()) || super.keyPressed(event)
    //?} else
    /*override fun keyPressed(keyCode: Int, scanCode: Int, modifiers: Int): Boolean =
        handleHotkey(keyCode, modifiers) || super.keyPressed(keyCode, scanCode, modifiers)*/

    private fun handleHotkey(key: Int, modifiers: Int): Boolean {
        if (modifiers and (MOD_CONTROL or MOD_ALT or MOD_SUPER) != 0) return false
        val coarse = modifiers and MOD_SHIFT != 0
        val seekStep = if (coarse) SEEK_STEP_COARSE_NANOS else SEEK_STEP_NANOS
        val volumeStep = if (coarse) VOLUME_STEP_COARSE else VOLUME_STEP
        if (::suggestions.isInitialized && suggestions.isTyping) return false
        if (::settingsSearch.isInitialized && settingsSearch.isTyping) return false
        if (::audioRange.isInitialized && audioRange.isTyping) return false
        val ds = displayScreen
        if (ds.errored) return false
        val displayId = DisplayId(ds.uuid)
        val playback = DreamServices.registry.get(CoreServices.PLAYBACK)
        val videoReady = ds.isVideoStarted
        val canSeek = videoReady && ds.canSeek() && !ds.isLive && ds.canSeekHere
        fun seekTo(nanos: Long) {
            val target = nanos.coerceIn(0L, ds.mediaPlayerDurationNanos.coerceAtLeast(0L))
            playback.seek(displayId, target / 1_000_000L)
        }
        fun nudgeVolume(delta: Double) {
            val next = (((volume.value + delta) / VOLUME_STEP).roundToInt() * VOLUME_STEP).coerceIn(0.0, 1.0)
            volume.value = next
            playback.setVolume(displayId, next.toFloat())
        }
        when (key) {
            KEY_SPACE -> {
                if (!ds.canControlPlayback) return false
                if (ds.isPaused) playback.play(displayId) else playback.pause(displayId)
            }
            KEY_LEFT -> if (canSeek) seekTo(ds.currentTimeNanos - seekStep) else return false
            KEY_RIGHT -> if (canSeek) seekTo(ds.currentTimeNanos + seekStep) else return false
            KEY_UP -> if (videoReady) nudgeVolume(volumeStep) else return false
            KEY_DOWN -> if (videoReady) nudgeVolume(-volumeStep) else return false
            KEY_M -> if (videoReady) playback.mute(displayId, !ds.muted) else return false
            in DIGIT_KEYS, in NUMPAD_DIGIT_KEYS -> {
                if (!canSeek) return false
                val digit = DIGIT_KEYS.indexOf(key).takeIf { it >= 0 } ?: NUMPAD_DIGIT_KEYS.indexOf(key)
                seekTo(ds.mediaPlayerDurationNanos / 10 * digit)
            }
            KEY_F -> {
                if (!videoReady || !ds.canPopoutHere) return false
                popout.openFullscreen(displayId, FullscreenMode.STANDARD)
                onClose()
            }
            KEY_P -> {
                if (!videoReady) return false
                if (ds.displayMode.isPoppedOut) popout.close(displayId)
                else if (ds.canPopoutHere) popout.openPip(displayId)
                else return false
                dropdown.hide()
            }
            else -> return false
        }
        return true
    }

    override fun onMouseScrolled(mouseX: Double, mouseY: Double, scrollX: Double, scrollY: Double): Boolean {
        val mx = mouseX.toInt()
        val my = mouseY.toInt()
        if (audioTrackDropdown.handleScroll(mx, my, scrollY) || subtitleDropdown.handleScroll(mx, my, scrollY)) return true
        if (scrollY == 0.0) return false
        // The suggestion cards scroll on their own; everywhere else the wheel moves the column.
        if (suggestionsRect?.contains(mx, my) == true) return false
        val steps = if (scrollY < 0) 1 else -1
        return columnFor(tab)?.scroll(mx, my, steps) ?: false
    }

    /** Presses the open tab's scroll bar. Not while the error panel shows instead of the tab. */
    private fun pressScrollBar(mouseX: Double, mouseY: Double): Boolean =
        !displayScreen.errored && columnFor(tab)?.press(mouseX, mouseY) == true

    private fun dragScrollBar(mouseY: Double): Boolean = columnFor(tab)?.drag(mouseY) == true

    /** Lets go of every tab's bar, in case the tab changed while one was held. */
    private fun releaseScrollBars(): Boolean =
        listOf(playbackColumn, audioColumn, accessColumn, advancedColumn, comingSoonColumn).count { it.release() } > 0

    /** A click on a sidebar setting scrolls the column to it. */
    private fun handleNavClick(mx: Int, my: Int): Boolean {
        if (tab !in SIDEBAR_TABS) return false
        val target = sectionNav.targetAt(mx, my) ?: return false
        columnFor(tab)?.scrollTo(target)
        return true
    }

    /** The scrolling column of [t], or null for the fixed-panel tabs (Queue, Owner). */
    private fun columnFor(t: MenuTab): ScrollColumn? = when (t) {
        MenuTab.PLAYBACK -> playbackColumn
        MenuTab.ACCESS -> accessColumn
        MenuTab.AUDIO -> audioColumn
        MenuTab.ADVANCED -> advancedColumn
        MenuTab.COMING_SOON -> comingSoonColumn
        MenuTab.QUEUE, MenuTab.MODERATION -> null
    }

    //? if >=1.21.11 {
    override fun onMouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        val mx = event.x().toInt()
        val my = event.y().toInt()
        // Unlike the suggestions panel's own nested search box, this one is a standalone screen
        // child -- clicking a slider or the video preview never calls into it, so it never notices
        // on its own that focus moved elsewhere. Tell it explicitly on every click outside its own
        // bounds, same as every other click dispatched here, before the vanilla child dispatch below.
        if (::settingsSearch.isInitialized && !settingsSearch.isMouseOver(mx.toDouble(), my.toDouble())) {
            settingsSearch.unfocus()
        }
        if (::audioRange.isInitialized) audioRange.finishTypingUnlessAt(mx.toDouble(), my.toDouble())
        val onPopoutButton = popoutButton.isMouseOver(mx.toDouble(), my.toDouble())
        if (dropdown.visible && MouseButtons.isLeft(event.button()) && !onPopoutButton && dropdown.handleClick(mx, my)) return true
        val onAudioTrackButton = audioTrackButton.isMouseOver(mx.toDouble(), my.toDouble())
        if (audioTrackDropdown.visible && MouseButtons.isLeft(event.button()) && !onAudioTrackButton && audioTrackDropdown.handleClick(
                mx,
                my
            )
        ) return true
        val onSubtitleButton = subtitleButton.isMouseOver(mx.toDouble(), my.toDouble())
        if (subtitleDropdown.visible && MouseButtons.isLeft(event.button()) && !onSubtitleButton && subtitleDropdown.handleClick(mx, my)) return true
        if (MouseButtons.isLeft(event.button()) && pressScrollBar(event.x(), event.y())) return true
        return handleNavClick(mx, my) || modLabel.handleClick(mx, my)
    }

    override fun onMouseDragged(event: MouseButtonEvent, dragX: Double, dragY: Double): Boolean =
        audioTrackDropdown.handleDrag(event.y().toInt()) || subtitleDropdown.handleDrag(event.y().toInt()) ||
            dragScrollBar(event.y())

    override fun onMouseReleased(event: MouseButtonEvent): Boolean =
        audioTrackDropdown.handleRelease() || subtitleDropdown.handleRelease() || releaseScrollBars() ||
            progress.commitDragIfActive()
    //?} else
    /*override fun onMouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean {
        val mx = mouseX.toInt()
        val my = mouseY.toInt()
        if (::settingsSearch.isInitialized && !settingsSearch.isMouseOver(mx.toDouble(), my.toDouble())) {
            settingsSearch.unfocus()
        }
        if (::audioRange.isInitialized) audioRange.finishTypingUnlessAt(mx.toDouble(), my.toDouble())
        val onPopoutButton = popoutButton.isMouseOver(mouseX, mouseY)
        if (dropdown.visible && button == 0 && !onPopoutButton && dropdown.handleClick(mx, my)) return true
        val onAudioTrackButton = audioTrackButton.isMouseOver(mouseX, mouseY)
        if (audioTrackDropdown.visible && button == 0 && !onAudioTrackButton && audioTrackDropdown.handleClick(mx, my)) return true
        val onSubtitleButton = subtitleButton.isMouseOver(mouseX, mouseY)
        if (subtitleDropdown.visible && button == 0 && !onSubtitleButton && subtitleDropdown.handleClick(mx, my)) return true
        if (button == 0 && pressScrollBar(mouseX, mouseY)) return true
        return handleNavClick(mx, my) || modLabel.handleClick(mx, my)
    }

    override fun onMouseDragged(mouseX: Double, mouseY: Double, button: Int, dragX: Double, dragY: Double): Boolean =
        audioTrackDropdown.handleDrag(mouseY.toInt()) || subtitleDropdown.handleDrag(mouseY.toInt()) ||
            dragScrollBar(mouseY)

    override fun onMouseReleased(mouseX: Double, mouseY: Double, button: Int): Boolean =
        audioTrackDropdown.handleRelease() || subtitleDropdown.handleRelease() || releaseScrollBars() ||
            progress.commitDragIfActive()*/

    override fun isPauseScreen(): Boolean = false

    override fun removed() {
        if (::preview.isInitialized) preview.close()
        super.removed()
    }

    override fun minContentSize(): Pair<Int, Int> = MIN_CONTENT_W to MIN_CONTENT_H

    private fun broadcastQuality(): Int {
        val ds = displayScreen
        val cap = ds.qualityCap
        return ds.qualityList.filter { it <= cap }.maxOrNull() ?: cap
    }

    private fun qualityStep(size: Int): Double = 1.0 / max(1, size - 1)

    private fun qualityFraction(q: String): Double {
        val list = displayScreen.qualityList
        if (list.isEmpty()) return 0.0
        val target = q.replace("p", "").toIntOrNull() ?: 1080
        val closest = list.minByOrNull { abs(target - it) } ?: return 0.0
        return list.indexOf(closest) / max(1, list.size - 1).toDouble()
    }

    private fun qualityFromFraction(v: Double): String {
        val list = displayScreen.qualityList
        if (list.isEmpty()) return "144"
        val idx = (v * (list.size - 1)).roundToInt().coerceIn(0, list.size - 1)
        return list[idx].toString()
    }

    /** Bottom of the slider (fraction 0.0) always means "Auto": `null`, use each viewer's own default. */
    private fun audioRangeFraction(blocks: Int?): Double {
        if (blocks == null) return 0.0
        val clamped = blocks.coerceIn(AUDIO_RANGE_MIN, AUDIO_RANGE_MAX)
        return (clamped - AUDIO_RANGE_MIN).toDouble() / (AUDIO_RANGE_MAX - AUDIO_RANGE_MIN)
    }

    private fun audioRangeFromFraction(fraction: Double): Int? {
        if (fraction <= 0.0) return null
        return (AUDIO_RANGE_MIN + fraction * (AUDIO_RANGE_MAX - AUDIO_RANGE_MIN)).roundToInt()
    }

    private fun audioRangeLabel(blocks: Int?): String =
        blocks?.toString() ?: ClientMessage.MODE_AUDIO_RANGE_AUTO.component().string

    companion object {
        private const val SEEK_STEP_NANOS = 5_000_000_000L
        private const val VOLUME_STEP = 0.025
        private const val AUDIO_RANGE_MIN = AudioRange.MIN
        private const val AUDIO_RANGE_MAX = AudioRange.MAX
        private const val AUDIO_RANGE_STEP = 8
        private const val AUDIO_RANGE_STEP_FRACTION = AUDIO_RANGE_STEP.toDouble() / (AUDIO_RANGE_MAX - AUDIO_RANGE_MIN)
        private const val SEEK_STEP_COARSE_NANOS = 15_000_000_000L
        private const val VOLUME_STEP_COARSE = 0.05
        private const val KEY_SPACE = InputConstants.KEY_SPACE
        private const val KEY_F = InputConstants.KEY_F
        private const val KEY_M = InputConstants.KEY_M
        private const val KEY_P = InputConstants.KEY_P
        private const val KEY_RIGHT = InputConstants.KEY_RIGHT
        private const val KEY_LEFT = InputConstants.KEY_LEFT
        private const val KEY_DOWN = InputConstants.KEY_DOWN
        private const val KEY_UP = InputConstants.KEY_UP

        private val DIGIT_KEYS = intArrayOf(
            InputConstants.KEY_0, InputConstants.KEY_1, InputConstants.KEY_2, InputConstants.KEY_3,
            InputConstants.KEY_4, InputConstants.KEY_5, InputConstants.KEY_6, InputConstants.KEY_7,
            InputConstants.KEY_8, InputConstants.KEY_9,
        )
        private val NUMPAD_DIGIT_KEYS = intArrayOf(
            InputConstants.KEY_NUMPAD0, InputConstants.KEY_NUMPAD1, InputConstants.KEY_NUMPAD2,
            InputConstants.KEY_NUMPAD3, InputConstants.KEY_NUMPAD4, InputConstants.KEY_NUMPAD5,
            InputConstants.KEY_NUMPAD6, InputConstants.KEY_NUMPAD7, InputConstants.KEY_NUMPAD8,
            InputConstants.KEY_NUMPAD9,
        )

        //? if >=1.21.11 {
        private const val MOD_CONTROL = InputConstants.MOD_CONTROL
        private const val MOD_ALT = InputConstants.MOD_ALT
        private const val MOD_SUPER = InputConstants.MOD_SUPER
        private const val MOD_SHIFT = InputConstants.MOD_SHIFT
        //?} else
        /*private const val MOD_CONTROL = 0x2; private const val MOD_ALT = 0x4; private const val MOD_SUPER = 0x8
        private const val MOD_SHIFT = 0x1*/
        private const val MIN_CONTENT_W = 640
        private const val MIN_CONTENT_H = 410

        private fun syncModeLabel(mode: PlaybackMode): String = when (mode) {
            PlaybackMode.LOCAL -> ClientMessage.MODE_LOCAL.key
            PlaybackMode.SYNCED -> ClientMessage.MODE_SYNCED.key
            PlaybackMode.WATCH_PARTY -> ClientMessage.MODE_WATCH_PARTY.key
            PlaybackMode.BROADCAST -> ClientMessage.MODE_BROADCAST.key
        }

        /** The modes [ds] shows: the speaker levels only with Nova Audio, and not on a display that can't have speakers. */
        private fun audio3dModes(ds: DisplayScreen): List<Audio3dMode> =
            if (WorldSpeakers.current == null || !ds.canHaveSpeakers) [Audio3dMode.OFF, Audio3dMode.STANDARD] else Audio3dMode.entries

        /** Whether [mode] can be chosen on [ds]: a speaker level needs the speakers it adds. */
        private fun audio3dWorks(mode: Audio3dMode, ds: DisplayScreen): Boolean {
            if (mode < Audio3dMode.ENHANCED) return true
            if (!ds.canHaveSpeakers) return false
            return WorldSpeakers.current?.ofDisplay(ds.uuid).orEmpty().any { it.place.isRear == (mode == Audio3dMode.ADVANCED) }
        }

        /** What the saved speaker level amounts to on [ds]: the highest mode up to it that works there. */
        private fun audio3dLevel(ds: DisplayScreen): Audio3dMode {
            val saved = when (ds.speakerLevel) {
                SpeakerLevel.STANDARD -> Audio3dMode.STANDARD
                SpeakerLevel.ENHANCED -> Audio3dMode.ENHANCED
                SpeakerLevel.ADVANCED -> Audio3dMode.ADVANCED
            }
            return Audio3dMode.entries.last { it <= saved && audio3dWorks(it, ds) }
        }

        /** The menu's view of the saved setting: any level other than off, such as an earlier ULTRA, counts as on. */
        private fun audio3dMode(ds: DisplayScreen): Audio3dMode =
            if (ClientState.current.config.audioAcoustics == AcousticQuality.OFF) Audio3dMode.OFF else audio3dLevel(ds)

        private fun applyAudio3dMode(mode: Audio3dMode, ds: DisplayScreen) {
            val config = ClientState.current.config
            val quality = if (mode == Audio3dMode.OFF) AcousticQuality.OFF else AcousticQuality.ADVANCED
            config.audioAcoustics = quality
            // Off and on count for every display, the speaker level for this one. A saved level that already comes down
            // to [mode] stays, for when the display gets its speakers back.
            if (mode != audio3dLevel(ds)) when (mode) {
                Audio3dMode.OFF -> {}
                Audio3dMode.STANDARD -> ds.speakerLevel = SpeakerLevel.STANDARD
                Audio3dMode.ENHANCED -> ds.speakerLevel = SpeakerLevel.ENHANCED
                Audio3dMode.ADVANCED -> ds.speakerLevel = SpeakerLevel.ADVANCED
            }
            config.save()
            DreamServices.registry.getOrNull(CoreServices.ACOUSTICS)?.setGlobalQuality(quality)
        }

        private fun audio3dModeLabel(mode: Audio3dMode): String = when (mode) {
            Audio3dMode.OFF -> ClientMessage.MODE_AUDIO_OFF.key
            Audio3dMode.STANDARD ->
                if (WorldSpeakers.current == null) ClientMessage.MODE_AUDIO_ON.key else ClientMessage.MODE_AUDIO_STANDARD.key
            Audio3dMode.ENHANCED -> ClientMessage.MODE_AUDIO_ENHANCED.key
            Audio3dMode.ADVANCED -> ClientMessage.MODE_AUDIO_ADVANCED.key
        }

        /** Rows shown on the Access & sync tab. */
        private val ACCESS_TAB_ROWS = setOf(ClientMessage.BUTTON_SYNCHRONIZATION.key, ClientMessage.BUTTON_ACCESS.key)

        /** Rows shown on the Audio tab. */
        private val AUDIO_TAB_ROWS = setOf(ClientMessage.BUTTON_AUDIO3D.key, ClientMessage.BUTTON_AUDIO_RANGE.key)

        /** Rows shown on the Advanced tab; every row on none of these lists is on the Playback tab. */
        private val ADVANCED_TAB_ROWS = setOf(ClientMessage.BUTTON_BRIGHTNESS.key, ClientMessage.BUTTON_POWERED.key)

        /** Tabs that show the section sidebar when they have to scroll; the others never need it. */
        private val SIDEBAR_TABS = setOf(MenuTab.AUDIO, MenuTab.ADVANCED, MenuTab.COMING_SOON)

        /** Width of the panel sprite's border, which the sidebar stays inside of. */
        private const val PANEL_FRAME = 2
        private const val SIDEBAR_MIN_W = 90
        private const val SIDEBAR_MAX_W = 190
        private const val PREVIEW_MIN_H = 130

        /** The player's share of the Playback column when there's no room for full-size search cards. */
        private const val PREVIEW_MIN_SHARE = 45

        /** Playback tab: just the basics, in the player's header row (volume is on the player). */
        private val PLAYBACK_SECTIONS = listOf(
            SectionSpec(
                ClientMessage.UI_SECTION_PLAYER.key, listOf(
                    CardSpec(ClientMessage.BUTTON_LOOP.key, ClientMessage.UI_SUBTITLE_LOOP.key),
                    CardSpec(ClientMessage.BUTTON_QUALITY.key),
                ),
            ),
        )

        /** Access & sync tab sections: Sync (Playback mode) and Permissions (Access). */
        private val ACCESS_SECTIONS = listOf(
            SectionSpec(
                ClientMessage.UI_SECTION_SYNC.key,
                listOf(CardSpec(ClientMessage.BUTTON_SYNCHRONIZATION.key, ownerOnly = true)),
            ),
            SectionSpec(
                ClientMessage.UI_SECTION_PERMISSIONS.key,
                listOf(CardSpec(ClientMessage.BUTTON_ACCESS.key, ownerOnly = true)),
            ),
        )

        /** Advanced tab section: Video (Brightness, Powered). */
        private val ADVANCED_SECTIONS = listOf(
            SectionSpec(
                ClientMessage.UI_SECTION_VIDEO.key, listOf(
                    CardSpec(ClientMessage.BUTTON_BRIGHTNESS.key),
                    CardSpec(ClientMessage.BUTTON_POWERED.key, ClientMessage.UI_SUBTITLE_POWERED.key, ownerOnly = true),
                ),
            ),
        )

        /** Audio tab section: 3D audio and Audio range. The speakers below it are a [SpeakerSection]. */
        private val AUDIO_SECTIONS = listOf(
            SectionSpec(
                ClientMessage.UI_SECTION_AUDIO.key, listOf(
                    CardSpec(ClientMessage.BUTTON_AUDIO3D.key, ClientMessage.UI_SUBTITLE_AUDIO3D.key, novaAudio = true),
                    CardSpec(ClientMessage.BUTTON_AUDIO_RANGE.key, ownerOnly = true),
                ),
            ),
        )

        /** Planned audio features, on the Coming soon tab and at the bottom of the Audio tab. */
        private val AUDIO_PLANNED = listOf(
            planned("nova_volume"),
            planned("full_surround"),
            planned("indoor_outdoor"),
            planned("linked_speakers"),
        )

        /**
         * Coming soon tab: every planned feature, grouped by the tab it will live on. Each one was
         * checked against how displays work (#128); Redstone was dropped, since displays are
         * drawn over ordinary blocks and have no block of their own for redstone to read.
         */
        private val COMING_SOON_SECTIONS = listOf(
            SectionSpec(
                ClientMessage.UI_SECTION_PLAYER.key, listOf(
                    planned("idle_screen", ownerOnly = true),
                    planned("auto_off", ownerOnly = true),
                ),
            ),
            SectionSpec(ClientMessage.UI_SECTION_AUDIO.key, AUDIO_PLANNED),
            SectionSpec(
                ClientMessage.UI_SECTION_QUEUE.key, listOf(
                    planned("playlists"),
                    planned("vote_skip"),
                    planned("requests"),
                ),
            ),
            SectionSpec(
                ClientMessage.UI_SECTION_SYNC.key, listOf(planned("video_walls", ownerOnly = true)),
            ),
            SectionSpec(
                ClientMessage.UI_SECTION_PERMISSIONS.key, listOf(
                    planned("whitelist", ownerOnly = true),
                    planned("transfer", ownerOnly = true),
                ),
            ),
        )

        private val SYNC_MODES = [PlaybackMode.LOCAL, PlaybackMode.SYNCED, PlaybackMode.BROADCAST]

        private fun accessModesFor(ds: DisplayScreen): List<DisplayAccess> =
            if (ds.supportsRegionAccess || ds.ownAccess == DisplayAccess.REGION) {
                [DisplayAccess.EVERYONE, DisplayAccess.STAFF, DisplayAccess.REGION, DisplayAccess.LOCKED]
            } else {
                [DisplayAccess.EVERYONE, DisplayAccess.STAFF, DisplayAccess.LOCKED]
            }

        private fun accessLevelLabel(access: DisplayAccess): String = when (access) {
            DisplayAccess.EVERYONE -> ClientMessage.ACCESS_EVERYONE.key
            DisplayAccess.STAFF -> ClientMessage.ACCESS_STAFF.key
            DisplayAccess.REGION -> ClientMessage.ACCESS_REGION.key
            DisplayAccess.LOCKED -> ClientMessage.ACCESS_LOCKED.key
        }

        /**
         * Opens the menu for [displayScreen].
         */
        fun open(displayScreen: DisplayScreen) {
            Screens.setScreen(Minecraft.getInstance(), DisplayMenu(displayScreen))
        }
    }
}

/**
 * Which section a setting card goes in, with its subtitle and OWNER ONLY badge. A [planned] card is
 * a feature the code doesn't have yet (COMING SOON); its description is the `<labelKey>.hint` key.
 */
private class CardSpec(
    val labelKey: String,
    val subtitleKey: String? = null,
    val ownerOnly: Boolean = false,
    val planned: Boolean = false,
    val novaAudio: Boolean = false,
)

/** A COMING SOON card for the planned feature `dreamdisplays.ui.planned.<id>`. */
private fun planned(id: String, ownerOnly: Boolean = false) =
    CardSpec("dreamdisplays.ui.planned.$id", ownerOnly = ownerOnly, planned = true)

/** A card section of a [DisplayMenu] tab: its heading and cards, in order. */
private class SectionSpec(val titleKey: String, val cards: List<CardSpec>)

/**
 * The menu's levels of 3D audio. ENHANCED adds the front speakers in the world and ADVANCED the rear ones, so
 * both need an add-on that has them. The engine's ULTRA behaves exactly like its ADVANCED so far, so the menu
 * doesn't offer it (#163, #169).
 */
private enum class Audio3dMode { OFF, STANDARD, ENHANCED, ADVANCED }
