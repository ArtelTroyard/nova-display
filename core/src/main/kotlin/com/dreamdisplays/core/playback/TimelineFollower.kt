package com.dreamdisplays.core.playback

import com.dreamdisplays.api.media.player.LoopStart
import org.slf4j.LoggerFactory

/**
 * Follows server-authoritative playback timeline with drift correction and
 * optional seek cooldown.
 */
class TimelineFollower(
    private val player: TimelineTarget,
    private val tuning: TimelineTuning,
    private val nanoTime: () -> Long = System::nanoTime,
) {
    private var lastSeekNanos = 0L
    private var learnedLeadMs = tuning.seekLeadMs
    private var missStreak = 0

    /**
     * Corrections in a row, in either direction, with no in-sync packet between them. [missStreak]
     * only counts missed forward landings, so a display that keeps needing a correction for any
     * other reason (a stream that keeps stalling, a reopen that lands behind) never backed off:
     * it reopened its stream every 10 s (5 s packets, 7 s cooldown) and never got to play (#139).
     */
    private var repeatStreak = 0
    private var awaitingLanding = false
    private var lastServerTimeMs = Long.MIN_VALUE
    private var nextSeq = 0L
    private var pending: Pending? = null

    /** The last packet acted on; where it says the timeline should be now tells a seek from a routine update. */
    @Volatile
    private var anchor: Pending? = null

    private data class Pending(
        val seq: Long,
        val targetMs: Long,
        val serverTimeMs: Long,
        val paused: Boolean,
        val loop: Boolean,
        val receivedAtNanos: Long,
    )

    /**
     * Clears follow state when a new video loads.
     */
    fun reset() {
        lastSeekNanos = 0L
        missStreak = 0
        repeatStreak = 0
        awaitingLanding = false
        lastServerTimeMs = Long.MIN_VALUE
        pending = null
        anchor = null
    }

    /**
     * Re-applies a timeline packet that arrived before the media player existed or
     * finished init.
     */
    fun onPlayerCreated() {
        pending?.let(::applyPending)
    }

    /**
     * Matches the server's [targetMs] / [paused] for the current media, wrapping by
     * the locally known duration when [loop].
     *
     * Defers until the player is initialized, projecting the target forward by
     * the time elapsed across that defer so the comparison uses an up-to-date position.
     */
    fun apply(targetMs: Long, serverTimeMs: Long, paused: Boolean, loop: Boolean) {
        if (serverTimeMs in 1..<lastServerTimeMs) return
        if (serverTimeMs > 0L) lastServerTimeMs = serverTimeMs
        val packet = Pending(++nextSeq, targetMs, serverTimeMs, paused, loop, nanoTime())
        pending = packet
        applyPending(packet)
    }

    private fun applyPending(packet: Pending) {
        player.primeTimelineStart(projectTargetMs(packet) * 1_000_000L)
        val generation = player.mediaGeneration
        player.waitForMFInit {
            if (generation != player.mediaGeneration || pending?.seq != packet.seq) return@waitForMFInit

            val initialTimeline = player.isWaitingForInitialTimeline
            if (!player.videoStarted) player.beginPlaybackPaused(packet.paused)

            // Pause-state matching is cheap and must never be gated by the seek cooldown
            if (packet.paused && !player.isPaused) player.applyServerPaused(true)
            if (!packet.paused && player.isPaused) player.applyServerPaused(false)

            if (player.isLive) {
                player.markInitialTimelineReady()
                pending = null
                return@waitForMFInit
            }

            if (!player.canSeek()) {
                player.markInitialTimelineReady()
                pending = null
                return@waitForMFInit
            }
            // While playing, a not-running clock means the stream is mid-restart; its position is
            // meaningless, so skip rather than read it as huge drift and seek again.
            if (!packet.paused && !player.isClockRunning() && !initialTimeline) return@waitForMFInit

            val durationMs = player.mediaPlayerDurationNanos / 1_000_000L
            val target = wrap(projectTargetMs(packet), packet.loop, durationMs)

            val localMs = player.currentTimeNanos / 1_000_000L
            val driftMs = signedDrift(target - localMs, packet.loop, durationMs)
            // driftMs > 0 => player is behind the server; < 0 => player is ahead

            // A short looping clip reopens its stream every time around, which costs about a second the
            // server's timeline doesn't have, so it is always a bit off. Chasing that restarted a 10 s
            // clip in the middle of nearly every pass (#1), so it is only pulled back in when well out
            // of phase, and rarely. A real seek or a resume still applies at once.
            val shortLoop = packet.loop && durationMs in 1..tuning.shortLoopMs &&
                !packet.paused && !initialTimeline && !isJump(target, durationMs)
            anchor = packet

            val sinceSeekMs = if (lastSeekNanos == 0L) Long.MAX_VALUE
            else (nanoTime() - lastSeekNanos) / 1_000_000L
            // Always honor the cooldown: re-seeking while a previous correction is still warming up is
            // exactly what makes a cold rejoin thrash. The first correction after a load is exempt
            // (lastSeekNanos == 0), so joining still snaps to live immediately. A paused target is
            // exempt too: a paused seek lands exactly with no warm-up to thrash, and gating it let a
            // fresh "new video, held at 0" timeline be dropped, so the next video started at the
            // previous one's position (#40, e.g. re-pasting the same link, which doesn't reload).
            val backoff = backoffSteps()
            if (!initialTimeline && !packet.paused &&
                sinceSeekMs < (if (shortLoop) tuning.shortLoopCooldownMs else tuning.seekCooldownMs * (1 + backoff))
            ) return@waitForMFInit

            if (awaitingLanding && !packet.paused) {
                awaitingLanding = false
                if (!shortLoop) learnFromLanding(driftMs)
            }

            val catchUpToleranceMs = (tuning.catchUpToleranceMs shl backoffSteps().coerceAtMost(tuning.maxBackoffShift))
                .coerceAtMost(tuning.maxBackoffToleranceMs)
            // Paused displays keep the picture they stopped on, so even a small difference between two linked
            // ones stays visible until playback resumes (#180). The very end is left alone: seeking there
            // would turn a finished video into one paused on its last moment.
            val atEnd = !packet.loop && durationMs > 0 && target >= durationMs - tuning.endMarginMs
            val needsSeek = when {
                shortLoop -> kotlin.math.abs(driftMs) > durationMs / SHORT_LOOP_DRIFT_DIVISOR
                packet.paused && !atEnd -> kotlin.math.abs(driftMs) > tuning.pausedToleranceMs
                else -> driftMs > catchUpToleranceMs || -driftMs > tuning.aheadToleranceMs
            }
            if (!needsSeek) {
                if (!packet.paused) repeatStreak = 0
                player.markInitialTimelineReady()
                pending = null
                return@waitForMFInit
            }
            // When catching up forward, overshoot by the restart cost so the post-stall position lands
            // on the live point. Clamp shy of the end so we never seek past EOS (which would loop to 0).
            val catchUp = driftMs > 0 && !packet.paused
            val seekMs = if (catchUp) {
                val lead = target + if (shortLoop) tuning.seekLeadMs.coerceAtMost(durationMs / 4) else learnedLeadMs
                wrap(
                    if (!packet.loop && durationMs > 0) lead.coerceAtMost(durationMs - tuning.endMarginMs) else lead,
                    packet.loop,
                    durationMs
                )
            } else target

            if (!packet.paused && !initialTimeline) {
                repeatStreak = (repeatStreak + 1).coerceAtMost(MAX_REPEAT_STREAK)
                if (repeatStreak >= WARN_REPEAT_STREAK) {
                    logger.warn(
                        "Timeline correction {} in a row: {} ms {} the server (local {} ms, target {} ms); " +
                            "next correction waits at least {} s.",
                        repeatStreak, kotlin.math.abs(driftMs), if (driftMs > 0) "behind" else "ahead of",
                        localMs, target, tuning.seekCooldownMs * (1 + backoffSteps()) / 1_000L,
                    )
                }
            }
            // Only a display that is still loading drops its picture. One that already plays holds the last
            // frame until the first new one: a loop restart costs a second or two, so the correction that
            // follows it used to turn the display black for a moment (#100).
            if (initialTimeline && !packet.paused) player.clearRenderedFrameForTimeline()
            player.seekVideoTo(seekMs * 1_000_000L)
            lastSeekNanos = nanoTime()
            awaitingLanding = catchUp
            player.markInitialTimelineReady()
            pending = null
        }
    }

    /**
     * Where a short looping video that just ended starts over. A pass never takes exactly as long as
     * the server's, so starting at 0 right away let two linked displays drift up to several seconds
     * apart, each still close enough to the server to be left alone. Starting over is the one moment
     * a display can get back in step without cutting a pass short: a little early, it waits on its
     * last picture; well out of step, it starts where the server is.
     */
    fun nextLoopStart(): LoopStart {
        val last = anchor ?: return LoopStart.NOW
        val durationMs = player.mediaPlayerDurationNanos / 1_000_000L
        if (last.paused || !last.loop || durationMs !in 1..tuning.shortLoopMs) return LoopStart.NOW
        val slack = LOOP_START_SLACK_MS.coerceAtMost(durationMs / 4)
        val target = wrap(projectTargetMs(last), loop = true, durationMs)
        return when {
            target <= slack -> LoopStart.NOW
            durationMs - target <= slack -> LoopStart(waitMs = durationMs - target, positionMs = 0L)
            else -> LoopStart(waitMs = 0L, positionMs = target)
        }
    }

    /** `true` when [target] isn't where the last packet said playback would be by now. */
    private fun isJump(target: Long, durationMs: Long): Boolean {
        val last = anchor ?: return true
        val expected = wrap(projectTargetMs(last), last.loop, durationMs)
        return kotlin.math.abs(signedDrift(target - expected, loop = true, durationMs)) > TIMELINE_JUMP_MS
    }

    private fun backoffSteps(): Int = maxOf(missStreak, repeatStreak - 1, 0)

    private fun learnFromLanding(landingDriftMs: Long) {
        when {
            landingDriftMs > tuning.catchUpToleranceMs -> {
                learnedLeadMs = (learnedLeadMs + landingDriftMs + tuning.leadMarginMs).coerceAtMost(tuning.maxLeadMs)
                missStreak++
            }
            landingDriftMs < -tuning.leadMarginMs -> {
                learnedLeadMs = (learnedLeadMs + landingDriftMs / 2).coerceAtLeast(tuning.seekLeadMs)
                missStreak = 0
            }
            else -> missStreak = 0
        }
    }

    private fun projectTargetMs(packet: Pending): Long {
        val elapsedMs = if (packet.paused) 0L else (nanoTime() - packet.receivedAtNanos) / 1_000_000L
        return packet.targetMs + elapsedMs
    }

    private fun wrap(ms: Long, loop: Boolean, durationMs: Long): Long =
        if (loop && durationMs > 0) ((ms % durationMs) + durationMs) % durationMs else ms.coerceAtLeast(0)

    private fun signedDrift(rawDiff: Long, loop: Boolean, durationMs: Long): Long {
        if (!loop || durationMs <= 0) return rawDiff
        val half = durationMs / 2
        return ((rawDiff % durationMs) + durationMs + half) % durationMs - half
    }

    private companion object {
        private val logger = LoggerFactory.getLogger(TimelineFollower::class.java)

        /** Caps the backoff at 8 extra cooldowns (about a minute at the client's 7 s cooldown). */
        const val MAX_REPEAT_STREAK = 9

        /** How far off the last packet's prediction a target must be to count as a seek, not network jitter. */
        const val TIMELINE_JUMP_MS = 1_000L

        /** A short loop is left alone while it is within this fraction of its length of the server. */
        const val SHORT_LOOP_DRIFT_DIVISOR = 3

        /** The longest a looping video waits on its last picture, or lags, before it starts over elsewhere than at 0. */
        const val LOOP_START_SLACK_MS = 1_500L

        /** Log from the second correction in a row, so normal one-off corrections stay quiet. */
        const val WARN_REPEAT_STREAK = 2
    }
}
