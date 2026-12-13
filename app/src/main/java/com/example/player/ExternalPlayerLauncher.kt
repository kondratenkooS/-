package com.example.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.net.toUri

object ExternalPlayerLauncher {

    sealed interface LaunchResult {
        data object Launched : LaunchResult
        data class Error(val message: String) : LaunchResult
    }

    fun launchExternalPlayer(
        context: Context,
        streamUrl: String,
        title: String
    ): LaunchResult {
        val cleanUrl = streamUrl.trim()
        if (!cleanUrl.startsWith("http://", ignoreCase = true) &&
            !cleanUrl.startsWith("https://", ignoreCase = true) &&
            !cleanUrl.startsWith("rtsp://", ignoreCase = true) &&
            !cleanUrl.startsWith("rtmp://", ignoreCase = true)
        ) {
            return LaunchResult.Error("Некоректне посилання на потік")
        }

        val uri = cleanUrl.toUri()
        val mimeType = inferMimeType(cleanUrl)

        val videoIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            putExtra("title", title)
            putExtra(Intent.EXTRA_TITLE, title)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val fallbackVideoIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "video/*")
            putExtra("title", title)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            val pm = context.packageManager
            val resolvedSpecific = pm.queryIntentActivities(videoIntent, 0)
            val chosenIntent = if (resolvedSpecific.isNotEmpty()) {
                Intent.createChooser(videoIntent, "Відкрити у зовнішньому плеєрі: $title")
            } else {
                val resolvedGeneric = pm.queryIntentActivities(fallbackVideoIntent, 0)
                if (resolvedGeneric.isNotEmpty()) {
                    Intent.createChooser(fallbackVideoIntent, "Відкрити у зовнішньому плеєрі: $title")
                } else {
                    return LaunchResult.Error(
                        "На пристрої не знайдено зовнішнього плеєра (наприклад, VLC або MX Player)"
                    )
                }
            }
            chosenIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chosenIntent)
            LaunchResult.Launched
        } catch (e: Exception) {
            LaunchResult.Error(e.localizedMessage ?: "Не вдалося запустити зовнішній плеєр")
        }
    }

    fun openWebsiteInExternalBrowser(context: Context, url: String): LaunchResult {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://", ignoreCase = true) &&
            !cleanUrl.startsWith("https://", ignoreCase = true)
        ) {
            return LaunchResult.Error("Посилання має починатися з http:// або https://")
        }
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            LaunchResult.Launched
        } catch (e: Exception) {
            LaunchResult.Error(e.localizedMessage ?: "Не вдалося відкрити браузер")
        }
    }

    private fun inferMimeType(url: String): String {
        val lower = url.substringBefore('?').lowercase()
        return when {
            lower.endsWith(".m3u8") || lower.contains(".m3u8") -> "application/x-mpegURL"
            lower.endsWith(".mpd") -> "application/dash+xml"
            lower.endsWith(".mp4") -> "video/mp4"
            lower.endsWith(".mkv") -> "video/x-matroska"
            lower.endsWith(".webm") -> "video/webm"
            lower.endsWith(".ts") -> "video/mp2t"
            else -> {
                val ext = MimeTypeMap.getFileExtensionFromUrl(url)
                MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)?.takeIf { it.startsWith("video/") }
                    ?: "video/*"
            }
        }
    }
}
