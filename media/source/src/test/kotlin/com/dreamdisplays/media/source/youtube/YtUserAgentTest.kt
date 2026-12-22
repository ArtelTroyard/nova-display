// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.media.source.youtube

import com.dreamdisplays.shared.policy.MediaHosts
import org.schabi.newpipe.extractor.services.youtube.YoutubeParsingHelper
import kotlin.test.Test
import kotlin.test.assertEquals

class YtUserAgentTest {
    @Test
    fun `streams are fetched with the user agent the pinned extractor signs in with`() {
        assertEquals(YoutubeParsingHelper.getVisionOsUserAgent(null), MediaHosts.YOUTUBE_VISIONOS_USER_AGENT)
    }
}
