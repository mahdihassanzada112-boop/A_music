package com.amusic.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnlineTest {
    @Test
    fun idsAreNegativeAndStable() {
        val url = "https://example.com/live.mp3"
        assertTrue(onlineId(url) < 0)
        assertEquals(onlineId(url), onlineId(url))
        assertTrue(onlineId("") < 0)
        assertTrue(onlineId("x" + Int.MIN_VALUE) < 0)
    }

    @Test
    fun durationsInEveryShape() {
        assertEquals(3_723_000, parseClockDuration("1:02:03"))
        assertEquals(3_723_000, parseClockDuration("62:03"))
        assertEquals(3_723_000, parseClockDuration("3723"))
        assertEquals(0, parseClockDuration("soon"))
        assertEquals(0, parseClockDuration(null))
        assertEquals(0, parseClockDuration("1:2:3:4"))
    }

    @Test
    fun playlistsGiveTheirFirstStream() {
        val pls = "[playlist]\nNumberOfEntries=2\nFile1=http://a.example/one\nTitle1=One\nFile2=http://b.example/two"
        assertEquals("http://a.example/one", firstStreamUrl(pls))
        assertEquals("https://c.example/s", firstStreamUrl("#EXTM3U\n#EXTINF:-1,Name\nhttps://c.example/s\n"))
        assertNull(firstStreamUrl("#EXTM3U\nsong.mp3"))
        assertTrue(isPlaylistFile("http://x.example/list.PLS?a=1"))
        assertFalse(isPlaylistFile("http://x.example/list.m3u8"))
    }

    @Test
    fun addressesAndTitles() {
        assertEquals("night drive", titleFromUrl("https://x.example/audio/night-drive.mp3"))
        assertEquals("radio.example", titleFromUrl("https://radio.example/"))
        assertTrue(isWebAddress(" https://radio.example/live "))
        assertFalse(isWebAddress("ftp://radio.example"))
        assertFalse(isWebAddress("https://localhost"))
        assertFalse(isWebAddress("hello"))
    }
}
