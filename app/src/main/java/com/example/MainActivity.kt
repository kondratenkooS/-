package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.CinemaRepository
import com.example.data.iptv.M3uPlaylistService
import com.example.data.model.PlaybackRequest
import com.example.data.model.PlayerPreference
import com.example.data.preferences.PlayerPreferences
import com.example.data.torrserver.TorrServerClient
import com.example.player.ExternalPlayerLauncher
import com.example.ui.CinemaViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutUser
import com.example.ui.browser.SiteBrowserScreen
import com.example.ui.player.BuiltinPlayerScreen
import com.example.ui.screens.AddMovieSiteDialog
import com.example.ui.screens.AddPlaylistDialog
import com.example.ui.screens.AddSavedMediaDialog
import com.example.ui.screens.AddTorrServerDialog
import com.example.ui.screens.CinemaHomeScreen
import com.example.ui.screens.IptvScreen
import com.example.ui.screens.MovieSitesScreen
import com.example.ui.screens.PlayerChoiceBottomSheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.TorrServerScreen
import com.example.ui.theme.KinoGold
import com.example.ui.theme.KinoGoldMuted
import com.example.ui.theme.KinoMidnight
import com.example.ui.theme.KinoObsidian
import com.example.ui.theme.KinoTextPrimary
import com.example.ui.theme.KinoTextSecondary
import com.example.ui.theme.KinoKhvyliaTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KinoKhvyliaTheme {
                AppNavigation()
            }
        }
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private enum class MainTab(
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTagName: String
) {
    CINEMA(R.string.nav_cinema, Icons.Rounded.Movie, Icons.Outlined.Movie, "tab_cinema"),
    SITES(R.string.nav_sites, Icons.Rounded.Language, Icons.Outlined.Language, "tab_sites"),
    IPTV(R.string.nav_iptv, Icons.Rounded.LiveTv, Icons.Outlined.LiveTv, "tab_iptv"),
    TORRSERVER(R.string.nav_torrserver, Icons.Rounded.Dns, Icons.Outlined.Dns, "tab_torrserver"),
    PROFILE(R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person, "tab_profile")
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            MainShell(user = user)
        }
    }
}

@Composable
private fun MainShell(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: CinemaViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                CinemaViewModel(
                    repository = CinemaRepository(db),
                    m3uService = M3uPlaylistService(),
                    playerPreferences = PlayerPreferences(app),
                    currentUserId = user.uid,
                    torrServerClient = TorrServerClient()
                )
            }
        }
    )

    val movieSitesState by viewModel.movieSitesState.collectAsStateWithLifecycle()
    val savedMediaState by viewModel.savedMediaState.collectAsStateWithLifecycle()
    val playlistsState by viewModel.playlistsState.collectAsStateWithLifecycle()
    val favoriteChannelsState by viewModel.favoriteChannelsState.collectAsStateWithLifecycle()
    val watchHistoryState by viewModel.watchHistoryState.collectAsStateWithLifecycle()
    val torrServersState by viewModel.torrServersState.collectAsStateWithLifecycle()
    val playerPreference by viewModel.playerPreference.collectAsStateWithLifecycle()
    val iptvViewer by viewModel.iptvViewer.collectAsStateWithLifecycle()
    val torrServerViewer by viewModel.torrServerViewer.collectAsStateWithLifecycle()
    val activePlayback by viewModel.activePlayback.collectAsStateWithLifecycle()
    val activeBrowserSite by viewModel.activeBrowserSite.collectAsStateWithLifecycle()
    val pendingChoice by viewModel.pendingPlayerChoice.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableStateOf(MainTab.CINEMA) }
    var showAddSiteDialog by remember { mutableStateOf(false) }
    var showAddMediaDialog by remember { mutableStateOf(false) }
    var showAddPlaylistDialog by remember { mutableStateOf(false) }
    var showAddTorrServerDialog by remember { mutableStateOf(false) }
    var addTorrServerInitialRegion by remember { mutableStateOf("Україна") }

    fun launchExternal(request: PlaybackRequest) {
        when (val res = ExternalPlayerLauncher.launchExternalPlayer(context, request.streamUrl, request.title)) {
            is ExternalPlayerLauncher.LaunchResult.Launched -> Unit
            is ExternalPlayerLauncher.LaunchResult.Error -> {
                scope.launch { snackbarHostState.showSnackbar(res.message) }
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Full-screen overlays: Built-in ExoPlayer or Cinema WebView Browser
    val currentPlayback = activePlayback
    if (currentPlayback != null) {
        BuiltinPlayerScreen(
            request = currentPlayback,
            onClose = { viewModel.closeBuiltinPlayer() },
            onSwitchToExternal = { req ->
                viewModel.closeBuiltinPlayer()
                viewModel.launchExternalAndRecord(req, ::launchExternal)
            }
        )
        return
    }

    val currentBrowserSite = activeBrowserSite
    if (currentBrowserSite != null) {
        SiteBrowserScreen(
            site = currentBrowserSite,
            onClose = { viewModel.closeBrowser() },
            onPlayBuiltin = { req ->
                viewModel.closeBrowser()
                viewModel.launchBuiltinPlayer(req)
            },
            onPlayExternal = { req ->
                viewModel.launchExternalAndRecord(req, ::launchExternal)
            },
            onSaveStream = { title, url, src ->
                viewModel.addSavedMedia(title, url, src, "Фільм")
            },
            onSendMagnetToTorrServer = { magnetUrl ->
                viewModel.closeBrowser()
                selectedTab = MainTab.TORRSERVER
                viewModel.sendMagnetFromBrowser(magnetUrl)
            }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = KinoObsidian,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = KinoMidnight) {
                        MainTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.titleRes)
                                    )
                                },
                                label = { Text(stringResource(tab.titleRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = KinoGold,
                                    selectedTextColor = KinoGold,
                                    indicatorColor = KinoGoldMuted,
                                    unselectedIconColor = KinoTextSecondary,
                                    unselectedTextColor = KinoTextSecondary
                                ),
                                modifier = Modifier.testTag(tab.testTagName)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = KinoMidnight,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.titleRes)
                                    )
                                },
                                label = { Text(stringResource(tab.titleRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = KinoGold,
                                    selectedTextColor = KinoGold,
                                    indicatorColor = KinoGoldMuted,
                                    unselectedIconColor = KinoTextSecondary,
                                    unselectedTextColor = KinoTextSecondary
                                ),
                                modifier = Modifier.testTag(tab.testTagName)
                            )
                        }
                    }
                }

                when (selectedTab) {
                    MainTab.CINEMA -> CinemaHomeScreen(
                        savedMediaState = savedMediaState,
                        historyState = watchHistoryState,
                        onPlayRequest = { req, forceMode ->
                            viewModel.requestPlayback(req, forceMode, ::launchExternal)
                        },
                        onOpenAddMedia = { showAddMediaDialog = true },
                        onNavigateToSites = { selectedTab = MainTab.SITES },
                        onAddDemoStream = { viewModel.addDemoStream() },
                        onToggleFavorite = { viewModel.toggleSavedMediaFavorite(it) },
                        onDeleteMedia = { viewModel.deleteSavedMedia(it) }
                    )

                    MainTab.SITES -> MovieSitesScreen(
                        sitesState = movieSitesState,
                        onOpenAddSite = { showAddSiteDialog = true },
                        onAddStarterPortal = { viewModel.addStarterPortal(it) },
                        onOpenSiteBrowser = { viewModel.openMovieSiteInBrowser(it) },
                        onToggleFavorite = { viewModel.toggleMovieSiteFavorite(it) },
                        onDeleteSite = { viewModel.deleteMovieSite(it) }
                    )

                    MainTab.IPTV -> IptvScreen(
                        playlistsState = playlistsState,
                        favoritesState = favoriteChannelsState,
                        viewerState = iptvViewer,
                        onOpenAddPlaylist = { showAddPlaylistDialog = true },
                        onAddOpenUaPlaylist = { viewModel.addOpenUkrainianIptv() },
                        onSelectPlaylist = { viewModel.selectAndLoadPlaylist(it) },
                        onDeletePlaylist = { viewModel.deleteIptvPlaylist(it) },
                        onSearchChange = { viewModel.updateIptvSearch(it) },
                        onSelectGroup = { viewModel.selectIptvGroup(it) },
                        onToggleFavoriteChannel = { ch, favs -> viewModel.toggleFavoriteChannel(ch, favs) },
                        onPlayRequest = { req, forceMode ->
                            viewModel.requestPlayback(req, forceMode, ::launchExternal)
                        }
                    )

                    MainTab.TORRSERVER -> TorrServerScreen(
                        serversState = torrServersState,
                        viewerState = torrServerViewer,
                        onOpenAddServer = { initialRegion ->
                            addTorrServerInitialRegion = initialRegion
                            showAddTorrServerDialog = true
                        },
                        onAddLocalPreset = { viewModel.addLocalTorrServerPreset() },
                        onSelectRegionFilter = { viewModel.setTorrRegionFilter(it) },
                        onSelectServer = { viewModel.selectTorrServer(it) },
                        onToggleFavorite = { viewModel.toggleTorrServerFavorite(it) },
                        onDeleteServer = { viewModel.deleteTorrServer(it) },
                        onCheckConnection = { viewModel.checkTorrServerConnection(it) },
                        onRefreshTorrents = { viewModel.refreshTorrServerTorrents(it) },
                        onAddMagnet = { server, link, title ->
                            viewModel.addMagnetToTorrServer(server, link, title)
                        },
                        onToggleTorrentExpanded = { server, hash ->
                            viewModel.toggleTorrentExpanded(server, hash)
                        },
                        onRefreshTorrent = { server, hash ->
                            viewModel.refreshSingleTorrent(server, hash)
                        },
                        onRemoveTorrent = { server, hash ->
                            viewModel.removeTorrentFromServer(server, hash)
                        },
                        onPlayRequest = { req, forceMode ->
                            viewModel.requestPlayback(req, forceMode, ::launchExternal)
                        },
                        onShowMessage = { viewModel.showUiMessage(it) }
                    )

                    MainTab.PROFILE -> ProfileScreen(
                        user = user,
                        playerPreference = playerPreference,
                        historyState = watchHistoryState,
                        onSelectPlayerPreference = { viewModel.setPlayerPreference(it) },
                        onPlayHistoryEntry = { req ->
                            viewModel.requestPlayback(req, null, ::launchExternal)
                        },
                        onDeleteHistoryEntry = { viewModel.deleteWatchHistoryEntry(it) },
                        onSignOut = {
                            signOutUser(credentialManager, scope)
                        }
                    )
                }
            }
        }
    }

    pendingChoice?.let { request ->
        PlayerChoiceBottomSheet(
            request = request,
            onDismiss = { viewModel.dismissPlayerChoice() },
            onSelectBuiltin = { viewModel.launchBuiltinPlayer(it) },
            onSelectExternal = { viewModel.launchExternalAndRecord(it, ::launchExternal) }
        )
    }

    if (showAddSiteDialog) {
        AddMovieSiteDialog(
            onDismiss = { showAddSiteDialog = false },
            onConfirm = { name, url, cat, notes ->
                viewModel.addMovieSite(name, url, cat, notes)
            }
        )
    }

    if (showAddMediaDialog) {
        AddSavedMediaDialog(
            onDismiss = { showAddMediaDialog = false },
            onConfirm = { title, url, src, cat ->
                viewModel.addSavedMedia(title, url, src, cat)
            }
        )
    }

    if (showAddPlaylistDialog) {
        AddPlaylistDialog(
            onDismiss = { showAddPlaylistDialog = false },
            onAddByUrl = { name, url ->
                viewModel.addIptvPlaylistByUrl(name, url)
            },
            onAddInline = { name, raw ->
                viewModel.addIptvPlaylistFromInline(name, raw)
            }
        )
    }

    if (showAddTorrServerDialog) {
        AddTorrServerDialog(
            initialRegion = addTorrServerInitialRegion,
            onDismiss = { showAddTorrServerDialog = false },
            onConfirm = { name, baseUrl, region, username, password ->
                viewModel.addTorrServer(name, baseUrl, region, username, password)
            }
        )
    }
}
