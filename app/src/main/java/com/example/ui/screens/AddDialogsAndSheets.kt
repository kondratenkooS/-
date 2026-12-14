package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.firebase.CinemaRepository
import com.example.data.model.PlaybackRequest
import com.example.ui.theme.KinoAzure
import com.example.ui.theme.KinoGold
import com.example.ui.theme.KinoMidnight
import com.example.ui.theme.KinoObsidian
import com.example.ui.theme.KinoOutline
import com.example.ui.theme.KinoSurface
import com.example.ui.theme.KinoSurfaceElevated
import com.example.ui.theme.KinoTextPrimary
import com.example.ui.theme.KinoTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerChoiceBottomSheet(
    request: PlaybackRequest,
    onDismiss: () -> Unit,
    onSelectBuiltin: (PlaybackRequest) -> Unit,
    onSelectExternal: (PlaybackRequest) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = KinoMidnight
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Оберіть плеєр",
                style = MaterialTheme.typography.headlineSmall,
                color = KinoTextPrimary
            )
            Text(
                text = request.title,
                style = MaterialTheme.typography.titleMedium,
                color = KinoGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = request.streamUrl,
                style = MaterialTheme.typography.bodySmall,
                color = KinoTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Surface(
                color = KinoSurface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KinoGold.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelectBuiltin(request) }
                    .testTag("choice_builtin_player")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(KinoGold),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = KinoObsidian,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Вбудований плеєр (ExoPlayer)",
                            style = MaterialTheme.typography.titleMedium,
                            color = KinoTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "HLS, DASH, MP4, IPTV, повноекранний режим і швидка перемотка",
                            style = MaterialTheme.typography.bodySmall,
                            color = KinoTextSecondary
                        )
                    }
                }
            }

            Surface(
                color = KinoSurface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KinoAzure.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelectExternal(request) }
                    .testTag("choice_external_player")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(KinoAzure.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = KinoAzure,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Зовнішній плеєр",
                            style = MaterialTheme.typography.titleMedium,
                            color = KinoTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Відкрити у VLC, MX Player, Nova або іншому додатку пристрою",
                            style = MaterialTheme.typography.bodySmall,
                            color = KinoTextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddMovieSiteDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, url: String, category: String, notes: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("https://") }
    var selectedCategory by remember { mutableStateOf("Фільми") }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val categories = listOf("Фільми", "Серіали", "Українське кіно", "Аніме", "Документальне", "Спорт")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KinoMidnight,
        title = {
            Text(
                text = "Додати сайт з фільмами",
                style = MaterialTheme.typography.headlineSmall,
                color = KinoTextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        validationError = null
                    },
                    label = { Text("Назва сайту") },
                    placeholder = { Text("Наприклад: Улюблений кінозал") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_site_name_input")
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        validationError = null
                    },
                    label = { Text("URL-посилання") },
                    placeholder = { Text("https://example.com") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_site_url_input")
                )
                Text(
                    text = "Категорія",
                    style = MaterialTheme.typography.labelMedium,
                    color = KinoTextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KinoGold,
                                selectedLabelColor = KinoObsidian
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(200) },
                    label = { Text("Нотатка (необов'язково)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                validationError?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val normalized = CinemaRepository.normalizeHttpUrl(url)
                    when {
                        name.isBlank() -> validationError = "Введіть назву сайту"
                        !CinemaRepository.isValidHttpUrl(normalized) ->
                            validationError = "Введіть коректну адресу (https://...)"
                        else -> {
                            onConfirm(name.trim(), normalized, selectedCategory, notes.trim())
                            onDismiss()
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = KinoGold,
                    contentColor = KinoObsidian
                ),
                modifier = Modifier.testTag("dialog_site_save_button")
            ) {
                Text("Зберегти", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Скасувати", color = KinoTextSecondary)
            }
        }
    )
}

@Composable
fun AddSavedMediaDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, streamUrl: String, sourceSite: String, category: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var streamUrl by remember { mutableStateOf("") }
    var sourceSite by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Фільм") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val categories = listOf("Фільм", "Серіал", "Мультфільм", "Трансляція", "Інше")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KinoMidnight,
        title = {
            Text(
                text = "Додати відеопотік",
                style = MaterialTheme.typography.headlineSmall,
                color = KinoTextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        validationError = null
                    },
                    label = { Text("Назва фільму або відео") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_media_title_input")
                )
                OutlinedTextField(
                    value = streamUrl,
                    onValueChange = {
                        streamUrl = it
                        validationError = null
                    },
                    label = { Text("Посилання на відео (.mp4, .m3u8, .mpd)") },
                    placeholder = { Text("https://.../video.m3u8") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_media_url_input")
                )
                OutlinedTextField(
                    value = sourceSite,
                    onValueChange = { sourceSite = it.take(120) },
                    label = { Text("Джерело (необов'язково)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KinoGold,
                                selectedLabelColor = KinoObsidian
                            )
                        )
                    }
                }
                validationError?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val normalized = CinemaRepository.normalizeHttpUrl(streamUrl)
                    when {
                        title.isBlank() -> validationError = "Введіть назву"
                        !CinemaRepository.isValidHttpUrl(normalized) ->
                            validationError = "Посилання має починатися з http:// або https://"
                        else -> {
                            onConfirm(title.trim(), normalized, sourceSite.trim(), selectedCategory)
                            onDismiss()
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = KinoGold,
                    contentColor = KinoObsidian
                ),
                modifier = Modifier.testTag("dialog_media_save_button")
            ) {
                Text("Додати", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Скасувати", color = KinoTextSecondary)
            }
        }
    )
}

@Composable
fun AddPlaylistDialog(
    onDismiss: () -> Unit,
    onAddByUrl: (name: String, url: String) -> Unit,
    onAddInline: (name: String, rawM3u: String) -> Unit
) {
    val context = LocalContext.current
    var tabIndex by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var inlineText by remember { mutableStateOf("") }
    var selectedFileName by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                    it.readText()
                }.orEmpty()
                if (content.isNotBlank()) {
                    inlineText = content
                    selectedFileName = uri.lastPathSegment ?: "playlist.m3u"
                    if (name.isBlank()) {
                        name = selectedFileName?.substringBeforeLast('.') ?: "Локальний IPTV"
                    }
                    validationError = null
                } else {
                    validationError = "Обраний файл порожній"
                }
            } catch (e: Exception) {
                validationError = "Не вдалося прочитати файл: ${e.localizedMessage}"
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KinoMidnight,
        title = {
            Text(
                text = "Додати IPTV плейлист",
                style = MaterialTheme.typography.headlineSmall,
                color = KinoTextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TabRow(
                    selectedTabIndex = tabIndex,
                    containerColor = KinoSurfaceElevated,
                    contentColor = KinoGold
                ) {
                    Tab(
                        selected = tabIndex == 0,
                        onClick = { tabIndex = 0; validationError = null },
                        text = { Text("URL-посилання", maxLines = 1) }
                    )
                    Tab(
                        selected = tabIndex == 1,
                        onClick = { tabIndex = 1; validationError = null },
                        text = { Text("Файл / Текст", maxLines = 1) }
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        validationError = null
                    },
                    label = { Text("Назва плейлиста") },
                    placeholder = { Text("Наприклад: Українські канали") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_playlist_name_input")
                )

                if (tabIndex == 0) {
                    OutlinedTextField(
                        value = url,
                        onValueChange = {
                            url = it
                            validationError = null
                        },
                        label = { Text("URL M3U або M3U8 плейлиста") },
                        placeholder = { Text("https://.../playlist.m3u8") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_playlist_url_input")
                    )
                } else {
                    OutlinedButton(
                        onClick = { filePicker.launch(arrayOf("*/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = null, tint = KinoGold)
                        Spacer(Modifier.width(8.dp))
                        Text(selectedFileName ?: "Обрати файл .m3u / .m3u8 з пристрою")
                    }
                    OutlinedTextField(
                        value = inlineText,
                        onValueChange = {
                            inlineText = it
                            validationError = null
                        },
                        label = { Text("Або вставте вміст #EXTM3U") },
                        minLines = 4,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                validationError?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim().ifBlank { "IPTV Плейлист" }
                    if (tabIndex == 0) {
                        val normalized = CinemaRepository.normalizeHttpUrl(url)
                        if (!CinemaRepository.isValidHttpUrl(normalized)) {
                            validationError = "Вкажіть коректне URL-посилання"
                        } else {
                            onAddByUrl(cleanName, normalized)
                            onDismiss()
                        }
                    } else {
                        if (inlineText.isBlank()) {
                            validationError = "Оберіть файл або вставте текст плейлиста"
                        } else {
                            onAddInline(cleanName, inlineText)
                            onDismiss()
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = KinoGold,
                    contentColor = KinoObsidian
                ),
                modifier = Modifier.testTag("dialog_playlist_save_button")
            ) {
                Text("Завантажити", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Скасувати", color = KinoTextSecondary)
            }
        }
    )
}

@Composable
fun AddTorrServerDialog(
    initialRegion: String = "Україна",
    onDismiss: () -> Unit,
    onConfirm: (name: String, baseUrl: String, region: String, username: String, password: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var baseUrl by remember { mutableStateOf("http://") }
    var selectedRegion by remember(initialRegion) { mutableStateOf(initialRegion) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showAuthFields by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val regions = listOf("Україна", "Росія", "Локальний", "Інший")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KinoMidnight,
        title = {
            Text(
                text = "Додати TorrServer",
                style = MaterialTheme.typography.headlineSmall,
                color = KinoTextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        name = "Локальний TorrServe"
                        baseUrl = "http://127.0.0.1:8090"
                        selectedRegion = "Локальний"
                        validationError = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Заповнити локальний (127.0.0.1:8090)", color = KinoAzure)
                }

                Text(
                    text = "Регіон сервера",
                    style = MaterialTheme.typography.labelMedium,
                    color = KinoTextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    regions.forEach { region ->
                        FilterChip(
                            selected = selectedRegion == region,
                            onClick = { selectedRegion = region },
                            label = { Text(region) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KinoGold,
                                selectedLabelColor = KinoObsidian
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        validationError = null
                    },
                    label = { Text("Назва сервера") },
                    placeholder = { Text("Наприклад: Мій TorrServer ($selectedRegion)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_torr_name_input")
                )

                OutlinedTextField(
                    value = baseUrl,
                    onValueChange = {
                        baseUrl = it
                        validationError = null
                    },
                    label = { Text("Адреса (IP або домен з портом)") },
                    placeholder = { Text("http://192.168.1.100:8090") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_torr_url_input")
                )

                TextButton(
                    onClick = { showAuthFields = !showAuthFields },
                    modifier = Modifier.align(Alignment.Start)
                ) {
                    Text(
                        text = if (showAuthFields) "Сховати логін і пароль" else "+ Додати логін і пароль (Basic Auth)",
                        color = KinoGold
                    )
                }

                if (showAuthFields) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it.take(80) },
                        label = { Text("Логін (необов'язково)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it.take(120) },
                        label = { Text("Пароль (необов'язково)") },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                validationError?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val normalized = CinemaRepository.normalizeServerUrl(baseUrl)
                    val resolvedName = name.trim().ifBlank { "TorrServer ($selectedRegion)" }
                    if (!CinemaRepository.isValidHttpUrl(normalized)) {
                        validationError = "Вкажіть коректну адресу сервера (http://ip:8090)"
                    } else {
                        onConfirm(resolvedName, normalized, selectedRegion, username.trim(), password)
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = KinoGold,
                    contentColor = KinoObsidian
                ),
                modifier = Modifier.testTag("dialog_torr_save_button")
            ) {
                Text("Зберегти", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Скасувати", color = KinoTextSecondary)
            }
        }
    )
}

