package com.example.data.iptv

import com.example.data.model.IptvChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class M3uPlaylistService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun fetchAndParse(url: String, playlistName: String): Result<List<IptvChannel>> =
        withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url(url.trim())
                    .header("User-Agent", "KinoKhvylia/1.0 (Android IPTV)")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Сервер повернув помилку HTTP ${response.code}")
                        )
                    }
                    val bodyText = response.body?.string().orEmpty()
                    if (bodyText.isBlank()) {
                        return@withContext Result.failure(
                            IllegalStateException("Плейлист порожній")
                        )
                    }
                    val channels = M3uParser.parse(bodyText, playlistName)
                    if (channels.isEmpty()) {
                        return@withContext Result.failure(
                            IllegalStateException("У файлі не знайдено жодного каналу або потоку")
                        )
                    }
                    Result.success(channels)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}

object M3uParser {
    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)="([^"]*)"""")

    fun parse(content: String, playlistName: String = ""): List<IptvChannel> {
        val channels = mutableListOf<IptvChannel>()
        val lines = content.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()

        var pendingName = ""
        var pendingLogo = ""
        var pendingGroup = ""
        var pendingUserAgent = ""
        var indexCounter = 0

        for (line in lines) {
            when {
                line.startsWith("#EXTM3U", ignoreCase = true) -> continue
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    val attrs = mutableMapOf<String, String>()
                    attrRegex.findAll(line).forEach { match ->
                        attrs[match.groupValues[1].lowercase()] = match.groupValues[2].trim()
                    }
                    val commaIndex = line.lastIndexOf(',')
                    val titleFromComma = if (commaIndex in 0 until line.lastIndex) {
                        line.substring(commaIndex + 1).trim()
                    } else {
                        ""
                    }
                    pendingName = titleFromComma.ifBlank {
                        attrs["tvg-name"]?.takeIf { it.isNotBlank() } ?: "Канал ${indexCounter + 1}"
                    }
                    pendingLogo = attrs["tvg-logo"].orEmpty()
                    val groupFromAttr = attrs["group-title"].orEmpty()
                    if (groupFromAttr.isNotBlank()) {
                        pendingGroup = groupFromAttr
                    }
                }
                line.startsWith("#EXTGRP:", ignoreCase = true) -> {
                    val grp = line.substringAfter(':').trim()
                    if (grp.isNotBlank()) pendingGroup = grp
                }
                line.startsWith("#EXTVLCOPT:http-user-agent=", ignoreCase = true) -> {
                    pendingUserAgent = line.substringAfter('=').trim()
                }
                line.startsWith("#") -> continue
                line.startsWith("http://", ignoreCase = true) ||
                    line.startsWith("https://", ignoreCase = true) ||
                    line.startsWith("rtsp://", ignoreCase = true) ||
                    line.startsWith("rtmp://", ignoreCase = true) -> {
                    val streamUrl = line.substringBefore('|').trim()
                    val pipeParams = line.substringAfter('|', "")
                    val pipeUa = if (pipeParams.contains("User-Agent=", ignoreCase = true)) {
                        pipeParams.substringAfter("User-Agent=", "").substringBefore('&').trim()
                    } else {
                        ""
                    }
                    indexCounter++
                    channels += IptvChannel(
                        id = "${playlistName.hashCode()}_$indexCounter",
                        name = pendingName.ifBlank { "Потік #$indexCounter" },
                        streamUrl = streamUrl,
                        logoUrl = pendingLogo,
                        groupTitle = pendingGroup.ifBlank { "Загальні" },
                        userAgent = pendingUserAgent.ifBlank { pipeUa },
                        playlistName = playlistName
                    )
                    pendingName = ""
                    pendingLogo = ""
                    pendingGroup = ""
                    pendingUserAgent = ""
                }
            }
        }
        return channels
    }
}
