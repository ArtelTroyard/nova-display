// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.core.playback

import com.dreamdisplays.api.playback.model.PlaybackMode

/**
 * What a client tells the server when a looping video starts over by itself.
 */
object LoopRestart {
    /**
     * `true` when the server has to hear about the restart. On a synced display that loops it must
     * not: the server's clock already wraps on its own, and reporting "seek to 0" moved that clock
     * for every viewer and for the linked display. Two linked displays a little out of step then
     * kept throwing each other forward, so a 10 s clip was cut short on every pass (#1).
     *
     * The other cases still report, because nothing else moves the clock back there: a watch party's
     * timeline doesn't loop, and neither does a display with Loop off that a fullscreen session repeats.
     */
    fun movesServerClock(mode: PlaybackMode, displayLoops: Boolean): Boolean =
        !(mode == PlaybackMode.SYNCED && displayLoops)
}
