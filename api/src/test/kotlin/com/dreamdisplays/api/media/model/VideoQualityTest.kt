package com.dreamdisplays.api.media.model

import kotlin.test.Test
import kotlin.test.assertEquals

class VideoQualityTest {
    @Test
    fun `saved choices above 1080p play at 1080p`() {
        for (saved in listOf("1440", "2160", "2160p", "4320", "1081")) {
            assertEquals(VideoQuality.Fixed(1080), VideoQuality.parse(saved).limited(), saved)
        }
    }

    @Test
    fun `choices up to 1080p stay as they are`() {
        for (height in listOf(144, 360, 720, 1080)) {
            assertEquals(VideoQuality.Fixed(height), VideoQuality.Fixed(height).limited())
        }
    }

    @Test
    fun `automatic quality stays automatic`() {
        assertEquals(VideoQuality.Auto, VideoQuality.parse(null).limited())
        assertEquals(VideoQuality.Auto, VideoQuality.parse("auto").limited())
    }
}
