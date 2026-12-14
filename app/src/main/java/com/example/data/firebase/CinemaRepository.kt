package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.FavoriteChannel
import com.example.data.model.IptvPlaylist
import com.example.data.model.MovieSite
import com.example.data.model.SavedMedia
import com.example.data.model.TorrServerProfile
import com.example.data.model.WatchHistoryEntry
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CinemaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Потрібен вхід через Google перед доступом до даних.")

    private fun <T> observeUserCollection(
        userId: String,
        collectionName: String,
        clazz: Class<T>,
        orderByField: String = "updatedAt"
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Змінено активний обліковий запис." }
        val path = "users/$uid/$collectionName"
        emitAll(
            db.collection("users").document(uid).collection(collectionName)
                .orderBy(orderByField, Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMovieSites(userId: String): Flow<List<MovieSite>> =
        observeUserCollection(userId, "movieSites", MovieSite::class.java)

    fun observeSavedMedia(userId: String): Flow<List<SavedMedia>> =
        observeUserCollection(userId, "savedMedia", SavedMedia::class.java)

    fun observeIptvPlaylists(userId: String): Flow<List<IptvPlaylist>> =
        observeUserCollection(userId, "iptvPlaylists", IptvPlaylist::class.java)

    fun observeFavoriteChannels(userId: String): Flow<List<FavoriteChannel>> =
        observeUserCollection(userId, "favoriteChannels", FavoriteChannel::class.java)

    fun observeWatchHistory(userId: String): Flow<List<WatchHistoryEntry>> =
        observeUserCollection(userId, "watchHistory", WatchHistoryEntry::class.java)

    fun observeTorrServers(userId: String): Flow<List<TorrServerProfile>> =
        observeUserCollection(userId, "torrServers", TorrServerProfile::class.java)

    suspend fun addMovieSite(
        name: String,
        url: String,
        category: String,
        notes: String
    ): Result<Unit> {
        val cleanName = name.trim().take(80)
        val cleanUrl = normalizeHttpUrl(url)
        val cleanCategory = category.trim().ifBlank { "Фільми" }.take(40)
        val cleanNotes = notes.trim().take(200)
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Вкажіть назву сайту"))
        if (!isValidHttpUrl(cleanUrl) || cleanUrl.length > 500) {
            return Result.failure(IllegalArgumentException("Вкажіть коректну адресу сайту (http:// або https://)"))
        }
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/movieSites"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("movieSites").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "url" to cleanUrl,
                "category" to cleanCategory,
                "notes" to cleanNotes,
                "favorite" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleMovieSiteFavorite(siteId: String, favorite: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/movieSites/$siteId"
        return try {
            val uid = requireUserId()
            require(siteId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("movieSites").document(siteId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "favorite" to favorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMovieSite(siteId: String): Result<Unit> =
        deleteUserDoc("movieSites", siteId)

    suspend fun addSavedMedia(
        title: String,
        streamUrl: String,
        sourceSite: String,
        category: String
    ): Result<Unit> {
        val cleanTitle = title.trim().take(120)
        val cleanUrl = normalizeHttpUrl(streamUrl)
        val cleanSource = sourceSite.trim().take(120)
        val cleanCategory = category.trim().ifBlank { "Фільм" }.take(40)
        if (cleanTitle.isBlank()) return Result.failure(IllegalArgumentException("Вкажіть назву фільму або відео"))
        if (!isValidHttpUrl(cleanUrl) || cleanUrl.length > 1000) {
            return Result.failure(IllegalArgumentException("Вкажіть коректне посилання на потік"))
        }
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savedMedia"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("savedMedia").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "streamUrl" to cleanUrl,
                "sourceSite" to cleanSource,
                "category" to cleanCategory,
                "favorite" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleSavedMediaFavorite(mediaId: String, favorite: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/savedMedia/$mediaId"
        return try {
            val uid = requireUserId()
            require(mediaId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("savedMedia").document(mediaId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "favorite" to favorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedMedia(mediaId: String): Result<Unit> =
        deleteUserDoc("savedMedia", mediaId)

    suspend fun addIptvPlaylist(
        name: String,
        sourceUrl: String,
        inlineContent: String,
        sourceType: String,
        channelCount: Long
    ): Result<Unit> {
        val cleanName = name.trim().take(80)
        val cleanUrl = if (sourceType == "URL") normalizeHttpUrl(sourceUrl).take(1000) else ""
        val cleanInline = if (sourceType == "INLINE") inlineContent.trim().take(195000) else ""
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Вкажіть назву плейлиста"))
        if (sourceType == "URL" && !isValidHttpUrl(cleanUrl)) {
            return Result.failure(IllegalArgumentException("Вкажіть коректне URL-посилання на M3U"))
        }
        if (sourceType == "INLINE" && cleanInline.length < 7) {
            return Result.failure(IllegalArgumentException("Вміст M3U-файлу занадто короткий"))
        }
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/iptvPlaylists"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("iptvPlaylists").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "sourceUrl" to cleanUrl,
                "inlineContent" to cleanInline,
                "sourceType" to sourceType,
                "channelCount" to channelCount.coerceIn(0L, 50000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePlaylistChannelCount(playlistId: String, channelCount: Long): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/iptvPlaylists/$playlistId"
        return try {
            val uid = requireUserId()
            require(playlistId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("iptvPlaylists").document(playlistId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "channelCount" to channelCount.coerceIn(0L, 50000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteIptvPlaylist(playlistId: String): Result<Unit> =
        deleteUserDoc("iptvPlaylists", playlistId)

    suspend fun addFavoriteChannel(
        name: String,
        streamUrl: String,
        logoUrl: String,
        groupTitle: String,
        playlistName: String
    ): Result<Unit> {
        val cleanName = name.trim().take(120)
        val cleanUrl = normalizeHttpUrl(streamUrl)
        if (cleanName.isBlank() || !isValidHttpUrl(cleanUrl)) {
            return Result.failure(IllegalArgumentException("Некоректні дані каналу"))
        }
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/favoriteChannels"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("favoriteChannels").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "streamUrl" to cleanUrl.take(1000),
                "logoUrl" to logoUrl.trim().take(500),
                "groupTitle" to groupTitle.trim().take(60),
                "playlistName" to playlistName.trim().take(80),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteFavoriteChannel(channelId: String): Result<Unit> =
        deleteUserDoc("favoriteChannels", channelId)

    suspend fun recordWatchHistory(
        title: String,
        streamUrl: String,
        mediaType: String,
        playerMode: String
    ): Result<Unit> {
        val cleanTitle = title.trim().take(120).ifBlank { "Відеопотік" }
        val cleanUrl = normalizeHttpUrl(streamUrl)
        if (!isValidHttpUrl(cleanUrl) || cleanUrl.length > 1000) {
            return Result.failure(IllegalArgumentException("Некоректний URL потоку"))
        }
        val safeMediaType = when (mediaType) {
            "IPTV" -> "IPTV"
            "TORRSERVER" -> "TORRSERVER"
            else -> "MOVIE"
        }
        val safePlayerMode = if (playerMode == "EXTERNAL") "EXTERNAL" else "BUILTIN"
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/watchHistory"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("watchHistory").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "streamUrl" to cleanUrl,
                "mediaType" to safeMediaType,
                "playerMode" to safePlayerMode,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWatchHistoryEntry(historyId: String): Result<Unit> =
        deleteUserDoc("watchHistory", historyId)

    suspend fun addTorrServer(
        name: String,
        baseUrl: String,
        region: String,
        username: String,
        password: String
    ): Result<Unit> {
        val cleanName = name.trim().take(80)
        val cleanUrl = normalizeServerUrl(baseUrl).take(500)
        val cleanRegion = if (region in listOf("Україна", "Росія", "Локальний", "Інший")) region else "Інший"
        val cleanUser = username.trim().take(80)
        val cleanPass = password.take(120)
        if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Вкажіть назву сервера"))
        if (!isValidHttpUrl(cleanUrl)) {
            return Result.failure(IllegalArgumentException("Вкажіть коректну адресу сервера (http:// або https://)"))
        }
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/torrServers"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("torrServers").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "baseUrl" to cleanUrl,
                "region" to cleanRegion,
                "username" to cleanUser,
                "password" to cleanPass,
                "favorite" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleTorrServerFavorite(serverId: String, favorite: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/torrServers/$serverId"
        return try {
            val uid = requireUserId()
            require(serverId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("torrServers").document(serverId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "favorite" to favorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTorrServer(serverId: String): Result<Unit> =
        deleteUserDoc("torrServers", serverId)

    private suspend fun deleteUserDoc(collectionName: String, docId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$collectionName/$docId"
        return try {
            val uid = requireUserId()
            require(docId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection(collectionName).document(docId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        fun normalizeHttpUrl(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return ""
            return if (trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            ) {
                trimmed
            } else {
                "https://$trimmed"
            }
        }

        fun normalizeServerUrl(raw: String): String {
            val trimmed = raw.trim().trimEnd('/')
            if (trimmed.isEmpty()) return ""
            return if (trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            ) {
                trimmed
            } else {
                "http://$trimmed"
            }
        }

        fun isValidHttpUrl(url: String): Boolean =
            url.length >= 8 &&
                (url.startsWith("http://", ignoreCase = true) ||
                    url.startsWith("https://", ignoreCase = true))
    }
}
