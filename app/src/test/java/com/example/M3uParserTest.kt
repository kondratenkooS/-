package com.example

import com.example.data.iptv.M3uParser
import org.junit.Assert.assertEquals
import org.junit.Test

class M3uParserTest {
    @Test
    fun parsesExtinfChannelsAndGroupsCorrectly() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 tvg-id="suspilne" tvg-logo="https://example.com/logo.png" group-title="Новини",Суспільне Перший
            #EXTVLCOPT:http-user-agent=CustomAgent/2.0
            https://stream.example.com/live/pershyi.m3u8
            #EXTINF:-1 group-title="Кіно",Кіно Преміум
            http://iptv.example.com:8080/live/kino.ts|User-Agent=VLC/3.0
        """.trimIndent()

        val channels = M3uParser.parse(sample, "Тест")
        assertEquals(2, channels.size)
        assertEquals("Суспільне Перший", channels[0].name)
        assertEquals("Новини", channels[0].groupTitle)
        assertEquals("https://example.com/logo.png", channels[0].logoUrl)
        assertEquals("CustomAgent/2.0", channels[0].userAgent)
        assertEquals("https://stream.example.com/live/pershyi.m3u8", channels[0].streamUrl)

        assertEquals("Кіно Преміум", channels[1].name)
        assertEquals("Кіно", channels[1].groupTitle)
        assertEquals("http://iptv.example.com:8080/live/kino.ts", channels[1].streamUrl)
        assertEquals("VLC/3.0", channels[1].userAgent)
    }
}
