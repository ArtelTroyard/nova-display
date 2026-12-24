// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.media.player.managers

/**
 * Counts how often a player had to look up its stream again. One cut can be reported up to four times (video
 * link refused, audio link refused, audio ended, video ended early), so a report that arrives while a new
 * lookup is already on its way belongs to the same cut and doesn't use up another try (#183).
 *
 * Only used from the player's control thread.
 */
internal class StallTries(private val nanoTime: () -> Long = System::nanoTime) {
    private var lastStallNanos = 0L
    private var used = 0

    /**
     * Notes a stall. [recovering] says a new lookup is already waiting or running.
     *
     * @return `null` when the report belongs to a stall that is already being handled, otherwise whether it
     * follows another one closely.
     */
    fun report(recovering: Boolean): Boolean? {
        if (recovering) return null
        val now = nanoTime()
        val repeated = lastStallNanos != 0L && now - lastStallNanos < REPEATED_STALL_WINDOW_NS
        lastStallNanos = now
        if (!repeated) used = 0
        return repeated
    }

    /** Uses up one try and returns its number, starting at 1. */
    fun next(): Int = ++used

    private companion object {
        const val REPEATED_STALL_WINDOW_NS = 90_000_000_000L
    }
}
