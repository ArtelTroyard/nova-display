// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.core.playback

import com.dreamdisplays.api.media.player.LoopStart
import com.dreamdisplays.api.playback.model.PlaybackMode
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
        override var isWaitingForInitialTimeline = false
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
        var blanked = 0
        override fun clearRenderedFrameForTimeline() {
            blanked++
        }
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

    /**
     * A display that falls 2 s behind at the start and whose corrections each cost [costs] ms to restart,
     * in order (the last one repeats). Returns how far behind it is after [seconds] s, and its seek count.
     */
    private fun runRestarts(seconds: Int, costs: List<Long>): Pair<Long, Int> {
        var now = 0L
        var behindMs = 2_000L
        val player = FakePlayer()
        val follower = TimelineFollower(player, tuning) { now }
        for (t in 5..seconds step 5) {
            now = t * 1_000_000_000L
            val serverMs = 1_000_000L + t * 1_000L
            player.positionMs = serverMs - behindMs
            val before = player.seeks.size
            follower.apply(serverMs, serverTimeMs = 0L, paused = false, loop = false)
            if (player.seeks.size > before) {
                behindMs = serverMs - (player.seeks.last() - costs[before.coerceAtMost(costs.lastIndex)])
            }
        }
        return behindMs to player.seeks.size
    }

    @Test
    fun correctionThatLandsTooEarlyOrLateIsLinedUpLater() {
        // A quick restart used to leave the display 2.5 s ahead for the whole video, and a slow one could
        // leave it up to 10 s behind.
        for (cost in listOf(0L, 500L, 2_500L, 5_000L, 12_000L)) {
            val (behindMs, seeks) = runRestarts(300, listOf(cost))
            assertTrue(behindMs in -1_500L..1_500L, "a restart that costs $cost ms ends $behindMs ms behind")
            assertTrue(seeks <= 3, "a restart that costs $cost ms needed $seeks corrections")
        }
    }

    @Test
    fun displayWithUnpredictableRestartsIsRarelyRestarted() {
        // Restarts that are instant and very slow in turn never land well. The wait between tries grows to
        // 8 minutes with at most two corrections each, plus the shorter waits before that: about 21 an hour.
        for (slow in listOf(6_000L, 9_000L, 12_000L)) {
            val (_, seeks) = runRestarts(3_600, List(1_000) { if (it % 2 == 0) 0L else slow })
            assertTrue(seeks <= 21, "corrected $seeks times in an hour with $slow ms restarts")
        }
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

    /**
     * Two linked displays looping a 10 s clip, [offsetMs] out of step, each following its own copy of
     * the server's clock. With [reportLoops] a display that starts over also moves both clocks to 0,
     * as the client did before. Returns how many passes were cut short by a correction.
     */
    private fun runLinkedPair(seconds: Int, offsetMs: Long, reportLoops: Boolean): Int {
        val durationMs = 10_000L
        var now = 1_000_000_000L
        val players = List(2) { FakePlayer().also { p -> p.durationMs = durationMs } }
        val followers = players.map { TimelineFollower(it, tuning) { now } }
        val handled = IntArray(2)
        var clockStartMs = 0L
        players[1].positionMs = offsetMs
        for (ms in 0L..seconds * 1_000L step 50L) {
            now = 1_000_000_000L + ms * 1_000_000L
            var send = ms % 5_000L == 0L
            for (player in players) {
                player.positionMs += 50L
                if (player.positionMs < durationMs) continue
                player.positionMs = 0L
                if (reportLoops) {
                    clockStartMs = ms
                    send = true
                }
            }
            if (!send) continue
            followers.forEachIndexed { i, follower ->
                follower.apply((ms - clockStartMs) % durationMs, serverTimeMs = 0L, paused = false, loop = true)
                if (players[i].seeks.size > handled[i]) {
                    handled[i] = players[i].seeks.size
                    players[i].positionMs = players[i].seeks.last()
                }
            }
        }
        return players.sumOf { it.seeks.size }
    }

    @Test
    fun linkedLoopingPairDoesNotKeepRestartingEachOther() {
        val before = runLinkedPair(120, offsetMs = 2_500L, reportLoops = true)
        assertTrue(before >= 10, "the old behavior should reproduce, but only corrected $before times")
        val now = runLinkedPair(120, offsetMs = 2_500L, reportLoops = false)
        assertTrue(now <= 2, "corrected $now times")
    }

    /**
     * Two linked displays on the same server clock whose passes take [passMs] of a 10 s clip. Returns
     * how far apart they get after the first minute and how many passes a correction cut short.
     */
    private fun runAligningPair(passMs: Long, offsetMs: Long, align: Boolean): Pair<Long, Int> {
        val durationMs = 10_000L
        var now = 1_000_000_000L
        val players = List(2) { FakePlayer().also { p -> p.durationMs = durationMs } }
        val followers = players.map { TimelineFollower(it, tuning) { now } }
        val waitUntil = LongArray(2) { -1L }
        var widest = 0L
        players[1].positionMs = offsetMs
        for (ms in 0L..300_000L step 10L) {
            now = 1_000_000_000L + ms * 1_000_000L
            players.forEachIndexed { i, player ->
                if (waitUntil[i] >= 0L) {
                    if (ms < waitUntil[i]) return@forEachIndexed
                    waitUntil[i] = -1L
                    player.positionMs = 0L
                    return@forEachIndexed
                }
                player.positionMs += 10L
                if (player.positionMs < passMs) return@forEachIndexed
                val start = if (align) followers[i].nextLoopStart() else LoopStart.NOW
                if (start.waitMs > 0L) waitUntil[i] = ms + start.waitMs else player.positionMs = start.positionMs
            }
            if (ms % 5_000L == 0L) followers.forEachIndexed { i, follower ->
                val before = players[i].seeks.size
                follower.apply(ms % durationMs, serverTimeMs = 0L, paused = false, loop = true)
                if (players[i].seeks.size > before) players[i].positionMs = players[i].seeks.last()
            }
            if (ms < 60_000L) continue
            val gap = kotlin.math.abs(players[0].positionMs - players[1].positionMs)
            widest = maxOf(widest, minOf(gap, durationMs - gap))
        }
        return widest to players.sumOf { it.seeks.size }
    }

    @Test
    fun linkedLoopingPairGetsBackInStepWhenItStartsOver() {
        // From a live test: passes of a 10.04 s clip took 9.7 s, and the pair stayed over 3 s apart.
        val (gapBefore, _) = runAligningPair(passMs = 9_700L, offsetMs = 3_300L, align = false)
        assertTrue(gapBefore > 1_500L, "the old behavior should reproduce, but the widest gap was $gapBefore ms")
        val (gap, cuts) = runAligningPair(passMs = 9_700L, offsetMs = 3_300L, align = true)
        assertTrue(gap <= 300L, "$gap ms apart")
        assertTrue(cuts <= 2, "cut short $cuts times")
    }

    @Test
    fun loopStartsAtZeroWithoutAServerTimeline() {
        val follower = TimelineFollower(FakePlayer().also { it.durationMs = 10_000L }, tuning) { 0L }
        assertEquals(LoopStart.NOW, follower.nextLoopStart())
    }

    @Test
    fun onlyASyncedLoopKeepsItsRestartToItself() {
        assertEquals(false, LoopRestart.movesServerClock(PlaybackMode.SYNCED, displayLoops = true))
        assertEquals(true, LoopRestart.movesServerClock(PlaybackMode.SYNCED, displayLoops = false))
        assertEquals(true, LoopRestart.movesServerClock(PlaybackMode.WATCH_PARTY, displayLoops = true))
    }

    /** Sends one paused packet at [serverMs] to a display standing at [localMs]. */
    private fun pausedSeeks(localMs: Long, serverMs: Long, durationMs: Long = 240_000L): List<Long> {
        val player = FakePlayer().apply { positionMs = localMs; this.durationMs = durationMs }
        TimelineFollower(player, tuning) { 0L }.apply(serverMs, serverTimeMs = 0L, paused = true, loop = false)
        return player.seeks
    }

    @Test
    fun pausedDisplaysSettleOnTheServersPosition() {
        // #180: both of these stayed put before, half a second apart on the same paused video.
        assertEquals(listOf(75_000L), pausedSeeks(localMs = 74_800L, serverMs = 75_000L))
        assertEquals(listOf(75_000L), pausedSeeks(localMs = 75_300L, serverMs = 75_000L))
        assertEquals(emptyList(), pausedSeeks(localMs = 75_040L, serverMs = 75_000L))
    }

    @Test
    fun pausedAtTheEndIsLeftAlone() {
        assertEquals(emptyList(), pausedSeeks(localMs = 239_700L, serverMs = 240_000L))
    }

    @Test
    fun loopThatRestartsLateKeepsItsPictureWhileItCatchesUp() {
        // #100: reopening the stream made the new pass 3 s late, and catching up blanked the display.
        val player = FakePlayer().apply { durationMs = 240_000L; positionMs = 1_000L }
        TimelineFollower(player, tuning) { 0L }.apply(4_000L, serverTimeMs = 0L, paused = false, loop = true)
        assertEquals(1, player.seeks.size)
        assertEquals(0, player.blanked)
    }

    @Test
    fun joiningADisplayDoesNotShowThePictureFromBeforeTheFirstSeek() {
        val player = FakePlayer().apply { isWaitingForInitialTimeline = true }
        TimelineFollower(player, tuning) { 0L }.apply(60_000L, serverTimeMs = 0L, paused = false, loop = false)
        assertEquals(1, player.seeks.size)
        assertEquals(1, player.blanked)
    }
}
