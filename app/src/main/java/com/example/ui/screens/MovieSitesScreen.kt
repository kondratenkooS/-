package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MovieSite
import com.example.data.model.StarterCatalog
import com.example.data.model.StarterMoviePortal
import com.example.player.ExternalPlayerLauncher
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
fun MovieSitesScreen(
    sitesState: UiState<List<MovieSite>>,
    onOpenAddSite: () -> Unit,
    onAddStarterPortal: (StarterMoviePortal) -> Unit,
    onOpenSiteBrowser: (MovieSite) -> Unit,
    onToggleFavorite: (MovieSite) -> Unit,
    onDeleteSite: (String) -> Unit
) {
    val context = LocalContext.current
    val existingUrls = (sitesState as? UiState.Success)?.data?.map { it.url.lowercase() }?.toSet().orEmpty()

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
                        text = "Сайти з фільмами",
                        style = MaterialTheme.typography.headlineMedium,
                        color = KinoTextPrimary
                    )
                    Text(
                        text = "Додавайте власні сайти та відкривайте у вбудованому браузері з автопошуком відео",
                        style = MaterialTheme.typography.bodySmall,
                        color = KinoTextSecondary
                    )
                }
                Spacer(Modifier.width(12.dp))
                Button(
                    onClick = onOpenAddSite,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KinoGold,
                        contentColor = KinoObsidian
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("add_site_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Додати", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Ukrainian Starter Portals
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Популярні українські портали",
                    style = MaterialTheme.typography.titleMedium,
                    color = KinoTextPrimary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(StarterCatalog.ukrainianPortals) { portal ->
                        val isAdded = existingUrls.contains(portal.url.lowercase())
                        Surface(
                            color = KinoSurfaceElevated,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .width(220.dp)
                                .border(1.dp, KinoOutline, RoundedCornerShape(18.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = portal.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = KinoAzure,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = portal.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KinoTextPrimary
                                )
                                Text(
                                    text = portal.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KinoTextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                OutlinedButton(
                                    onClick = { if (!isAdded) onAddStarterPortal(portal) },
                                    enabled = !isAdded,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (isAdded) "Вже у списку" else "+ Додати до себе")
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Мої сайти",
                style = MaterialTheme.typography.titleLarge,
                color = KinoTextPrimary
            )
        }

        when (sitesState) {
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
                            text = sitesState.message,
                            color = KinoTextPrimary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                if (sitesState.data.isEmpty()) {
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
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = null,
                                    tint = KinoAzure,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = "Немає доданих сайтів",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KinoTextPrimary
                                )
                                Text(
                                    text = "Натисніть «Додати» вгорі, щоб зберегти улюблений сайт з фільмами, або додайте портал зі списку вище.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KinoTextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(sitesState.data, key = { it.id }) { site ->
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
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Surface(
                                            color = KinoGold.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = site.category,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = KinoGold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = site.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = KinoTextPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = site.url,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = KinoAzure,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (site.notes.isNotBlank()) {
                                            Text(
                                                text = site.notes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = KinoTextSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onToggleFavorite(site) }) {
                                        Icon(
                                            imageVector = if (site.favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                            contentDescription = "Закріпити сайт",
                                            tint = if (site.favorite) KinoGold else KinoTextSecondary
                                        )
                                    }
                                    IconButton(onClick = { onDeleteSite(site.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Видалити сайт",
                                            tint = KinoTextMuted
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = { onOpenSiteBrowser(site) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = KinoGold,
                                            contentColor = KinoObsidian
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.PlayCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Відкрити в додатку", maxLines = 1, fontWeight = FontWeight.SemiBold)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            ExternalPlayerLauncher.openWebsiteInExternalBrowser(context, site.url)
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = "У браузері", modifier = Modifier.size(18.dp))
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
