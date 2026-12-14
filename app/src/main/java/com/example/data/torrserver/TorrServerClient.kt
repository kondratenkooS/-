package com.example.data.torrserver

import com.example.data.model.TorrServerFile
import com.example.data.model.TorrServerProfile
import com.example.data.model.TorrServerTorrent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class TorrServerClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun echo(profile: TorrServerProfile): Result<String> = withContext(Dispatchers.IO) {
        try {
            val base = normalizeBaseUrl(profile.baseUrl)
            val request = applyAuth(
                Request.Builder().url("$base/echo").get(),
                profile
            ).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Сервер відповів кодом HTTP ${response.code}")
                    )
                }
                val version = response.body?.string()?.trim().orEmpty()
                Result.success(version.ifBlank { "TorrServer активний" })
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    "Немає з'єднання з ${profile.baseUrl}: ${e.localizedMessage ?: "перевірте адресу або запуск TorrServe"}"
                )
            )
        }
    }

    suspend fun listTorrents(profile: TorrServerProfile): Result<List<TorrServerTorrent>> =
        withContext(Dispatchers.IO) {
            try {
                val base = normalizeBaseUrl(profile.baseUrl)
                val body = JSONObject().put("action", "list").toString().toRequestBody(jsonMediaType)
                val request = applyAuth(
                    Request.Builder().url("$base/torrents").post(body),
                    profile
                ).build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Помилка TorrServer HTTP ${response.code}")
                        )
                    }
                    val raw = response.body?.string().orEmpty().trim()
                    if (raw.isEmpty() || raw == "null") {
                        return@withContext Result.success(emptyList())
                    }
                    val arr = JSONArray(raw)
                    val list = buildList {
                        for (i in 0 until arr.length()) {
                            arr.optJSONObject(i)?.let { add(parseTorrentJson(it)) }
                        }
                    }
                    Result.success(list)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun addTorrent(
        profile: TorrServerProfile,
        link: String,
        title: String = ""
    ): Result<TorrServerTorrent> = withContext(Dispatchers.IO) {
        try {
            val base = normalizeBaseUrl(profile.baseUrl)
            val payload = JSONObject().apply {
                put("action", "add")
                put("link", link.trim())
                if (title.isNotBlank()) put("title", title.trim())
                put("save_to_db", true)
            }
            val request = applyAuth(
                Request.Builder()
                    .url("$base/torrents")
                    .post(payload.toString().toRequestBody(jsonMediaType)),
                profile
            ).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Не вдалося додати торрент (HTTP ${response.code})")
                    )
                }
                val raw = response.body?.string().orEmpty()
                if (raw.isBlank()) {
                    return@withContext Result.failure(
                        IllegalStateException("Порожня відповідь від TorrServer")
                    )
                }
                Result.success(parseTorrentJson(JSONObject(raw)))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getTorrent(profile: TorrServerProfile, hash: String): Result<TorrServerTorrent> =
        withContext(Dispatchers.IO) {
            try {
                val base = normalizeBaseUrl(profile.baseUrl)
                val payload = JSONObject()
                    .put("action", "get")
                    .put("hash", hash.trim())
                val request = applyAuth(
                    Request.Builder()
                        .url("$base/torrents")
                        .post(payload.toString().toRequestBody(jsonMediaType)),
                    profile
                ).build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Не вдалося оновити торрент (HTTP ${response.code})")
                        )
                    }
                    val raw = response.body?.string().orEmpty()
                    Result.success(parseTorrentJson(JSONObject(raw)))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun removeTorrent(profile: TorrServerProfile, hash: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val base = normalizeBaseUrl(profile.baseUrl)
                val payload = JSONObject()
                    .put("action", "rem")
                    .put("hash", hash.trim())
                val request = applyAuth(
                    Request.Builder()
                        .url("$base/torrents")
                        .post(payload.toString().toRequestBody(jsonMediaType)),
                    profile
                ).build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException("Не вдалося видалити торрент (HTTP ${response.code})")
                        )
                    }
                    Result.success(Unit)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun parseTorrentJson(obj: JSONObject): TorrServerTorrent {
        val hash = obj.optString("hash")
        val title = obj.optString("title").ifBlank { obj.optString("name", "Без назви") }
        val poster = obj.optString("poster")
        val totalSize = obj.optLong("torrent_size", 0L)
        val files = mutableListOf<TorrServerFile>()

        val fileStats = obj.optJSONArray("file_stats")
        if (fileStats != null && fileStats.length() > 0) {
            for (i in 0 until fileStats.length()) {
                val f = fileStats.optJSONObject(i) ?: continue
                files += TorrServerFile(
                    id = f.optInt("id", i + 1),
                    path = f.optString("path", "video_$i.mkv"),
                    lengthBytes = f.optLong("length", 0L)
                )
            }
        } else {
            val dataStr = obj.optString("data")
            if (dataStr.startsWith("{")) {
                runCatching {
                    val dataJson = JSONObject(dataStr)
                    val innerFiles = dataJson.optJSONObject("TorrServer")?.optJSONArray("Files")
                    if (innerFiles != null) {
                        for (i in 0 until innerFiles.length()) {
                            val f = innerFiles.optJSONObject(i) ?: continue
                            files += TorrServerFile(
                                id = f.optInt("id", i + 1),
                                path = f.optString("path", "video_$i.mkv"),
                                lengthBytes = f.optLong("length", 0L)
                            )
                        }
                    }
                }
            }
        }

        val sortedVideoFirst = files.sortedWith(
            compareByDescending<TorrServerFile> { isVideoFile(it.path) }.thenBy { it.path }
        )

        return TorrServerTorrent(
            hash = hash,
            title = title,
            poster = poster,
            totalSizeBytes = totalSize,
            files = sortedVideoFirst
        )
    }

    private fun applyAuth(builder: Request.Builder, profile: TorrServerProfile): Request.Builder {
        if (profile.username.isNotBlank() || profile.password.isNotBlank()) {
            builder.header("Authorization", Credentials.basic(profile.username, profile.password))
        }
        return builder
    }

    companion object {
        fun normalizeBaseUrl(raw: String): String {
            var trimmed = raw.trim().trimEnd('/')
            if (trimmed.isNotEmpty() &&
                !trimmed.startsWith("http://", ignoreCase = true) &&
                !trimmed.startsWith("https://", ignoreCase = true)
            ) {
                trimmed = "http://$trimmed"
            }
            return trimmed
        }

        fun buildStreamUrl(
            profile: TorrServerProfile,
            hash: String,
            fileId: Int,
            filePath: String
        ): String {
            val cleanBase = normalizeBaseUrl(profile.baseUrl)
            val baseWithCreds = if (profile.username.isNotBlank() || profile.password.isNotBlank()) {
                runCatching {
                    val uri = URI(cleanBase)
                    val encodedUser = URLEncoder.encode(profile.username, "UTF-8")
                    val encodedPass = URLEncoder.encode(profile.password, "UTF-8")
                    val portPart = if (uri.port > 0) ":${uri.port}" else ""
                    "${uri.scheme}://$encodedUser:$encodedPass@${uri.host}$portPart${uri.path}"
                }.getOrDefault(cleanBase)
            } else {
                cleanBase
            }
            val fileName = filePath.substringAfterLast('/').ifBlank { "stream.mkv" }
            val encodedName = URLEncoder.encode(fileName, "UTF-8").replace("+", "%20")
            val encodedHash = URLEncoder.encode(hash, "UTF-8")
            return "$baseWithCreds/stream/$encodedName?link=$encodedHash&index=$fileId&play"
        }

        fun buildPlaylistUrl(profile: TorrServerProfile, hash: String): String {
            val cleanBase = normalizeBaseUrl(profile.baseUrl)
            val encodedHash = URLEncoder.encode(hash, "UTF-8")
            return "$cleanBase/playlist?hash=$encodedHash"
        }

        fun buildAuthHeader(profile: TorrServerProfile): Map<String, String> =
            if (profile.username.isNotBlank() || profile.password.isNotBlank()) {
                mapOf("Authorization" to Credentials.basic(profile.username, profile.password))
            } else {
                emptyMap()
            }

        fun isVideoFile(path: String): Boolean {
            val lower = path.lowercase()
            return lower.endsWith(".mkv") ||
                lower.endsWith(".mp4") ||
                lower.endsWith(".avi") ||
                lower.endsWith(".mov") ||
                lower.endsWith(".webm") ||
                lower.endsWith(".ts") ||
                lower.endsWith(".m4v")
        }

        fun formatBytes(bytes: Long): String {
            if (bytes <= 0L) return "—"
            val mb = bytes / (1024.0 * 1024.0)
            val gb = bytes / (1024.0 * 1024.0 * 1024.0)
            return if (gb >= 1.0) String.format("%.2f ГБ", gb) else String.format("%.0f МБ", mb)
        }
    }
}
