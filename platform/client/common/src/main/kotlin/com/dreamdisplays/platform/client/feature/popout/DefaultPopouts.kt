package com.dreamdisplays.platform.client.feature.popout

import com.dreamdisplays.platform.client.display.mode.window
import com.dreamdisplays.platform.client.display.mode.DisplayMode
import com.dreamdisplays.api.display.model.property.DisplayId
import com.dreamdisplays.api.media.sink.VideoFrameSink
import com.dreamdisplays.core.popout.WindowConfig
import com.dreamdisplays.platform.client.display.registry.LiveDisplays
import com.dreamdisplays.platform.client.feature.pip.PipOverlays
import com.dreamdisplays.shared.playback.FullscreenMode

/**
 * [Popouts] that delegates to the [ScreenPopout] of each display.
 */
class DefaultPopouts : AbstractPopouts() {
    override fun openWindow(displayId: DisplayId, config: WindowConfig): VideoFrameSink? {
        screen(displayId)?.activateWindowMode()
        return null
    }

    override fun openPip(displayId: DisplayId): VideoFrameSink? {
        screen(displayId)?.activatePipMode()
        return null
    }

    override fun close(displayId: DisplayId) {
        screen(displayId)?.deactivatePopout()
    }

    override fun openFullscreen(displayId: DisplayId, mode: FullscreenMode) {
        screen(displayId)?.activateFullscreenMode(mode)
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
}
