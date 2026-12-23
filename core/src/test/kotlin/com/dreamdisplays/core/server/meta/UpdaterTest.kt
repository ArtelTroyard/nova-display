// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.core.server.meta

import kotlin.test.Test
import kotlin.test.assertEquals

class UpdaterTest {
    @Test
    fun `pre-releases are not announced as updates`() {
        val releases = Updater.parseReleases(
            """[{"tag_name": "1.0.2", "prerelease": true}, {"tag_name": "1.0.1", "prerelease": false}, {"tag_name": "1.0.0"}]"""
        )
        assertEquals(listOf("1.0.1", "1.0.0"), releases.map { it.tagName })
    }
}
