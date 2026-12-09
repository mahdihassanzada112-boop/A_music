package com.amusic.features.online

import java.io.IOException
import java.io.StringReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.kxml2.io.KXmlParser

class ParsersTest {
    @Test
    fun stationsKeepOnlyPlayableOnes() {
        val json = """[
          {"name":" Radio Pars ","url":"http://old.example/s","url_resolved":"https://pars.example/live","favicon":"https://pars.example/i.png","countrycode":"IR","tags":"pop,persian","bitrate":128},
          {"name":"No address","url":"","url_resolved":""},
          {"name":"","url_resolved":"https://x.example/s"},
          {"name":"Plain","url":"http://plain.example/s","favicon":""}
        ]"""
        val stations = parseStations(json)
        assertEquals(listOf("Radio Pars", "Plain"), stations.map { it.title })
        assertEquals("https://pars.example/live", stations[0].url)
        assertEquals("IR · pop · 128 kbps", stations[0].artist)
        assertNull(stations[1].artworkUrl)
        assertTrue(stations.all { it.id < 0 && it.durationMs == 0L })
    }

    @Test
    fun jamendoTracksAndFailures() {
        val ok = """{"headers":{"status":"success"},"results":[
          {"name":"Night","artist_name":"Ava","audio":"https://j.example/1.mp3","image":"https://j.example/1.jpg","duration":185},
          {"name":"No audio","artist_name":"X","audio":""}]}"""
        val tracks = parseJamendo(ok)
        assertEquals(1, tracks.size)
        assertEquals(185_000, tracks[0].durationMs)
        assertEquals("Ava", tracks[0].artist)
        try {
            parseJamendo("""{"headers":{"status":"failed","error_message":"invalid client_id"},"results":[]}""")
            fail("a refused key must fail")
        } catch (e: IOException) {
            assertEquals("invalid client_id", e.message)
        }
    }

    @Test
    fun podcastSearchNeedsAFeed() {
        val json = """{"results":[
          {"collectionName":"Talk","artistName":"Host","feedUrl":"https://t.example/rss","artworkUrl600":"https://t.example/a.jpg"},
          {"collectionName":"No feed","artistName":"Host"}]}"""
        val found = parsePodcastSearch(json)
        assertEquals(listOf("Talk"), found.map { it.title })
        assertEquals("https://t.example/a.jpg", found[0].artworkUrl)
    }

    @Test
    fun feedGivesChannelAndEpisodes() {
        val xml = """<?xml version="1.0"?>
          <rss xmlns:itunes="http://www.itunes.com/dtds/podcast-1.0.dtd"><channel>
            <title>My Show</title>
            <image><url>https://s.example/cover.jpg</url><title>ignored</title></image>
            <item><title>One</title><enclosure url="https://s.example/1.mp3" type="audio/mpeg"/>
              <itunes:duration>12:30</itunes:duration></item>
            <item><title>Video</title><enclosure url="https://s.example/2.mp4" type="video/mp4"/></item>
            <item><title>Three</title><enclosure url="https://s.example/3.mp3"/>
              <itunes:image href="https://s.example/3.jpg"/></item>
          </channel></rss>"""
        val parser = KXmlParser().apply { setInput(StringReader(xml)) }
        val feed = parseFeed(parser)
        assertEquals("My Show", feed.title)
        assertEquals("https://s.example/cover.jpg", feed.image)
        assertEquals(listOf("One", "Three"), feed.episodes.map { it.title })
        assertEquals(750_000, feed.episodes[0].durationMs)
        assertEquals("My Show", feed.episodes[0].artist)
        assertEquals("https://s.example/cover.jpg", feed.episodes[0].artworkUrl)
        assertEquals("https://s.example/3.jpg", feed.episodes[1].artworkUrl)
    }
}
