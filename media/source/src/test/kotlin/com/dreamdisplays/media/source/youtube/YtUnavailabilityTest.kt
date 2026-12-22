// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.media.source.youtube

import com.dreamdisplays.api.media.model.DreamMediaException
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException
import org.schabi.newpipe.extractor.exceptions.PrivateContentException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class YtUnavailabilityTest {
    private fun reasonFor(id: String, error: Throwable): String? {
        YtUnavailability.record(id, error)
        return YtUnavailability.verdictFor(id)?.message
    }

    @Test
    fun `an age check without its own exception type is still named`() {
        val message = reasonFor("age", ContentNotAvailableException("Got error LOGIN_REQUIRED: \"Sign in to confirm your age\""))
        assertEquals("This video is age-restricted and can't be played without a signed-in YouTube account.", message)
    }

    @Test
    fun `an unknown reason is passed on in YouTube's words`() {
        val message = reasonFor("odd", ContentNotAvailableException("Got error ERROR: \"Video unavailable.\""))
        assertEquals("YouTube says: Video unavailable.", message)
        assertEquals(
            "This video is unavailable (removed or blocked).",
            reasonFor("none", ContentNotAvailableException("Got error ERROR: \"null\"")),
        )
    }

    @Test
    fun `a clear reason is never replaced by a vague one`() {
        assertEquals("This video is private.", reasonFor("private", PrivateContentException("This video is private")))
        assertEquals("This video is private.", reasonFor("private", ContentNotAvailableException("Got error ERROR: \"No\"")))
    }

    @Test
    fun `yt-dlp's wording fills in a reason NewPipe did not give`() {
        YtUnavailability.record("late", ContentNotAvailableException("Got error UNPLAYABLE: \"This video is unavailable\""))
        YtUnavailability.recordMessage("late", "ERROR: [youtube] late: Sign in to confirm your age. This video may be inappropriate for some users.")
        assertIs<DreamMediaException.NotFound>(YtUnavailability.verdictFor("late"))
        assertEquals(
            "This video is age-restricted and can't be played without a signed-in YouTube account.",
            YtUnavailability.verdictFor("late")?.message,
        )
        YtUnavailability.recordMessage("network", "ERROR: Unable to download webpage: timed out")
        assertNull(YtUnavailability.verdictFor("network"))
    }
}
