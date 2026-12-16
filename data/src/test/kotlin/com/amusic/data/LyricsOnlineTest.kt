package com.amusic.data

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LyricsOnlineTest {
    @Test fun exactUrlEncodesTagsAndRoundsTheLength() {
        val url = LyricsOnline.exactUrl("A & B", "Some Artist", "Alb", 201_600)
        assertEquals(
            "https://lrclib.net/api/get?track_name=A+%26+B&artist_name=Some+Artist&album_name=Alb&duration=202",
            url,
        )
        assertEquals("https://lrclib.net/api/search?track_name=x", LyricsOnline.searchUrl("x", ""))
    }

    @Test fun syncedTextWinsOverPlainAndInstrumentalsHaveNone() {
        val both = JSONObject("""{"syncedLyrics":"[00:01.00]a","plainLyrics":"a"}""")
        assertEquals("[00:01.00]a", LyricsOnline.pick(both))
        assertEquals("a", LyricsOnline.pick(JSONObject("""{"syncedLyrics":null,"plainLyrics":"a"}""")))
        assertNull(LyricsOnline.pick(JSONObject("""{"instrumental":true,"plainLyrics":"a"}""")))
    }

    @Test fun searchPicksTimedEntryClosestInLength() {
        val results = JSONArray(
            """[{"duration":300,"syncedLyrics":"[00:01.00]far"},
                {"duration":203,"syncedLyrics":"[00:01.00]near"},
                {"duration":200,"plainLyrics":"plain only"}]""",
        )
        assertEquals("[00:01.00]near", LyricsOnline.pickFromSearch(results, 201_000))
        assertNull(LyricsOnline.pickFromSearch(JSONArray("""[{"duration":300,"syncedLyrics":"[00:01.00]x"}]"""), 201_000))
    }
}
