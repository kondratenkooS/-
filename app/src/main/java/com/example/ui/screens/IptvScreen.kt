package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.FavoriteChannel
import com.example.data.model.IptvChannel
import com.example.data.model.IptvPlaylist
import com.example.data.model.PlaybackRequest
import com.example.data.model.PlayerPreference
import com.example.ui.IptvViewerState
import com.example.ui.UiState
import com.example.ui.theme.KinoAzure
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
fun IptvScreen(
    playlistsState: UiState<List<IptvPlaylist>>,
    favoritesState: UiState<List<FavoriteChannel>>,
    viewerState: IptvViewerState,
    onOpenAddPlaylist: () -> Unit,
    onAddOpenUaPlaylist: () -> Unit,
    onSelectPlaylist: (IptvPlaylist) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectGroup: (String) -> Unit,
    onToggleFavoriteChannel: (IptvChannel, List<FavoriteChannel>) -> Unit,
    onPlayRequest: (PlaybackRequest, PlayerPreference?) -> Unit
) {
    val favoriteList = (favoritesState as? UiState.Success)?.data.orEmpty()
    val favoriteUrls = remember(favoriteList) { favoriteList.map { it.streamUrl }.toSet() }

    val groups = remember(viewerState.channels) {
        val unique = viewerState.channels.map { it.groupTitle }.distinct().sorted()
        listOf("Усі") + unique
    }

    val filteredChannels = remember(viewerState.channels, viewerState.searchQuery, viewerState.selectedGroup) {
        viewerState.channels.filter { ch ->
            val matchesGroup = viewerState.selectedGroup == "Усі" || ch.groupTitle == viewerState.selectedGroup
            val q = viewerState.searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                ch.name.contains(q, ignoreCase = true) ||
                ch.groupTitle.contains(q, ignoreCase = true)
            matchesGroup && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(KinoObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // IPTV Header Banner
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = KinoSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KinoOutline, RoundedCornerShape(22.dp))
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_iptv_banner_1797201647998),
                        contentDescription = "IPTV телебачення",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(144.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(144.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        KinoObsidian.copy(alpha = 0.92f),
                                        KinoObsidian.copy(alpha = 0.55f)
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                            .align(Alignment.Center),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = KinoLiveRed,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "IPTV",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KinoTextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "M3U / M3U8 Плеєр",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = KinoAzure
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = viewerState.activePlaylistName.ifBlank { "Ваші телеканали" },
                                style = MaterialTheme.typography.headlineSmall,
                                color = KinoTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (viewerState.channels.isNotEmpty()) {
                                    "${viewerState.channels.size} каналів доступно"
                                } else {
                                    "Завантажте M3U посилання або локальний файл"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = KinoTextSecondary
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Button(
                            onClick = onOpenAddPlaylist,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KinoGold,
                                contentColor = KinoObsidian
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("add_playlist_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Плейлист", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Favorite channels quick access
        if (favoriteList.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Обрані канали",
                        style = MaterialTheme.typography.titleMedium,
                        color = KinoTextPrimary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(favoriteList, key = { it.id }) { fav ->
                            Surface(
                                color = KinoSurfaceElevated,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .width(164.dp)
                                    .border(1.dp, KinoGold.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        onPlayRequest(
                                            PlaybackRequest(
                                                title = fav.name,
                                                streamUrl = fav.streamUrl,
                                                isLive = true,
                                                mediaType = "IPTV",
                                                subtitle = fav.groupTitle
                                            ),
                                            null
                                        )
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ChannelLogoBadge(name = fav.name, logoUrl = fav.logoUrl, sizeDp = 36)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = fav.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = KinoTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = fav.groupTitle.ifBlank { "IPTV" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = KinoGold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Playlists Selector Row
        when (playlistsState) {
            is UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = KinoGold)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = playlistsState.message,
                            color = KinoTextPrimary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                val playlists = playlistsState.data
                if (playlists.isEmpty()) {
                    item {
                        Surface(
                            color = KinoSurface,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, KinoOutline, RoundedCornerShape(20.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LiveTv,
                                    contentDescription = null,
                                    tint = KinoGold,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = "Ще немає IPTV плейлистів",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = KinoTextPrimary
                                )
                                Text(
                                    text = "Додайте власне M3U/M3U8 посилання, оберіть локальний файл або завантажте відкритий список українських каналів.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KinoTextSecondary
                                )
                                Button(
                                    onClick = onAddOpenUaPlaylist,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = KinoGold,
                                        contentColor = KinoObsidian
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("add_open_ua_iptv_button")
                                ) {
                                    Text("Додати українське IPTV (Open)", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = onOpenAddPlaylist,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Власний M3U URL або файл")
                                }
                            }
                        }
                    }
                } else {
                    item {
                        val activePl = playlists.firstOrNull { it.id == viewerState.activePlaylistId }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Мої плейлисти",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KinoTextPrimary
                                )
                                if (activePl != null) {
                                    Row {
                                        IconButton(onClick = { onSelectPlaylist(activePl) }) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = "Оновити", tint = KinoAzure)
                                        }
                                        IconButton(onClick = { onDeletePlaylist(activePl.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Видалити плейлист", tint = KinoTextMuted)
                                        }
                                    }
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(playlists, key = { it.id }) { pl ->
                                    FilterChip(
                                        selected = pl.id == viewerState.activePlaylistId,
                                        onClick = { onSelectPlaylist(pl) },
                                        label = { Text("${pl.name} (${pl.channelCount})") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = KinoGold,
                                            selectedLabelColor = KinoObsidian
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Search and group filters when channels exist
        if (viewerState.isLoading) {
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
        } else if (viewerState.errorMessage != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = viewerState.errorMessage,
                        color = KinoTextPrimary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else if (viewerState.channels.isNotEmpty()) {
            item {
                OutlinedTextField(
                    value = viewerState.searchQuery,
                    onValueChange = onSearchChange,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (viewerState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Очистити")
                            }
                        }
                    },
                    placeholder = { Text("Пошук каналу…") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("iptv_search_input")
                )
            }

            if (groups.size > 2) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(groups) { group ->
                            FilterChip(
                                selected = viewerState.selectedGroup == group,
                                onClick = { onSelectGroup(group) },
                                label = { Text(group) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = KinoAzure,
                                    selectedLabelColor = KinoTextPrimary
                                )
                            )
                        }
                    }
                }
            }

            items(filteredChannels, key = { it.id }) { channel ->
                val isFav = favoriteUrls.contains(channel.streamUrl)
                val request = PlaybackRequest(
                    title = channel.name,
                    streamUrl = channel.streamUrl,
                    isLive = true,
                    mediaType = "IPTV",
                    userAgent = channel.userAgent,
                    subtitle = channel.groupTitle
                )
                Surface(
                    color = KinoSurface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, KinoOutline, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onPlayRequest(request, null) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ChannelLogoBadge(name = channel.name, logoUrl = channel.logoUrl, sizeDp = 46)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = channel.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = KinoTextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = channel.groupTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = KinoAzure,
                                maxLines = 1
                            )
                        }
                        IconButton(
                            onClick = { onToggleFavoriteChannel(channel, favoriteList) }
                        ) {
                            Icon(
                                imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "В обране",
                                tint = if (isFav) KinoGold else KinoTextSecondary
                            )
                        }
                        IconButton(
                            onClick = { onPlayRequest(request, PlayerPreference.BUILTIN) }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Вбудований плеєр",
                                tint = KinoGold
                            )
                        }
                        IconButton(
                            onClick = { onPlayRequest(request, PlayerPreference.EXTERNAL) }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = "Зовнішній плеєр",
                                tint = KinoAzure
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelLogoBadge(
    name: String,
    logoUrl: String,
    sizeDp: Int
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(KinoSurfaceElevated)
            .border(1.dp, KinoOutline, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name.trim().take(2).uppercase().ifBlank { "TV" },
            style = MaterialTheme.typography.labelLarge,
            color = KinoGold,
            fontWeight = FontWeight.Bold
        )
        if (logoUrl.isNotBlank()) {
            AsyncImage(
                model = logoUrl,
                contentDescription = name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            )
        }
    }
}
