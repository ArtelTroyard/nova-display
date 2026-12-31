package com.dreamdisplays.core.playback

import com.dreamdisplays.api.playback.model.PlaybackMode
import com.dreamdisplays.core.playback.SharedPlayback.Side
import com.dreamdisplays.core.playback.SharedPlayback.Voice
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SharedPlaybackTest {
    private val idA = UUID(0, 1)
    private val idB = UUID(0, 2)
    private val a = Side(idA, idB, "https://example.com/v.mp4", PlaybackMode.SYNCED, 16, 9)
    private val b = a.copy(id = idB, linkedTo = idA)

    private fun shares(first: Side, second: Side): Boolean {
        val forward = SharedPlayback.canShare(first, second)
        assertEquals(forward, SharedPlayback.canShare(second, first), "the rule must not depend on the order")
        return forward
    }

    @Test
    fun linkedPairSharesOnePlayer() {
        assertTrue(shares(a, b))
        assertTrue(shares(a.copy(mode = PlaybackMode.BROADCAST), b.copy(mode = PlaybackMode.BROADCAST)))
    }

    @Test
    fun theLinkMustBeMutual() {
        assertFalse(shares(a, b.copy(linkedTo = null)))
        assertFalse(shares(a, b.copy(linkedTo = UUID(0, 3))))
        assertFalse(shares(a, a.copy(linkedTo = idA)))
    }

    @Test
    fun differentVideosOrModesKeepTwoPlayers() {
        assertFalse(shares(a, b.copy(url = "https://example.com/other.mp4")))
        assertFalse(shares(a.copy(url = ""), b.copy(url = "")))
        assertFalse(shares(a, b.copy(mode = PlaybackMode.BROADCAST)))
        assertFalse(shares(a.copy(mode = PlaybackMode.LOCAL), b.copy(mode = PlaybackMode.LOCAL)))
    }

    @Test
    fun offPartyVirtualOrCappedDisplaysKeepTheirOwn() {
        assertFalse(shares(a, b.copy(powered = false)))
        assertFalse(shares(a, b.copy(inWatchParty = true)))
        assertFalse(shares(a, b.copy(virtual = true)))
        assertFalse(shares(a, b.copy(qualityCap = 480)))
    }

    @Test
    fun onlyTheProportionsHaveToMatch() {
        assertTrue(shares(a, b.copy(width = 32, height = 18)))
        assertFalse(shares(a, b.copy(width = 16, height = 10)))
        assertFalse(shares(a, b.copy(width = 9, height = 16)))
    }

    @Test
    fun theDisplayAlreadyPlayingKeepsItsPlayer() {
        assertTrue(SharedPlayback.firstOwns(idB, true, idA, false))
        assertFalse(SharedPlayback.firstOwns(idA, false, idB, true))
        assertTrue(SharedPlayback.firstOwns(idA, true, idB, true))
        assertFalse(SharedPlayback.firstOwns(idB, false, idA, false))
    }

    @Test
    fun soundComesFromTheNearerDisplayWithoutFlickering() {
        fun at(distance: Double) = Voice(distance, silent = false, poppedOut = false)
        assertFalse(SharedPlayback.movesVoice(at(5.0), at(4.0)))
        assertFalse(SharedPlayback.movesVoice(at(4.0), at(5.0)))
        assertTrue(SharedPlayback.movesVoice(at(6.0), at(4.0)))
    }

    @Test
    fun mutedDisplaysGiveTheSoundAwayAndPoppedOutOnesTakeIt() {
        val near = Voice(2.0, silent = true, poppedOut = false)
        val far = Voice(9.0, silent = false, poppedOut = false)
        assertTrue(SharedPlayback.movesVoice(near, far))
        assertFalse(SharedPlayback.movesVoice(far, near))
        assertTrue(SharedPlayback.movesVoice(near.copy(silent = false), far.copy(poppedOut = true)))
        assertFalse(SharedPlayback.movesVoice(far.copy(poppedOut = true), near.copy(silent = false)))
    }
}
