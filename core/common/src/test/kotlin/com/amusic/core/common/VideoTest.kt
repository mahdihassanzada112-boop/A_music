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

    @Test
    fun aHandPickedPartStaysInsideTheSong() {
        assertEquals(VideoClip(10_000, 40_000), videoClipBetween(200_000, 10_000, 40_000))
        // The end cannot come before the start plus the shortest part.
        assertEquals(VideoClip(10_000, 13_000), videoClipBetween(200_000, 10_000, 11_000))
        // Past the end of the song both are pulled back.
        assertEquals(VideoClip(197_000, 200_000), videoClipBetween(200_000, 250_000, 300_000))
        assertEquals(VideoClip(0, 2_000), videoClipBetween(2_000, 0, 9_000))
    }

    @Test
    fun focusGlidesToTheActiveLine() {
        assertEquals(-1f, lyricFocus(-1, 0), 0.001f)
        assertEquals(2f, lyricFocus(3, 0), 0.001f)
        assertEquals(3f, lyricFocus(3, 5_000), 0.001f)
        assertTrue(lyricFocus(3, 200) in 2f..3f)
    }

    @Test
    fun farLinesFadeButStayAboveZero() {
        assertEquals(1f, lyricAlpha(0f), 0.001f)
        assertEquals(0.4f, lyricAlpha(1f), 0.001f)
        assertTrue(lyricAlpha(2f) < lyricAlpha(1f))
        assertTrue(lyricAlpha(50f) > 0f)
        assertEquals(lyricAlpha(-2f), lyricAlpha(2f), 0.0001f)
    }
}
