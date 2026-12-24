// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.core.server.meta

import kotlin.test.Test
import kotlin.test.assertEquals

class UpdaterTest {
    private val body =
        """[{"tag_name": "1.0.2-beta.1", "prerelease": true}, {"tag_name": "1.0.1", "prerelease": false}, {"tag_name": "1.0.0"}]"""

    private fun newest(includeBetas: Boolean) = Updater.parseReleases(body, includeBetas)
        .mapNotNull { Updater.parseVersion(it.tagName, includeBetas) }.maxOrNull()?.toString()

    @Test
    fun `pre-releases are not announced as updates`() {
        assertEquals(listOf("1.0.1", "1.0.0"), Updater.parseReleases(body, includeBetas = false).map { it.tagName })
        assertEquals("1.0.1", newest(includeBetas = false))
    }

    @Test
    fun `a server can include betas in its update messages`() {
        assertEquals("1.0.2-beta.1", newest(includeBetas = true))
    }
}
