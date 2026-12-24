// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.media.player.managers

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StallTriesTest {
    private var now = 1L
    private val tries = StallTries { now }

    /** One cut, reported four times: the first report starts a new lookup, the rest arrive while it runs. */
    private fun cut(): Pair<Boolean?, Int> {
        val repeated = tries.report(recovering = false)
        val attempt = tries.next()
        repeat(3) { assertNull(tries.report(recovering = true)) }
        return repeated to attempt
    }

    @Test
    fun oneCutUsesOneTryAndTheNextCutTheNextOne() {
        assertEquals(false to 1, cut())
        now += 10_000_000_000L
        assertEquals(true to 2, cut())
    }

    @Test
    fun triesStartOverAfterAQuietSpell() {
        cut()
        now += 120_000_000_000L
        assertEquals(false to 1, cut())
    }
}
