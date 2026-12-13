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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.R
import com.example.data.firebase.CinemaRepository
import com.example.data.model.PlaybackRequest
import com.example.data.model.PlayerPreference
import com.example.data.model.SavedMedia
import com.example.data.model.WatchHistoryEntry
import com.example.ui.UiState
import com.example.ui.theme.KinoAzure
import com.example.ui.theme.KinoGold
import com.example.ui.theme.KinoObsidian
import com.example.ui.theme.KinoOutline
import com.example.ui.theme.KinoSurface
import com.example.ui.theme.KinoSurfaceElevated
import com.example.ui.theme.KinoTextMuted
import com.example.ui.theme.KinoTextPrimary
import com.example.ui.theme.KinoTextSecondary

@Composable
fun CinemaHomeScreen(
    savedMediaState: UiState<List<SavedMedia>>,
    historyState: UiState<List<WatchHistoryEntry>>,
    onPlayRequest: (PlaybackRequest, PlayerPreference?) -> Unit,
    onOpenAddMedia: () -> Unit,
    onNavigateToSites: () -> Unit,
    onAddDemoStream: () -> Unit,
    onToggleFavorite: (SavedMedia) -> Unit,
    onDeleteMedia: (String) -> Unit
) {
    var quickUrl by remember { mutableStateOf("") }
    var quickUrlError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(KinoObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = KinoSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KinoOutline, RoundedCornerShape(24.dp))
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_cinema_hero_1797201647738),
                        contentDescription = "Головний банер кінотеатру",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        KinoObsidian.copy(alpha = 0.25f),
                                        KinoObsidian.copy(alpha = 0.90f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                            .align(Alignment.BottomStart),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "КІНОХВИЛЯ",
                            style = MaterialTheme.typography.labelSmall,
                            color = KinoGold,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Онлайн-кінотеатр без обмежень",
                            style = MaterialTheme.typography.headlineSmall,
                            color = KinoTextPrimary
                        )
                        Text(
                            text = "Додавайте власні сайти, фільми та IPTV канали — дивіться у вбудованому ExoPlayer або зовнішньому плеєрі.",
                            style = MaterialTheme.typography.bodySmall,
                            color = KinoTextSecondary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Button(
                                onClick = onOpenAddMedia,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = KinoGold,
                                    contentColor = KinoObsidian
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("home_add_media_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Додати фільм", fontWeight = FontWeight.Bold)
                            }
                            FilledTonalButton(
                                onClick = onNavigateToSites,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("home_open_sites_button")
                            ) {
                                Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Сайти")
                            }
                        }
                    }
                }
            }
        }

        // Quick direct stream launch bar
        item {
            Surface(
                color = KinoSurface,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KinoOutline, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = KinoAzure)
                        Text(
                            text = "Швидкий запуск за посиланням",
                            style = MaterialTheme.typography.titleMedium,
                            color = KinoTextPrimary
                        )
                    }
                    OutlinedTextField(
                        value = quickUrl,
                        onValueChange = {
                            quickUrl = it
                            quickUrlError = null
                        },
                        placeholder = { Text("Вставте .mp4, .m3u8, .mpd або прямий потік") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_stream_url_input")
                    )
                    quickUrlError?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = {
                                val normalized = CinemaRepository.normalizeHttpUrl(quickUrl)
                                if (!CinemaRepository.isValidHttpUrl(normalized)) {
                                    quickUrlError = "Введіть коректне посилання http:// або https://"
                                } else {
                                    onPlayRequest(
                                        PlaybackRequest(
                                            title = "Пряме посилання",
                                            streamUrl = normalized,
                                            isLive = normalized.contains(".m3u8"),
                                            mediaType = "MOVIE"
                                        ),
                                        PlayerPreference.BUILTIN
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KinoGold,
                                contentColor = KinoObsidian
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_play_builtin_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Вбудований", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val normalized = CinemaRepository.normalizeHttpUrl(quickUrl)
                                if (!CinemaRepository.isValidHttpUrl(normalized)) {
                                    quickUrlError = "Введіть коректне посилання http:// або https://"
                                } else {
                                    onPlayRequest(
                                        PlaybackRequest(
                                            title = "Пряме посилання",
                                            streamUrl = normalized,
                                            isLive = false,
                                            mediaType = "MOVIE"
                                        ),
                                        PlayerPreference.EXTERNAL
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_play_external_button")
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Зовнішній", maxLines = 1)
                        }
                    }
                }
            }
        }

        // Watch History strip
        if (historyState is UiState.Success && historyState.data.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = KinoGold)
                        Text(
                            text = "Нещодавно дивилися",
                            style = MaterialTheme.typography.titleLarge,
                            color = KinoTextPrimary
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(historyState.data.take(10), key = { it.id }) { entry ->
                            Surface(
                                color = KinoSurfaceElevated,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .width(210.dp)
                                    .border(1.dp, KinoOutline, RoundedCornerShape(16.dp))
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        onPlayRequest(
                                            PlaybackRequest(
                                                title = entry.title,
                                                streamUrl = entry.streamUrl,
                                                isLive = entry.mediaType == "IPTV",
                                                mediaType = entry.mediaType
                                            ),
                                            null
                                        )
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (entry.mediaType == "IPTV") "IPTV КАНАЛ" else "ФІЛЬМ / ВІДЕО",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (entry.mediaType == "IPTV") KinoAzure else KinoGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = KinoTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (entry.playerMode == "EXTERNAL") "Зовнішній плеєр" else "Вбудований плеєр",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = KinoTextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Saved Media Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Збережені фільми і потоки",
                    style = MaterialTheme.typography.titleLarge,
                    color = KinoTextPrimary
                )
                IconButton(onClick = onOpenAddMedia) {
                    Icon(Icons.Rounded.Add, contentDescription = "Додати фільм", tint = KinoGold)
                }
            }
        }

        when (savedMediaState) {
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
                            text = savedMediaState.message,
                            color = KinoTextPrimary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                if (savedMediaState.data.isEmpty()) {
                    item {
                        Surface(
                            color = KinoSurface,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, KinoOutline, RoundedCornerShape(20.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Movie,
                                    contentDescription = null,
                                    tint = KinoGold,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = "Ваша кінотека порожня",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KinoTextPrimary
                                )
                                Text(
                                    text = "Додавайте прямі посилання на фільми або зберігайте потоки під час перегляду ваших сайтів.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KinoTextSecondary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(
                                        onClick = onOpenAddMedia,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = KinoGold,
                                            contentColor = KinoObsidian
                                        )
                                    ) {
                                        Text("Додати посилання")
                                    }
                                    OutlinedButton(onClick = onAddDemoStream) {
                                        Text("Тест 4K HLS")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(savedMediaState.data, key = { it.id }) { media ->
                        SavedMediaCard(
                            media = media,
                            onPlayBuiltin = {
                                onPlayRequest(
                                    PlaybackRequest(
                                        title = media.title,
                                        streamUrl = media.streamUrl,
                                        isLive = media.streamUrl.contains(".m3u8"),
                                        mediaType = "MOVIE",
                                        subtitle = media.sourceSite
                                    ),
                                    PlayerPreference.BUILTIN
                                )
                            },
                            onPlayExternal = {
                                onPlayRequest(
                                    PlaybackRequest(
                                        title = media.title,
                                        streamUrl = media.streamUrl,
                                        isLive = false,
                                        mediaType = "MOVIE",
                                        subtitle = media.sourceSite
                                    ),
                                    PlayerPreference.EXTERNAL
                                )
                            },
                            onToggleFavorite = { onToggleFavorite(media) },
                            onDelete = { onDeleteMedia(media.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedMediaCard(
    media: SavedMedia,
    onPlayBuiltin: () -> Unit,
    onPlayExternal: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit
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
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = KinoAzure.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = media.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = KinoAzure,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        if (media.sourceSite.isNotBlank()) {
                            Text(
                                text = media.sourceSite,
                                style = MaterialTheme.typography.labelSmall,
                                color = KinoTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = media.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = KinoTextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = media.streamUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = KinoTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (media.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Обране",
                            tint = if (media.favorite) KinoGold else KinoTextSecondary
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Видалити",
                            tint = KinoTextMuted
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onPlayBuiltin,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KinoGold,
                        contentColor = KinoObsidian
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Вбудований", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onPlayExternal,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Зовнішній")
                }
            }
        }
    }
}
