package com.dreamdisplays.core.playback

/**
 * Drift thresholds and seek timing for a [TimelineFollower].
 */
data class TimelineTuning(
    val catchUpToleranceMs: Long,
    val aheadToleranceMs: Long,
    val seekLeadMs: Long,
    val seekCooldownMs: Long,
    val maxLeadMs: Long,
    val leadMarginMs: Long,
    val maxBackoffShift: Int,
    val maxBackoffToleranceMs: Long,
    val endMarginMs: Long,
    /** Looping videos up to this long are only re-aligned rarely; see [shortLoopCooldownMs]. */
    val shortLoopMs: Long = 30_000L,
    /** Least time between two corrections of a short looping video that is merely drifting. */
    val shortLoopCooldownMs: Long = 60_000L,
    /** How far a paused video may be from the server; a paused correction interrupts nothing. */
    val pausedToleranceMs: Long = 100L,
)
