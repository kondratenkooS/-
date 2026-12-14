package com.example.ui.browser

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.MovieSite
import com.example.data.model.PlaybackRequest
import com.example.player.ExternalPlayerLauncher
import com.example.ui.theme.KinoAzure
import com.example.ui.theme.KinoGold
import com.example.ui.theme.KinoMidnight
import com.example.ui.theme.KinoObsidian
import com.example.ui.theme.KinoOutline
import com.example.ui.theme.KinoSurface
import com.example.ui.theme.KinoTextPrimary
import com.example.ui.theme.KinoTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SiteBrowserScreen(
    site: MovieSite,
    onClose: () -> Unit,
    onPlayBuiltin: (PlaybackRequest) -> Unit,
    onPlayExternal: (PlaybackRequest) -> Unit,
    onSaveStream: (title: String, streamUrl: String, sourceSite: String) -> Unit,
    onSendMagnetToTorrServer: (String) -> Unit
) {
    val context = LocalContext.current
    var currentUrl by remember { mutableStateOf(site.url) }
    var pageTitle by remember { mutableStateOf(site.name) }
    var progress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var canGoBack by remember { mutableStateOf(false) }
    var showStreamsSheet by remember { mutableStateOf(false) }
    val detectedStreams = remember { mutableStateListOf<String>() }
    val detectedMagnets = remember { mutableStateListOf<String>() }

    fun recordDetectedUrl(candidate: String) {
        val clean = candidate.trim()
        if ((clean.startsWith("http://") || clean.startsWith("https://")) &&
            isMediaStreamUrl(clean) &&
            !detectedStreams.contains(clean)
        ) {
            detectedStreams.add(0, clean)
        }
    }

    fun recordDetectedMagnet(candidate: String) {
        val clean = candidate.trim()
        if (clean.startsWith("magnet:", ignoreCase = true) && !detectedMagnets.contains(clean)) {
            detectedMagnets.add(0, clean)
        }
    }

    val webView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            settings.setSupportZoom(true)
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            addJavascriptInterface(
                object {
                    @JavascriptInterface
                    fun onStreamFound(url: String) {
                        post { recordDetectedUrl(url) }
                    }

                    @JavascriptInterface
                    fun onMagnetFound(url: String) {
                        post { recordDetectedMagnet(url) }
                    }
                },
                "KinoSniffer"
            )
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    progress = newProgress
                    isLoading = newProgress < 100
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    if (!title.isNullOrBlank()) pageTitle = title
                }
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val reqUrl = request?.url?.toString().orEmpty()
                    if (reqUrl.startsWith("magnet:", ignoreCase = true)) {
                        post {
                            recordDetectedMagnet(reqUrl)
                            onSendMagnetToTorrServer(reqUrl)
                        }
                        return true
                    }
                    return false
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    if (!url.isNullOrBlank()) currentUrl = url
                    isLoading = true
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    if (!url.isNullOrBlank()) currentUrl = url
                    canGoBack = view?.canGoBack() == true
                    isLoading = false
                    view?.evaluateJavascript(
                        """
                        (function() {
                          var elems = document.querySelectorAll('video, source');
                          elems.forEach(function(el) {
                            var src = el.currentSrc || el.src;
                            if (src && window.KinoSniffer) { window.KinoSniffer.onStreamFound(src); }
                          });
                          var links = document.querySelectorAll('a[href^="magnet:"]');
                          links.forEach(function(a) {
                            if (a.href && window.KinoSniffer) { window.KinoSniffer.onMagnetFound(a.href); }
                          });
                        })();
                        """.trimIndent(),
                        null
                    )
                }

                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    val reqUrl = request?.url?.toString().orEmpty()
                    if (isMediaStreamUrl(reqUrl)) {
                        post { recordDetectedUrl(reqUrl) }
                    }
                    return super.shouldInterceptRequest(view, request)
                }
            }
            loadUrl(site.url)
        }
    }

    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.destroy()
        }
    }

    BackHandler {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            onClose()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(KinoObsidian)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Surface(color = KinoMidnight) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (webView.canGoBack()) webView.goBack() else onClose()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Назад",
                                tint = KinoTextPrimary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pageTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = KinoTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = currentUrl,
                                style = MaterialTheme.typography.labelSmall,
                                color = KinoTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { webView.reload() }) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Оновити",
                                tint = KinoTextPrimary
                            )
                        }
                        IconButton(
                            onClick = {
                                ExternalPlayerLauncher.openWebsiteInExternalBrowser(context, currentUrl)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInBrowser,
                                contentDescription = "Відкрити у браузері",
                                tint = KinoAzure
                            )
                        }
                        IconButton(onClick = onClose, modifier = Modifier.testTag("browser_close_button")) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Закрити",
                                tint = KinoTextPrimary
                            )
                        }
                    }
                    AnimatedVisibility(visible = isLoading) {
                        LinearProgressIndicator(
                            progress = { progress / 100f },
                            color = KinoGold,
                            trackColor = KinoSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                AndroidView(
                    factory = { webView },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        val totalDetected = detectedStreams.size + detectedMagnets.size
        if (totalDetected > 0) {
            FloatingActionButton(
                onClick = { showStreamsSheet = true },
                containerColor = KinoGold,
                contentColor = KinoObsidian,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("detected_streams_fab")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.VideoLibrary, contentDescription = null)
                    Text(
                        text = "Потоки ($totalDetected)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showStreamsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showStreamsSheet = false },
            containerColor = KinoMidnight
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Language, contentDescription = null, tint = KinoGold)
                    Text(
                        text = "Знайдені потоки та magnet-лінки",
                        style = MaterialTheme.typography.titleLarge,
                        color = KinoTextPrimary
                    )
                }
                Text(
                    text = "Відеопотоки можна запустити одразу, а magnet-посилання — надіслати у ваш TorrServer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = KinoTextSecondary
                )

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.height(300.dp)
                ) {
                    items(detectedMagnets) { magnetUrl ->
                        Surface(
                            color = KinoSurface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, KinoGold.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Link, contentDescription = null, tint = KinoGold, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Magnet-посилання",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = KinoGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = magnetUrl,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KinoTextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Button(
                                    onClick = {
                                        showStreamsSheet = false
                                        onSendMagnetToTorrServer(magnetUrl)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = KinoGold,
                                        contentColor = KinoObsidian
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.Dns, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Надіслати в TorrServer", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    items(detectedStreams) { streamUrl ->
                        Surface(
                            color = KinoSurface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, KinoOutline, RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = streamUrl,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = KinoTextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = {
                                            showStreamsSheet = false
                                            onPlayBuiltin(
                                                PlaybackRequest(
                                                    title = pageTitle.ifBlank { site.name },
                                                    streamUrl = streamUrl,
                                                    isLive = streamUrl.contains(".m3u8"),
                                                    mediaType = "MOVIE",
                                                    subtitle = site.name
                                                )
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = KinoGold,
                                            contentColor = KinoObsidian
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Вбудований", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            showStreamsSheet = false
                                            onPlayExternal(
                                                PlaybackRequest(
                                                    title = pageTitle.ifBlank { site.name },
                                                    streamUrl = streamUrl,
                                                    isLive = false,
                                                    mediaType = "MOVIE",
                                                    subtitle = site.name
                                                )
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Зовнішній", maxLines = 1)
                                    }
                                    IconButton(
                                        onClick = {
                                            onSaveStream(pageTitle.ifBlank { site.name }, streamUrl, site.name)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BookmarkAdd,
                                            contentDescription = "Зберегти посилання",
                                            tint = KinoAzure
                                        )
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

private fun isMediaStreamUrl(url: String): Boolean {
    val clean = url.substringBefore('?').lowercase()
    return clean.endsWith(".m3u8") ||
        clean.endsWith(".mp4") ||
        clean.endsWith(".mpd") ||
        clean.endsWith(".webm") ||
        clean.endsWith(".mkv") ||
        url.contains(".m3u8", ignoreCase = true)
}
