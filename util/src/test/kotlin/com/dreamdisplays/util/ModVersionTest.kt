// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ModVersionTest {
    private fun version(raw: String) = ModVersion.parseOrNull(raw)!!

    @Test
    fun `versions sort from beta to release to hotfix`() {
        val order = listOf(
            "1.0.1", "1.0.2-beta.3", "1.0.2-beta.10", "1.0.2", "1.0.2.1", "1.0.2.2", "1.0.2.10",
            "1.0.3-beta.1", "1.0.3", "1.1.0", "2.0.0",
        )
        assertEquals(order, order.shuffled().map(::version).sorted().map { it.toString() })
        order.zipWithNext { older, newer -> assertTrue(UpdateCheck.compareVersions(newer, older) > 0, "$older < $newer") }
    }

    @Test
    fun `a hotfix is stable and a beta isn't`() {
        assertTrue(version("1.0.2.1").isStable)
        assertFalse(version("1.0.2-beta.4").isStable)
    }

    @Test
    fun `other spellings still work`() {
        assertEquals(version("1.0.2.1"), version("v1.0.2.1"))
        assertEquals(version("1.0.2"), version("1.0.2.0"))
        assertEquals("1.0.1", version("x1.0.1x").toString())
        assertNull(ModVersion.parseOrNull("unknown"))
    }
}
