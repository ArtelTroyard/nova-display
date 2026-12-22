package com.dreamdisplays.platform.client.feature.popout

import com.dreamdisplays.platform.client.display.mode.window
import com.dreamdisplays.platform.client.display.mode.DisplayMode
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.media.sink.VideoFrameSink
import com.dreamdisplays.core.popout.WindowConfig
import com.dreamdisplays.core.protocol.common.packets.PipPin
import com.dreamdisplays.platform.client.DreamDisplaysInit
import com.dreamdisplays.platform.client.display.registry.LiveDisplays
import com.dreamdisplays.platform.client.feature.pip.PipOverlays
import com.dreamdisplays.platform.client.runtime.Stores
import com.dreamdisplays.shared.playback.FullscreenMode

/**
 * [Popouts] that delegates to the [ScreenPopout] of each display and pins
 * PiP state on the server.
 */
class DefaultPopouts : AbstractPopouts() {
    override fun openWindow(displayId: DisplayId, config: WindowConfig): VideoFrameSink? {
        unpinIfReplaced(displayId) { screen(displayId)?.activateWindowMode() }
        return null
    }

    override fun openPip(displayId: DisplayId): VideoFrameSink? {
        screen(displayId)?.activatePipMode()
        if (isPipOpen(displayId)) pin(displayId, pinned = true)
        return null
    }

    override fun close(displayId: DisplayId) {
        unpinIfReplaced(displayId) { screen(displayId)?.deactivatePopout() }
    }

    override fun openFullscreen(displayId: DisplayId, mode: FullscreenMode) {
        unpinIfReplaced(displayId) { screen(displayId)?.activateFullscreenMode(mode) }
    }

    override fun closeFullscreen(displayId: DisplayId) {
        screen(displayId)?.deactivateFullscreen()
    }

    override fun isFullscreenOpen(displayId: DisplayId): Boolean = screen(displayId)?.displayMode is DisplayMode.Fullscreen

    override fun closeAll() {
        LiveDisplays.current.getScreens().forEach { it.deactivatePopout() }
        PipOverlays.current.closeAll()
    }

    override fun isWindowOpen(displayId: DisplayId): Boolean = screen(displayId)?.displayMode?.window != null

    override fun isPipOpen(displayId: DisplayId): Boolean = screen(displayId)?.displayMode is DisplayMode.Pip

    private fun screen(displayId: DisplayId) = LiveDisplays.current.screens[displayId.uuid]

    /**
     * Runs [change] and forgets the PiP pin if it closed the display's PiP overlay. A pin that
     * outlives its overlay reopens it the next time the display loads.
     */
    private fun unpinIfReplaced(displayId: DisplayId, change: () -> Unit) {
        val wasPip = isPipOpen(displayId)
        change()
        if (wasPip && !isPipOpen(displayId)) pin(displayId, pinned = false)
    }

    private fun pin(displayId: DisplayId, pinned: Boolean) {
        Stores.settings.setPipOpen(displayId.uuid, pinned)
        DreamDisplaysInit.sendPacket(PipPin(displayId.uuid, pinned = pinned))
    }
}
