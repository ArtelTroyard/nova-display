// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.core.playback

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TimelineFollowerTest {
    private val tuning = TimelineTuning(
        catchUpToleranceMs = 1_500L,
        aheadToleranceMs = 3_500L,
        seekLeadMs = 2_500L,
        seekCooldownMs = 7_000L,
        maxLeadMs = 20_000L,
        leadMarginMs = 500L,
        maxBackoffShift = 3,
        maxBackoffToleranceMs = 10_000L,
        endMarginMs = 500L,
    )

    /** A player whose position the test sets directly; records every seek. */
    private class FakePlayer : TimelineTarget {
        var positionMs = 0L
        val seeks = mutableListOf<Long>()
        override val mediaGeneration = 1L
        override val isWaitingForInitialTimeline = false
        override val videoStarted = true
        override val isPaused = false
        override val isLive = false
        override val currentTimeNanos get() = positionMs * 1_000_000L
        override val mediaPlayerDurationNanos = 36_000_000L * 1_000_000L
        override fun markInitialTimelineReady() {}
        override fun primeTimelineStart(positionNanos: Long) {}
        override fun beginPlaybackPaused(desiredPaused: Boolean) {}
        override fun applyServerPaused(paused: Boolean) {}
        override fun waitForMFInit(action: () -> Unit) = action()
        override fun isClockRunning() = true
        override fun canSeek() = true
        override fun seekVideoTo(nanos: Long) {
            seeks += nanos / 1_000_000L
        }
        override fun clearRenderedFrameForTimeline() {}
    }

    /** Sends a server packet every 5 s for [seconds] s while [local] gives the player's position. */
    private fun run(seconds: Int, local: (serverMs: Long) -> Long): FakePlayer {
        var now = 0L
        val player = FakePlayer()
        val follower = TimelineFollower(player, tuning) { now }
        for (t in 0..seconds step 5) {
            now = t * 1_000_000_000L
            val serverMs = 1_000_000L + t * 1_000L
            player.positionMs = local(serverMs)
            follower.apply(serverMs, serverTimeMs = 0L, paused = false, loop = false)
        }
        return player
    }

    @Test
    fun displayThatKeepsRunningAheadBacksOff() {
        // Before #139 this corrected every 10 s forever: 13 times in two minutes. Now 6, further apart each time.
        val player = run(120) { serverMs -> serverMs + 5_000L }
        assertTrue(player.seeks.size <= 6, "corrected ${player.seeks.size} times: ${player.seeks}")
    }

    @Test
    fun displayThatKeepsFallingBehindBacksOff() {
        val player = run(120) { serverMs -> serverMs - 20_000L }
        assertTrue(player.seeks.size <= 6, "corrected ${player.seeks.size} times: ${player.seeks}")
    }

    @Test
    fun oneOffDriftIsCorrectedOnceThenFollowsNormally() {
        // Behind by 4 s at the start only; after the correction the player keeps pace.
        val player = run(60) { serverMs -> if (serverMs < 1_003_000L) serverMs - 4_000L else serverMs }
        assertEquals(1, player.seeks.size)
    }

    @Test
    fun inSyncDisplayNeverSeeks() {
        val player = run(60) { serverMs -> serverMs + 200L }
        assertEquals(0, player.seeks.size)
    }
}
