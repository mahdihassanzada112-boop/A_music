package com.amusic.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoTest {
    @Test
    fun clipStaysInsideTheSong() {
        assertEquals(VideoClip(10_000, 40_000), videoClip(200_000, 10_000, 30_000))
        assertEquals(VideoClip(170_000, 200_000), videoClip(200_000, 199_000, 30_000))
        assertEquals(VideoClip(0, 20_000), videoClip(20_000, 5_000, 30_000))
        assertEquals(VideoClip(0, 200_000), videoClip(200_000, 50_000, null))
    }

    @Test
    fun everyLayoutFitsItsFrame() {
        for (format in VideoFormat.entries) for (lyrics in listOf(true, false)) {
            val layout = videoLayout(format, lyrics)
            assertTrue(layout.coverX + layout.coverSize <= format.width)
            assertTrue(layout.coverY + layout.coverSize <= format.height)
            assertTrue(layout.textX + layout.textWidth <= format.width)
            assertTrue((layout.lyricsY ?: layout.titleY) < format.height - 100)
            // Encoders need even sides.
            assertEquals(0, format.width % 2 + format.height % 2)
        }
    }
}
