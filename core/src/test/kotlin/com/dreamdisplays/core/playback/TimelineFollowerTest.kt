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
        var durationMs = 36_000_000L
        override val mediaPlayerDurationNanos get() = durationMs * 1_000_000L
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

    /** A 10 s clip on loop whose every pass takes [passMs] because reopening it costs time. */
    private fun runShortLoop(seconds: Int, passMs: Long, seekAtSecond: Int = -1): FakePlayer {
        var now = 0L
        val player = FakePlayer().also { it.durationMs = 10_000L }
        val follower = TimelineFollower(player, tuning) { now }
        var originMs = 0L // when the local pass that is playing started
        var handled = 0
        for (t in 0..seconds) {
            now = 1_000_000_000L + t * 1_000_000_000L
            val nowMs = t * 1_000L
            while (nowMs - originMs >= passMs) originMs += passMs
            player.positionMs = (nowMs - originMs).coerceAtMost(9_999L)
            if (t % 5 != 0 && t != seekAtSecond) continue
            val shift = if (seekAtSecond in 0..t) 4_000L else 0L
            follower.apply((nowMs + shift) % 10_000L, serverTimeMs = 0L, paused = false, loop = true)
            if (player.seeks.size > handled) {
                handled = player.seeks.size
                originMs = nowMs + 1_500L - player.seeks.last() // lands after the reopen
            }
        }
        return player
    }

    @Test
    fun shortLoopingClipIsNotRestartedOnEveryPass() {
        // #1: a 10 s clip was sent back to about 2 s from about 7 s again and again.
        val player = runShortLoop(120, passMs = 11_000L)
        assertTrue(player.seeks.size <= 3, "corrected ${player.seeks.size} times: ${player.seeks}")
    }

    @Test
    fun seekOnShortLoopingClipAppliesAtOnce() {
        val still = runShortLoop(22, passMs = 10_000L)
        val sought = runShortLoop(22, passMs = 10_000L, seekAtSecond = 22)
        assertEquals(0, still.seeks.size)
        assertEquals(1, sought.seeks.size)
    }
}
