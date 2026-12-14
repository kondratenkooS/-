package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.CinemaRepository
import com.example.data.iptv.M3uParser
import com.example.data.iptv.M3uPlaylistService
import com.example.data.model.FavoriteChannel
import com.example.data.model.IptvChannel
import com.example.data.model.IptvPlaylist
import com.example.data.model.MovieSite
import com.example.data.model.PlaybackRequest
import com.example.data.model.PlayerPreference
import com.example.data.model.SavedMedia
import com.example.data.model.StarterCatalog
import com.example.data.model.StarterMoviePortal
import com.example.data.model.TorrServerProfile
import com.example.data.model.TorrServerTorrent
import com.example.data.model.WatchHistoryEntry
import com.example.data.preferences.PlayerPreferences
import com.example.data.torrserver.TorrServerClient
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class IptvViewerState(
    val activePlaylistId: String? = null,
    val activePlaylistName: String = "",
    val channels: List<IptvChannel> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val searchQuery: String = "",
    val selectedGroup: String = "Усі"
)

data class TorrServerViewerState(
    val activeServerId: String? = null,
    val selectedRegionFilter: String = "Усі",
    val connectionStatus: String? = null,
    val isConnectionOnline: Boolean? = null,
    val isCheckingConnection: Boolean = false,
    val torrents: List<TorrServerTorrent> = emptyList(),
    val isLoadingTorrents: Boolean = false,
    val isAddingTorrent: Boolean = false,
    val errorMessage: String? = null,
    val expandedHash: String? = null,
    val prefilledMagnet: String = ""
)

class CinemaViewModel(
    private val repository: CinemaRepository,
    private val m3uService: M3uPlaylistService,
    private val playerPreferences: PlayerPreferences,
    private val currentUserId: String,
    private val torrServerClient: TorrServerClient = TorrServerClient()
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val events = _events.asSharedFlow()

    val movieSitesState: StateFlow<UiState<List<MovieSite>>> =
        repository.observeMovieSites(currentUserId).toUiState("список сайтів")

    val savedMediaState: StateFlow<UiState<List<SavedMedia>>> =
        repository.observeSavedMedia(currentUserId).toUiState("збережені фільми")

    val playlistsState: StateFlow<UiState<List<IptvPlaylist>>> =
        repository.observeIptvPlaylists(currentUserId).toUiState("IPTV плейлисти")

    val favoriteChannelsState: StateFlow<UiState<List<FavoriteChannel>>> =
        repository.observeFavoriteChannels(currentUserId).toUiState("обрані канали")

    val watchHistoryState: StateFlow<UiState<List<WatchHistoryEntry>>> =
        repository.observeWatchHistory(currentUserId).toUiState("історію переглядів")

    val torrServersState: StateFlow<UiState<List<TorrServerProfile>>> =
        repository.observeTorrServers(currentUserId).toUiState("сервери TorrServer")

    val playerPreference: StateFlow<PlayerPreference> = playerPreferences.playerPreference
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PlayerPreference.ASK)

    private val _iptvViewer = MutableStateFlow(IptvViewerState())
    val iptvViewer: StateFlow<IptvViewerState> = _iptvViewer.asStateFlow()

    private val _torrServerViewer = MutableStateFlow(TorrServerViewerState())
    val torrServerViewer: StateFlow<TorrServerViewerState> = _torrServerViewer.asStateFlow()

    private val _activePlayback = MutableStateFlow<PlaybackRequest?>(null)
    val activePlayback: StateFlow<PlaybackRequest?> = _activePlayback.asStateFlow()

    private val _activeBrowserSite = MutableStateFlow<MovieSite?>(null)
    val activeBrowserSite: StateFlow<MovieSite?> = _activeBrowserSite.asStateFlow()

    private val _pendingPlayerChoice = MutableStateFlow<PlaybackRequest?>(null)
    val pendingPlayerChoice: StateFlow<PlaybackRequest?> = _pendingPlayerChoice.asStateFlow()

    init {
        viewModelScope.launch {
            playlistsState.collect { state ->
                if (state is UiState.Success && state.data.isNotEmpty()) {
                    val currentId = _iptvViewer.value.activePlaylistId
                    val stillExists = state.data.any { it.id == currentId }
                    if (currentId == null || !stillExists) {
                        selectAndLoadPlaylist(state.data.first())
                    }
                } else if (state is UiState.Success && state.data.isEmpty()) {
                    _iptvViewer.value = IptvViewerState()
                }
            }
        }
        viewModelScope.launch {
            torrServersState.collect { state ->
                if (state is UiState.Success && state.data.isNotEmpty()) {
                    val currentId = _torrServerViewer.value.activeServerId
                    val stillExists = state.data.any { it.id == currentId }
                    if (currentId == null || !stillExists) {
                        selectTorrServer(state.data.first())
                    }
                } else if (state is UiState.Success && state.data.isEmpty()) {
                    _torrServerViewer.value = TorrServerViewerState(
                        selectedRegionFilter = _torrServerViewer.value.selectedRegionFilter,
                        prefilledMagnet = _torrServerViewer.value.prefilledMagnet
                    )
                }
            }
        }
    }

    private fun <T> Flow<List<T>>.toUiState(label: String): StateFlow<UiState<List<T>>> =
        map<List<T>, UiState<List<T>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("CinemaVM", "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Не вдалося завантажити $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    fun setPlayerPreference(preference: PlayerPreference) {
        viewModelScope.launch {
            playerPreferences.setPlayerPreference(preference)
            _events.tryEmit("Режим плеєра: ${preference.titleUk}")
        }
    }

    fun openMovieSiteInBrowser(site: MovieSite) {
        _activeBrowserSite.value = site
    }

    fun closeBrowser() {
        _activeBrowserSite.value = null
    }

    fun requestPlayback(
        request: PlaybackRequest,
        forceMode: PlayerPreference? = null,
        onLaunchExternal: (PlaybackRequest) -> Unit
    ) {
        val mode = forceMode ?: playerPreference.value
        when (mode) {
            PlayerPreference.BUILTIN -> launchBuiltinPlayer(request)
            PlayerPreference.EXTERNAL -> {
                logWatchHistory(request, "EXTERNAL")
                onLaunchExternal(request)
            }
            PlayerPreference.ASK -> _pendingPlayerChoice.value = request
        }
    }

    fun dismissPlayerChoice() {
        _pendingPlayerChoice.value = null
    }

    fun launchBuiltinPlayer(request: PlaybackRequest) {
        _pendingPlayerChoice.value = null
        logWatchHistory(request, "BUILTIN")
        _activePlayback.value = request
    }

    fun launchExternalAndRecord(request: PlaybackRequest, onLaunchExternal: (PlaybackRequest) -> Unit) {
        _pendingPlayerChoice.value = null
        logWatchHistory(request, "EXTERNAL")
        onLaunchExternal(request)
    }

    fun closeBuiltinPlayer() {
        _activePlayback.value = null
    }

    fun addMovieSite(name: String, url: String, category: String, notes: String) {
        viewModelScope.launch {
            repository.addMovieSite(name, url, category, notes)
                .onSuccess { _events.tryEmit("Сайт «${name.trim()}» додано") }
                .onFailure { _events.tryEmit(it.message ?: "Не вдалося додати сайт") }
        }
    }

    fun addStarterPortal(portal: StarterMoviePortal) {
        addMovieSite(
            name = portal.name,
            url = portal.url,
            category = portal.category,
            notes = portal.description
        )
    }

    fun toggleMovieSiteFavorite(site: MovieSite) {
        viewModelScope.launch {
            repository.toggleMovieSiteFavorite(site.id, !site.favorite)
                .onFailure { _events.tryEmit(it.message ?: "Не вдалося оновити обране") }
        }
    }

    fun deleteMovieSite(siteId: String) {
        viewModelScope.launch {
            repository.deleteMovieSite(siteId)
                .onSuccess { _events.tryEmit("Сайт видалено") }
                .onFailure { _events.tryEmit(it.message ?: "Не вдалося видалити сайт") }
        }
    }

    fun addSavedMedia(title: String, streamUrl: String, sourceSite: String, category: String) {
        viewModelScope.launch {
            repository.addSavedMedia(title, streamUrl, sourceSite, category)
                .onSuccess { _events.tryEmit("Посилання збережено") }
                .onFailure { _events.tryEmit(it.message ?: "Не вдалося зберегти посилання") }
        }
    }

    fun addDemoStream() {
        addSavedMedia(
            title = StarterCatalog.DEMO_HLS_TITLE,
            streamUrl = StarterCatalog.DEMO_HLS_URL,
            sourceSite = "Open HLS Demo",
            category = "Тест 4K"
        )
    }

    fun toggleSavedMediaFavorite(media: SavedMedia) {
        viewModelScope.launch {
            repository.toggleSavedMediaFavorite(media.id, !media.favorite)
                .onFailure { _events.tryEmit(it.message ?: "Не вдалося оновити обране") }
        }
    }

    fun deleteSavedMedia(mediaId: String) {
        viewModelScope.launch {
            repository.deleteSavedMedia(mediaId)
                .onSuccess { _events.tryEmit("Посилання видалено") }
                .onFailure { _events.tryEmit(it.message ?: "Не вдалося видалити") }
        }
    }

    fun addIptvPlaylistByUrl(name: String, url: String) {
        val cleanUrl = CinemaRepository.normalizeHttpUrl(url)
        val cleanName = name.trim().ifBlank { "IPTV Плейлист" }
        viewModelScope.launch {
            _iptvViewer.value = _iptvViewer.value.copy(isLoading = true, errorMessage = null)
            val parsedResult = m3uService.fetchAndParse(cleanUrl, cleanName)
            val count = parsedResult.getOrNull()?.size?.toLong() ?: 0L
            repository.addIptvPlaylist(
                name = cleanName,
                sourceUrl = cleanUrl,
                inlineContent = "",
                sourceType = "URL",
                channelCount = count
            ).onSuccess {
                if (parsedResult.isSuccess) {
                    _events.tryEmit("Плейлист «$cleanName» додано ($count каналів)")
                } else {
                    _events.tryEmit("Плейлист збережено, але потоки не вдалося завантажити зараз")
                }
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Не вдалося зберегти плейлист")
            }
            parsedResult.getOrNull()?.let { channels ->
                _iptvViewer.value = _iptvViewer.value.copy(
                    activePlaylistName = cleanName,
                    channels = channels,
                    isLoading = false,
                    errorMessage = null,
                    selectedGroup = "Усі"
                )
            } ?: run {
                _iptvViewer.value = _iptvViewer.value.copy(isLoading = false)
            }
        }
    }

    fun addIptvPlaylistFromInline(name: String, rawM3u: String) {
        val cleanName = name.trim().ifBlank { "Локальний IPTV" }
        val channels = M3uParser.parse(rawM3u, cleanName)
        if (channels.isEmpty()) {
            _events.tryEmit("У файлі/тексті не знайдено жодного каналу #EXTINF або URL")
            return
        }
        viewModelScope.launch {
            repository.addIptvPlaylist(
                name = cleanName,
                sourceUrl = "",
                inlineContent = rawM3u,
                sourceType = "INLINE",
                channelCount = channels.size.toLong()
            ).onSuccess {
                _events.tryEmit("Імпортовано «$cleanName» (${channels.size} каналів)")
                _iptvViewer.value = _iptvViewer.value.copy(
                    activePlaylistName = cleanName,
                    channels = channels,
                    isLoading = false,
                    errorMessage = null,
                    selectedGroup = "Усі"
                )
            }.onFailure {
                _events.tryEmit(it.message ?: "Не вдалося зберегти локальний плейлист")
            }
        }
    }

    fun addOpenUkrainianIptv() {
        addIptvPlaylistByUrl(
            name = StarterCatalog.OPEN_UA_IPTV_NAME,
            url = StarterCatalog.OPEN_UA_IPTV_URL
        )
    }

    fun selectAndLoadPlaylist(playlist: IptvPlaylist) {
        viewModelScope.launch {
            _iptvViewer.value = _iptvViewer.value.copy(
                activePlaylistId = playlist.id,
                activePlaylistName = playlist.name,
                isLoading = true,
                errorMessage = null,
                selectedGroup = "Усі"
            )
            if (playlist.sourceType == "INLINE") {
                val parsed = M3uParser.parse(playlist.inlineContent, playlist.name)
                _iptvViewer.value = _iptvViewer.value.copy(
                    channels = parsed,
                    isLoading = false,
                    errorMessage = if (parsed.isEmpty()) "Каналів не знайдено" else null
                )
            } else {
                val res = m3uService.fetchAndParse(playlist.sourceUrl, playlist.name)
                res.onSuccess { channels ->
                    _iptvViewer.value = _iptvViewer.value.copy(
                        channels = channels,
                        isLoading = false,
                        errorMessage = null
                    )
                    if (channels.size.toLong() != playlist.channelCount) {
                        repository.updatePlaylistChannelCount(playlist.id, channels.size.toLong())
                    }
                }.onFailure { err ->
                    _iptvViewer.value = _iptvViewer.value.copy(
                        channels = emptyList(),
                        isLoading = false,
                        errorMessage = err.message ?: "Помилка завантаження плейлиста"
                    )
                }
            }
        }
    }

    fun deleteIptvPlaylist(playlistId: String) {
        viewModelScope.launch {
            repository.deleteIptvPlaylist(playlistId)
                .onSuccess { _events.tryEmit("Плейлист видалено") }
                .onFailure { _events.tryEmit(it.message ?: "Помилка видалення плейлиста") }
        }
    }

    fun updateIptvSearch(query: String) {
        _iptvViewer.value = _iptvViewer.value.copy(searchQuery = query)
    }

    fun selectIptvGroup(group: String) {
        _iptvViewer.value = _iptvViewer.value.copy(selectedGroup = group)
    }

    fun toggleFavoriteChannel(channel: IptvChannel, existingFavorites: List<FavoriteChannel>) {
        viewModelScope.launch {
            val match = existingFavorites.firstOrNull { it.streamUrl == channel.streamUrl }
            if (match != null) {
                repository.deleteFavoriteChannel(match.id)
                    .onSuccess { _events.tryEmit("Видалено з обраних каналів") }
            } else {
                repository.addFavoriteChannel(
                    name = channel.name,
                    streamUrl = channel.streamUrl,
                    logoUrl = channel.logoUrl,
                    groupTitle = channel.groupTitle,
                    playlistName = channel.playlistName
                ).onSuccess {
                    _events.tryEmit("Канал «${channel.name}» в обраному")
                }.onFailure {
                    _events.tryEmit(it.message ?: "Не вдалося додати канал в обране")
                }
            }
        }
    }

    fun deleteFavoriteChannel(channelId: String) {
        viewModelScope.launch {
            repository.deleteFavoriteChannel(channelId)
        }
    }

    fun deleteWatchHistoryEntry(historyId: String) {
        viewModelScope.launch {
            repository.deleteWatchHistoryEntry(historyId)
        }
    }

    fun setTorrRegionFilter(region: String) {
        val currentState = _torrServerViewer.value.copy(selectedRegionFilter = region)
        _torrServerViewer.value = currentState
        val servers = (torrServersState.value as? UiState.Success)?.data.orEmpty()
        val matching = if (region == "Усі") servers else servers.filter { it.region == region }
        if (matching.isNotEmpty() && matching.none { it.id == currentState.activeServerId }) {
            selectTorrServer(matching.first())
        }
    }

    fun selectTorrServer(profile: TorrServerProfile) {
        _torrServerViewer.value = _torrServerViewer.value.copy(
            activeServerId = profile.id,
            connectionStatus = "Перевірка з'єднання з ${profile.baseUrl}...",
            isConnectionOnline = null,
            errorMessage = null,
            expandedHash = null
        )
        checkTorrServerConnection(profile)
        refreshTorrServerTorrents(profile)
    }

    fun addTorrServer(
        name: String,
        baseUrl: String,
        region: String,
        username: String,
        password: String
    ) {
        viewModelScope.launch {
            repository.addTorrServer(name, baseUrl, region, username, password)
                .onSuccess { _events.tryEmit("Сервер «${name.trim()}» ($region) збережено") }
                .onFailure { _events.tryEmit(it.message ?: "Не вдалося зберегти сервер") }
        }
    }

    fun addLocalTorrServerPreset() {
        addTorrServer(
            name = "Локальний TorrServe",
            baseUrl = "http://127.0.0.1:8090",
            region = "Локальний",
            username = "",
            password = ""
        )
    }

    fun toggleTorrServerFavorite(profile: TorrServerProfile) {
        viewModelScope.launch {
            repository.toggleTorrServerFavorite(profile.id, !profile.favorite)
                .onFailure { _events.tryEmit(it.message ?: "Не вдалося оновити обране") }
        }
    }

    fun deleteTorrServer(serverId: String) {
        viewModelScope.launch {
            repository.deleteTorrServer(serverId)
                .onSuccess { _events.tryEmit("Сервер видалено") }
                .onFailure { _events.tryEmit(it.message ?: "Не вдалося видалити сервер") }
        }
    }

    fun checkTorrServerConnection(profile: TorrServerProfile) {
        viewModelScope.launch {
            _torrServerViewer.value = _torrServerViewer.value.copy(isCheckingConnection = true)
            torrServerClient.echo(profile)
                .onSuccess { version ->
                    _torrServerViewer.value = _torrServerViewer.value.copy(
                        isCheckingConnection = false,
                        isConnectionOnline = true,
                        connectionStatus = "Онлайн • $version"
                    )
                }
                .onFailure { err ->
                    _torrServerViewer.value = _torrServerViewer.value.copy(
                        isCheckingConnection = false,
                        isConnectionOnline = false,
                        connectionStatus = err.message ?: "Сервер недоступний"
                    )
                }
        }
    }

    fun refreshTorrServerTorrents(profile: TorrServerProfile) {
        viewModelScope.launch {
            _torrServerViewer.value = _torrServerViewer.value.copy(
                isLoadingTorrents = true,
                errorMessage = null
            )
            torrServerClient.listTorrents(profile)
                .onSuccess { list ->
                    _torrServerViewer.value = _torrServerViewer.value.copy(
                        torrents = list,
                        isLoadingTorrents = false,
                        errorMessage = null
                    )
                }
                .onFailure { err ->
                    _torrServerViewer.value = _torrServerViewer.value.copy(
                        torrents = emptyList(),
                        isLoadingTorrents = false,
                        errorMessage = err.message ?: "Не вдалося завантажити торренти з ${profile.baseUrl}"
                    )
                }
        }
    }

    fun addMagnetToTorrServer(profile: TorrServerProfile, link: String, title: String = "") {
        val cleanLink = link.trim()
        if (cleanLink.isBlank()) return
        viewModelScope.launch {
            _torrServerViewer.value = _torrServerViewer.value.copy(
                isAddingTorrent = true,
                errorMessage = null
            )
            torrServerClient.addTorrent(profile, cleanLink, title)
                .onSuccess { added ->
                    val updatedList = buildList {
                        add(added)
                        addAll(_torrServerViewer.value.torrents.filterNot { it.hash == added.hash })
                    }
                    _torrServerViewer.value = _torrServerViewer.value.copy(
                        torrents = updatedList,
                        isAddingTorrent = false,
                        expandedHash = added.hash,
                        prefilledMagnet = ""
                    )
                    _events.tryEmit("Торрент «${added.title}» додано")
                    if (added.files.isEmpty() && added.hash.isNotBlank()) {
                        refreshSingleTorrent(profile, added.hash)
                    }
                }
                .onFailure { err ->
                    _torrServerViewer.value = _torrServerViewer.value.copy(
                        isAddingTorrent = false,
                        errorMessage = err.message ?: "Помилка додавання торрента"
                    )
                    _events.tryEmit(err.message ?: "Помилка додавання торрента")
                }
        }
    }

    fun sendMagnetFromBrowser(magnetUrl: String) {
        val servers = (torrServersState.value as? UiState.Success)?.data.orEmpty()
        val active = servers.firstOrNull { it.id == _torrServerViewer.value.activeServerId }
            ?: servers.firstOrNull()
        if (active == null) {
            _torrServerViewer.value = _torrServerViewer.value.copy(prefilledMagnet = magnetUrl)
            _events.tryEmit("Додайте TorrServer, щоб відкрити це magnet-посилання")
        } else {
            addMagnetToTorrServer(active, magnetUrl)
        }
    }

    fun toggleTorrentExpanded(profile: TorrServerProfile, hash: String) {
        val currentlyExpanded = _torrServerViewer.value.expandedHash
        if (currentlyExpanded == hash) {
            _torrServerViewer.value = _torrServerViewer.value.copy(expandedHash = null)
        } else {
            _torrServerViewer.value = _torrServerViewer.value.copy(expandedHash = hash)
            val target = _torrServerViewer.value.torrents.firstOrNull { it.hash == hash }
            if (target != null && target.files.isEmpty()) {
                refreshSingleTorrent(profile, hash)
            }
        }
    }

    fun refreshSingleTorrent(profile: TorrServerProfile, hash: String) {
        viewModelScope.launch {
            torrServerClient.getTorrent(profile, hash)
                .onSuccess { updated ->
                    val replaced = _torrServerViewer.value.torrents.map { item ->
                        if (item.hash == updated.hash) updated else item
                    }
                    _torrServerViewer.value = _torrServerViewer.value.copy(torrents = replaced)
                }
                .onFailure { err ->
                    _events.tryEmit(err.message ?: "Не вдалося оновити файли торрента")
                }
        }
    }

    fun removeTorrentFromServer(profile: TorrServerProfile, hash: String) {
        viewModelScope.launch {
            torrServerClient.removeTorrent(profile, hash)
                .onSuccess {
                    val remaining = _torrServerViewer.value.torrents.filterNot { it.hash == hash }
                    _torrServerViewer.value = _torrServerViewer.value.copy(
                        torrents = remaining,
                        expandedHash = if (_torrServerViewer.value.expandedHash == hash) null else _torrServerViewer.value.expandedHash
                    )
                    _events.tryEmit("Торрент видалено із сервера")
                }
                .onFailure { err ->
                    _events.tryEmit(err.message ?: "Не вдалося видалити торрент")
                }
        }
    }

    fun showUiMessage(message: String) {
        _events.tryEmit(message)
    }

    private fun logWatchHistory(request: PlaybackRequest, playerMode: String) {
        viewModelScope.launch {
            repository.recordWatchHistory(
                title = request.title,
                streamUrl = request.streamUrl,
                mediaType = request.mediaType,
                playerMode = playerMode
            )
        }
    }
}
