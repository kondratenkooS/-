package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.PlaybackRequest
import com.example.data.model.PlayerPreference
import com.example.data.model.WatchHistoryEntry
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
import com.google.firebase.auth.FirebaseUser

@Composable
fun ProfileScreen(
    user: FirebaseUser,
    playerPreference: PlayerPreference,
    historyState: UiState<List<WatchHistoryEntry>>,
    onSelectPlayerPreference: (PlayerPreference) -> Unit,
    onPlayHistoryEntry: (PlaybackRequest) -> Unit,
    onDeleteHistoryEntry: (String) -> Unit,
    onSignOut: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(KinoObsidian),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                color = KinoSurface,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KinoOutline, RoundedCornerShape(22.dp))
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(KinoSurfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        val initials = (user.displayName ?: user.email ?: "U").take(1).uppercase()
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.headlineSmall,
                            color = KinoGold
                        )
                        user.photoUrl?.let { uri ->
                            AsyncImage(
                                model = uri,
                                contentDescription = "Аватар профілю",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = user.displayName ?: "Глядач КіноХвилі",
                            style = MaterialTheme.typography.titleLarge,
                            color = KinoTextPrimary
                        )
                        Text(
                            text = user.email.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = KinoTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = KinoGold)
                    Text(
                        text = "Плеєр за замовчуванням",
                        style = MaterialTheme.typography.titleLarge,
                        color = KinoTextPrimary
                    )
                }

                PlayerPreference.entries.forEach { pref ->
                    val selected = playerPreference == pref
                    Surface(
                        color = if (selected) KinoSurfaceElevated else KinoSurface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (selected) KinoGold else KinoOutline,
                                RoundedCornerShape(16.dp)
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectPlayerPreference(pref) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { onSelectPlayerPreference(pref) },
                                colors = RadioButtonDefaults.colors(selectedColor = KinoGold)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pref.titleUk,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = KinoTextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = pref.subtitleUk,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KinoTextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (historyState is UiState.Success && historyState.data.isNotEmpty()) {
            item {
                Text(
                    text = "Історія переглядів",
                    style = MaterialTheme.typography.titleLarge,
                    color = KinoTextPrimary
                )
            }
            items(historyState.data.take(15), key = { it.id }) { entry ->
                Surface(
                    color = KinoSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, KinoOutline, RoundedCornerShape(14.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = KinoTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${if (entry.mediaType == "IPTV") "IPTV" else "Фільм"} • ${if (entry.playerMode == "EXTERNAL") "Зовнішній" else "Вбудований"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = KinoAzure
                            )
                        }
                        IconButton(
                            onClick = {
                                onPlayHistoryEntry(
                                    PlaybackRequest(
                                        title = entry.title,
                                        streamUrl = entry.streamUrl,
                                        isLive = entry.mediaType == "IPTV",
                                        mediaType = entry.mediaType
                                    )
                                )
                            }
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Відтворити", tint = KinoGold)
                        }
                        IconButton(onClick = { onDeleteHistoryEntry(entry.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Видалити", tint = KinoTextMuted)
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = KinoLiveRed),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Вийти з Google-акаунту", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
