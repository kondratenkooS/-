package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.PlaybackRequest
import com.example.data.model.PlayerPreference
import com.example.data.model.TorrServerFile
import com.example.data.model.TorrServerProfile
import com.example.data.model.TorrServerTorrent
import com.example.data.torrserver.TorrServerClient
import com.example.ui.TorrServerViewerState
import com.example.ui.UiState
import com.example.ui.theme.KinoAzure
import com.example.ui.theme.KinoEmerald
import com.example.ui.theme.KinoGold
import com.example.ui.theme.KinoLiveRed
import com.example.ui.theme.KinoObsidian
import com.example.ui.theme.KinoOutline
import com.example.ui.theme.KinoSurface
import com.example.ui.theme.KinoSurfaceElevated
import com.example.ui.theme.KinoTextMuted
import com.example.ui.theme.KinoTextPrimary
import com.example.ui.theme.KinoTextSecondary

@Composable
fun TorrServerScreen(
    serversState: UiState<List<TorrServerProfile>>,
    viewerState: TorrServerViewerState,
    onOpenAddServer: (initialRegion: String) -> Unit,
    onAddLocalPreset: () -> Unit,
    onSelectRegionFilter: (String) -> Unit,
    onSelectServer: (TorrServerProfile) -> Unit,
    onToggleFavorite: (TorrServerProfile) -> Unit,
    onDeleteServer: (String) -> Unit,
    onCheckConnection: (TorrServerProfile) -> Unit,
    onRefreshTorrents: (TorrServerProfile) -> Unit,
    onAddMagnet: (TorrServerProfile, link: String, title: String) -> Unit,
    onToggleTorrentExpanded: (TorrServerProfile, hash: String) -> Unit,
    onRefreshTorrent: (TorrServerProfile, hash: String) -> Unit,
    onRemoveTorrent: (TorrServerProfile, hash: String) -> Unit,
    onPlayRequest: (PlaybackRequest, PlayerPreference?) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var magnetInput by remember { mutableStateOf(viewerState.prefilledMagnet) }
    var torrentTitleInput by remember { mutableStateOf("") }

    LaunchedEffect(viewerState.prefilledMagnet) {
        if (viewerState.prefilledMagnet.isNotBlank() && viewerState.prefilledMagnet != magnetInput) {
            magnetInput = viewerState.prefilledMagnet
        }
    }

    val allServers = (serversState as? UiState.Success)?.data.orEmpty()
    val filteredServers = remember(allServers, viewerState.selectedRegionFilter) {
        if (viewerState.selectedRegionFilter == "Усі") {
            allServers
        } else {
            allServers.filter { it.region == viewerState.selectedRegionFilter }
        }
    }
    val activeServer = filteredServers.firstOrNull { it.id == viewerState.activeServerId }
        ?: allServers.firstOrNull { it.id == viewerState.activeServerId }
        ?: filteredServers.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(KinoObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TorrServer",
                        style = MaterialTheme.typography.headlineMedium,
                        color = KinoTextPrimary
                    )
                    Text(
                        text = "Сервери Україна та Росія, локальний TorrServe (127.0.0.1:8090), magnet-посилання та онлайн-відтворення",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinoTextSecondary
                    )
                }
                Spacer(Modifier.width(12.dp))
                Button(
                    onClick = { onOpenAddServer("Україна") },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KinoGold,
                        contentColor = KinoObsidian
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("add_torrserver_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Сервер", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Region filter chips
        item {
            val regionOptions = listOf("Усі", "Україна", "Росія", "Локальний", "Інший")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                regionOptions.forEach { region ->
                    FilterChip(
                        selected = viewerState.selectedRegionFilter == region,
                        onClick = { onSelectRegionFilter(region) },
                        label = { Text(region) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KinoGold,
                            selectedLabelColor = KinoObsidian
                        ),
                        modifier = Modifier.testTag("torr_region_chip_$region")
                    )
                }
            }
        }

        when (serversState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = KinoGold)
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = serversState.message,
                            color = KinoTextPrimary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            is UiState.Success -> {
                if (filteredServers.isEmpty()) {
                    item {
                        Surface(
                            color = KinoSurface,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, KinoOutline, RoundedCornerShape(20.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Dns,
                                    contentDescription = null,
                                    tint = KinoGold,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = if (allServers.isEmpty()) {
                                        "Немає підключених серверів TorrServer"
                                    } else {
                                        "У регіоні «${viewerState.selectedRegionFilter}» серверів ще немає"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KinoTextPrimary
                                )
                                Text(
                                    text = "Додайте свій TorrServer в Україні, Росії або запустіть локальний TorrServe прямо на цьому Android-пристрої.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KinoTextSecondary
                                )
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = onAddLocalPreset,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = KinoGold,
                                            contentColor = KinoObsidian
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("add_local_torrserver_button")
                                    ) {
                                        Text(
                                            text = "Додати локальний TorrServe (127.0.0.1:8090)",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        OutlinedButton(
                                            onClick = { onOpenAddServer("Україна") },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("+ Сервер Україна", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = { onOpenAddServer("Росія") },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("+ Сервер Росія", maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Server cards row
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(filteredServers, key = { it.id }) { server ->
                                val selected = activeServer?.id == server.id
                                ServerProfileCard(
                                    profile = server,
                                    selected = selected,
                                    onSelect = { onSelectServer(server) },
                                    onToggleFavorite = { onToggleFavorite(server) },
                                    onDelete = { onDeleteServer(server.id) }
                                )
                            }
                        }
                    }

                    // Active server controls + magnet form + torrents
                    if (activeServer != null) {
                        item {
                            ActiveServerStatusCard(
                                profile = activeServer,
                                viewerState = viewerState,
                                onCheckConnection = { onCheckConnection(activeServer) },
                                onRefreshTorrents = { onRefreshTorrents(activeServer) },
                                onLaunchLocalApp = {
                                    launchTorrServeAndroidApp(context, onShowMessage)
                                }
                            )
                        }

                        item {
                            AddMagnetCard(
                                magnetInput = magnetInput,
                                onMagnetChange = { magnetInput = it },
                                titleInput = torrentTitleInput,
                                onTitleChange = { torrentTitleInput = it },
                                isAdding = viewerState.isAddingTorrent,
                                onSubmit = {
                                    onAddMagnet(activeServer, magnetInput.trim(), torrentTitleInput.trim())
                                    magnetInput = ""
                                    torrentTitleInput = ""
                                }
                            )
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Торренти на сервері (${viewerState.torrents.size})",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = KinoTextPrimary
                                )
                                if (viewerState.isLoadingTorrents) {
                                    CircularProgressIndicator(
                                        color = KinoGold,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        viewerState.errorMessage?.let { errMsg ->
                            item {
                                Surface(
                                    color = KinoLiveRed.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = errMsg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KinoTextPrimary,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        }

                        if (!viewerState.isLoadingTorrents && viewerState.torrents.isEmpty()) {
                            item {
                                Surface(
                                    color = KinoSurface,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, KinoOutline, RoundedCornerShape(16.dp))
                                ) {
                                    Text(
                                        text = "На цьому сервері ще немає доданих торрентів. Вставте magnet-посилання вище або відкрийте сайт у вкладці «Сайти».",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = KinoTextSecondary,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(viewerState.torrents, key = { it.hash }) { torrent ->
                                val expanded = viewerState.expandedHash == torrent.hash
                                TorrentItemCard(
                                    profile = activeServer,
                                    torrent = torrent,
                                    expanded = expanded,
                                    onToggleExpand = { onToggleTorrentExpanded(activeServer, torrent.hash) },
                                    onRefresh = { onRefreshTorrent(activeServer, torrent.hash) },
                                    onRemove = { onRemoveTorrent(activeServer, torrent.hash) },
                                    onPlayPlaylist = {
                                        val playlistUrl = TorrServerClient.buildPlaylistUrl(activeServer, torrent.hash)
                                        onPlayRequest(
                                            PlaybackRequest(
                                                title = torrent.title,
                                                streamUrl = playlistUrl,
                                                isLive = false,
                                                mediaType = "TORRSERVER",
                                                subtitle = "TorrServer M3U • ${activeServer.name}",
                                                httpHeaders = TorrServerClient.buildAuthHeader(activeServer)
                                            ),
                                            PlayerPreference.EXTERNAL
                                        )
                                    },
                                    onPlayFile = { file, forceMode ->
                                        val streamUrl = TorrServerClient.buildStreamUrl(
                                            profile = activeServer,
                                            hash = torrent.hash,
                                            fileId = file.id,
                                            filePath = file.path
                                        )
                                        val fileTitle = file.path.substringAfterLast('/').ifBlank { torrent.title }
                                        onPlayRequest(
                                            PlaybackRequest(
                                                title = fileTitle,
                                                streamUrl = streamUrl,
                                                isLive = false,
                                                mediaType = "TORRSERVER",
                                                subtitle = "${activeServer.name} (${activeServer.region})",
                                                httpHeaders = TorrServerClient.buildAuthHeader(activeServer)
                                            ),
                                            forceMode
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServerProfileCard(
    profile: TorrServerProfile,
    selected: Boolean,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit
) {
    val regionTag = when (profile.region) {
        "Україна" -> "UA"
        "Росія" -> "RU"
        "Локальний" -> "LOCAL"
        else -> "SRV"
    }
    val regionColor = when (profile.region) {
        "Україна" -> KinoGold
        "Росія" -> KinoAzure
        "Локальний" -> KinoEmerald
        else -> KinoTextSecondary
    }

    Surface(
        color = if (selected) KinoSurfaceElevated else KinoSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .width(245.dp)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) KinoGold else KinoOutline,
                shape = RoundedCornerShape(18.dp)
            )
            .clip(RoundedCornerShape(18.dp))
            .clickable { onSelect() }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = regionColor.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "$regionTag • ${profile.region}",
                        style = MaterialTheme.typography.labelSmall,
                        color = regionColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Row {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (profile.favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = "Обраний сервер",
                            tint = if (profile.favorite) KinoGold else KinoTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Видалити сервер",
                            tint = KinoTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Text(
                text = profile.name,
                style = MaterialTheme.typography.titleMedium,
                color = KinoTextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = profile.baseUrl,
                style = MaterialTheme.typography.bodySmall,
                color = KinoAzure,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ActiveServerStatusCard(
    profile: TorrServerProfile,
    viewerState: TorrServerViewerState,
    onCheckConnection: () -> Unit,
    onRefreshTorrents: () -> Unit,
    onLaunchLocalApp: () -> Unit
) {
    val isLocal = profile.baseUrl.contains("127.0.0.1") || profile.baseUrl.contains("localhost", ignoreCase = true)

    Surface(
        color = KinoSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, KinoOutline, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val statusColor = when (viewerState.isConnectionOnline) {
                    true -> KinoEmerald
                    false -> KinoLiveRed
                    null -> KinoTextSecondary
                }
                Icon(
                    imageVector = if (viewerState.isConnectionOnline == false) {
                        Icons.Rounded.ErrorOutline
                    } else {
                        Icons.Rounded.CheckCircle
                    },
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${profile.name} (${profile.region})",
                        style = MaterialTheme.typography.titleMedium,
                        color = KinoTextPrimary
                    )
                    Text(
                        text = viewerState.connectionStatus ?: "Перевірка статусу...",
                        style = MaterialTheme.typography.bodySmall,
                        color = statusColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onCheckConnection,
                    enabled = !viewerState.isCheckingConnection,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Пінг /echo", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onRefreshTorrents,
                    enabled = !viewerState.isLoadingTorrents,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Оновити список", maxLines = 1)
                }
            }

            if (isLocal) {
                OutlinedButton(
                    onClick = onLaunchLocalApp,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, tint = KinoGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Запустити додаток TorrServe на пристрої", color = KinoGold)
                }
            }
        }
    }
}

@Composable
private fun AddMagnetCard(
    magnetInput: String,
    onMagnetChange: (String) -> Unit,
    titleInput: String,
    onTitleChange: (String) -> Unit,
    isAdding: Boolean,
    onSubmit: () -> Unit
) {
    Surface(
        color = KinoSurfaceElevated,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, KinoOutline, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Link, contentDescription = null, tint = KinoGold)
                Text(
                    text = "Додати magnet або .torrent",
                    style = MaterialTheme.typography.titleMedium,
                    color = KinoTextPrimary
                )
            }
            OutlinedTextField(
                value = magnetInput,
                onValueChange = onMagnetChange,
                label = { Text("Magnet-посилання або URL .torrent") },
                placeholder = { Text("magnet:?xt=urn:btih:...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("torr_magnet_input")
            )
            OutlinedTextField(
                value = titleInput,
                onValueChange = onTitleChange,
                label = { Text("Назва фільму/серіалу (необов'язково)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = onSubmit,
                enabled = !isAdding && magnetInput.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KinoGold,
                    contentColor = KinoObsidian
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("torr_add_magnet_button")
            ) {
                if (isAdding) {
                    CircularProgressIndicator(
                        color = KinoObsidian,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Надсилання...", fontWeight = FontWeight.Bold)
                } else {
                    Text("Додати на сервер", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TorrentItemCard(
    profile: TorrServerProfile,
    torrent: TorrServerTorrent,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onRefresh: () -> Unit,
    onRemove: () -> Unit,
    onPlayPlaylist: () -> Unit,
    onPlayFile: (TorrServerFile, PlayerPreference?) -> Unit
) {
    Surface(
        color = KinoSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, KinoOutline, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onToggleExpand() }
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = torrent.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = KinoTextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Розмір: ${TorrServerClient.formatBytes(torrent.totalSizeBytes)} • Файлів: ${torrent.files.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinoTextSecondary
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Оновити файли",
                        tint = KinoAzure
                    )
                }
                IconButton(onClick = onPlayPlaylist) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                        contentDescription = "Відкрити M3U у зовнішньому плеєрі",
                        tint = KinoGold
                    )
                }
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Видалити торрент",
                        tint = KinoTextMuted
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Згорнути" else "Розгорнути",
                    tint = KinoTextPrimary
                )
            }

            if (expanded) {
                if (torrent.files.isEmpty()) {
                    Text(
                        text = "Список файлів ще не отримано. Натисніть кнопку оновлення (іконка зі стрілкою) через кілька секунд.",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinoTextSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        torrent.files.forEach { file ->
                            val isVideo = TorrServerClient.isVideoFile(file.path)
                            Surface(
                                color = KinoSurfaceElevated,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (isVideo) {
                                            Icon(
                                                imageVector = Icons.Rounded.Movie,
                                                contentDescription = null,
                                                tint = KinoGold,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            text = file.path.substringAfterLast('/'),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = KinoTextPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = TorrServerClient.formatBytes(file.lengthBytes),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KinoTextSecondary
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Button(
                                            onClick = { onPlayFile(file, PlayerPreference.BUILTIN) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = KinoGold,
                                                contentColor = KinoObsidian
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Вбудований", maxLines = 1, fontWeight = FontWeight.SemiBold)
                                        }
                                        OutlinedButton(
                                            onClick = { onPlayFile(file, PlayerPreference.EXTERNAL) },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Зовнішній", maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun launchTorrServeAndroidApp(context: Context, onShowMessage: (String) -> Unit) {
    val packages = listOf("ru.yourok.torrserve", "ru.yourok.torrserve.df")
    val launchIntent = packages.firstNotNullOfOrNull { pkg ->
        context.packageManager.getLaunchIntentForPackage(pkg)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    if (launchIntent != null) {
        context.startActivity(launchIntent)
    } else {
        onShowMessage("Додаток TorrServe не встановлено на пристрої. Запустіть сервер вручну або вкажіть віддалений сервер.")
    }
}
