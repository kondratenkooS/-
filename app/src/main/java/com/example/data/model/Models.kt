package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class MovieSite(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val url: String = "",
    val category: String = "Фільми",
    val notes: String = "",
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedMedia(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val streamUrl: String = "",
    val sourceSite: String = "",
    val category: String = "Фільм",
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class IptvPlaylist(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val sourceUrl: String = "",
    val inlineContent: String = "",
    val sourceType: String = "URL",
    val channelCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteChannel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val streamUrl: String = "",
    val logoUrl: String = "",
    val groupTitle: String = "",
    val playlistName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val streamUrl: String = "",
    val mediaType: String = "MOVIE",
    val playerMode: String = "BUILTIN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class IptvChannel(
    val id: String,
    val name: String,
    val streamUrl: String,
    val logoUrl: String = "",
    val groupTitle: String = "Загальні",
    val userAgent: String = "",
    val playlistName: String = ""
)

enum class PlayerPreference(val titleUk: String, val subtitleUk: String) {
    ASK("Завжди питати", "Обирати між вбудованим і зовнішнім плеєром перед запуском"),
    BUILTIN("Вбудований ExoPlayer", "Миттєво відтворювати всередині додатку"),
    EXTERNAL("Зовнішній плеєр", "Одразу відкривати у VLC, MX Player або іншому плеєрі");

    companion object {
        fun fromName(name: String?): PlayerPreference =
            entries.firstOrNull { it.name == name } ?: ASK
    }
}

data class PlaybackRequest(
    val title: String,
    val streamUrl: String,
    val isLive: Boolean = false,
    val mediaType: String = "MOVIE",
    val userAgent: String = "",
    val subtitle: String = "",
    val httpHeaders: Map<String, String> = emptyMap()
)

@Keep
@IgnoreExtraProperties
data class TorrServerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val baseUrl: String = "",
    val region: String = "Україна",
    val username: String = "",
    val password: String = "",
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class TorrServerFile(
    val id: Int,
    val path: String,
    val lengthBytes: Long
)

data class TorrServerTorrent(
    val hash: String,
    val title: String,
    val poster: String = "",
    val totalSizeBytes: Long = 0L,
    val files: List<TorrServerFile> = emptyList()
)

data class StarterMoviePortal(
    val name: String,
    val url: String,
    val category: String,
    val description: String
)

object StarterCatalog {
    val ukrainianPortals = listOf(
        StarterMoviePortal(
            name = "Takflix",
            url = "https://takflix.com",
            category = "Українське кіно",
            description = "Онлайн-кінотеатр сучасного українського кіно"
        ),
        StarterMoviePortal(
            name = "MEGOGO",
            url = "https://megogo.net/ua",
            category = "Фільми та ТБ",
            description = "Фільми, серіали, спорт та українські телеканали"
        ),
        StarterMoviePortal(
            name = "Sweet.tv",
            url = "https://sweet.tv",
            category = "Кінозал",
            description = "Національний онлайн-кінотеатр з українським дубляжем"
        ),
        StarterMoviePortal(
            name = "Суспільне Медіа",
            url = "https://suspilne.media",
            category = "Новини і Док",
            description = "Документальні проєкти, ефіри та трансляції"
        )
    )

    const val OPEN_UA_IPTV_NAME = "Українське IPTV (Open)"
    const val OPEN_UA_IPTV_URL = "https://iptv-org.github.io/iptv/countries/ua.m3u"

    const val DEMO_HLS_TITLE = "Tears of Steel (Open 4K HLS)"
    const val DEMO_HLS_URL = "https://demo.unified-streaming.com/k8s/features/stable/video/tears-of-steel/tears-of-steel.ism/.m3u8"
}
