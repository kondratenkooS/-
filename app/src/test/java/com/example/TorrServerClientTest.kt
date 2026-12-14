package com.example

import com.example.data.model.TorrServerProfile
import com.example.data.torrserver.TorrServerClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TorrServerClientTest {

    @Test
    fun `normalizeBaseUrl adds http scheme and strips trailing slash`() {
        assertEquals("http://127.0.0.1:8090", TorrServerClient.normalizeBaseUrl("127.0.0.1:8090/"))
        assertEquals("https://ua.example.com:8090", TorrServerClient.normalizeBaseUrl("https://ua.example.com:8090///"))
    }

    @Test
    fun `buildStreamUrl includes auth credentials when provided`() {
        val profile = TorrServerProfile(
            id = "srv1",
            name = "UA Server",
            baseUrl = "http://192.168.1.50:8090",
            region = "Україна",
            username = "admin",
            password = "secret"
        )
        val url = TorrServerClient.buildStreamUrl(
            profile = profile,
            hash = "abc123",
            fileId = 2,
            filePath = "Season 1/Episode 01.mkv"
        )
        assertEquals(
            "http://admin:secret@192.168.1.50:8090/stream/Episode%2001.mkv?link=abc123&index=2&play",
            url
        )
        assertTrue(TorrServerClient.buildAuthHeader(profile).containsKey("Authorization"))
    }

    @Test
    fun `buildPlaylistUrl builds valid playlist endpoint`() {
        val profile = TorrServerProfile(baseUrl = "http://127.0.0.1:8090")
        assertEquals(
            "http://127.0.0.1:8090/playlist?hash=deadbeef",
            TorrServerClient.buildPlaylistUrl(profile, "deadbeef")
        )
        assertTrue(TorrServerClient.buildAuthHeader(profile).isEmpty())
    }

    @Test
    fun `isVideoFile identifies media extensions`() {
        assertTrue(TorrServerClient.isVideoFile("Movie.2025.1080p.mkv"))
        assertTrue(TorrServerClient.isVideoFile("Clip.MP4"))
        assertFalse(TorrServerClient.isVideoFile("readme.txt"))
        assertFalse(TorrServerClient.isVideoFile("subtitles.srt"))
    }
}
