package com.example.apps

import android.net.Uri
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ui.SafeWebView
import com.example.ui.theme.LocalWinGlass
import com.example.ui.theme.WinSuccess
import java.util.UUID

private data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New Tab",
    val url: String = "about:home"
)

private val browserBookmarks = listOf(
    "Google" to "https://www.google.com",
    "Wikipedia" to "https://www.wikipedia.org",
    "GitHub" to "https://github.com",
    "MDN Docs" to "https://developer.mozilla.org",
    "Photopea" to "https://www.photopea.com"
)

@Composable
fun EdgeBrowserApp(initialUrl: String? = null) {
    val glass = LocalWinGlass.current
    val tabs = remember {
        mutableStateListOf(
            BrowserTab(
                title = if (initialUrl.isNullOrBlank()) "Start Page" else "Web Page",
                url = if (initialUrl.isNullOrBlank()) "about:home" else initialUrl
            )
        )
    }
    var activeTabIdx by remember { mutableIntStateOf(0) }
    val activeTab = tabs.getOrElse(activeTabIdx) { tabs.first() }

    var addressInput by remember(activeTab.id, activeTab.url) { mutableStateOf(if (activeTab.url == "about:home") "" else activeTab.url) }
    var progress by remember { mutableIntStateOf(100) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var webViewRef by remember(activeTab.id) { mutableStateOf<WebView?>(null) }

    fun navigate(raw: String) {
        val trimmed = raw.trim()
        val resolved = when {
            trimmed.isEmpty() || trimmed == "about:home" -> "about:home"
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.contains('.') && !trimmed.contains(' ') -> "https://$trimmed"
            else -> "https://www.google.com/search?q=${Uri.encode(trimmed)}"
        }
        tabs[activeTabIdx] = tabs[activeTabIdx].copy(url = resolved, title = if (resolved == "about:home") "Start Page" else resolved.substringAfter("://").substringBefore('/'))
        addressInput = if (resolved == "about:home") "" else resolved
        reloadNonce++
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Tab bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(glass.cardBg)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tabs.forEachIndexed { idx, tab ->
                    val selected = idx == activeTabIdx
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            .clickable { activeTabIdx = idx },
                        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tab.title,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(86.dp)
                            )
                            if (tabs.size > 1) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clickable {
                                            tabs.removeAt(idx)
                                            activeTabIdx = activeTabIdx.coerceAtMost(tabs.lastIndex)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close tab", modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                    }
                }
            }
            IconButton(
                onClick = {
                    if (tabs.size < 6) {
                        tabs.add(BrowserTab())
                        activeTabIdx = tabs.lastIndex
                    }
                },
                modifier = Modifier.testTag("browser_new_tab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "New tab", modifier = Modifier.size(18.dp))
            }
        }

        // Address bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { webViewRef?.goBack() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { webViewRef?.goForward() }) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Forward", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { reloadNonce++; webViewRef?.reload() }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { navigate("about:home") }) {
                Icon(Icons.Rounded.Home, contentDescription = "Home", modifier = Modifier.size(18.dp))
            }
            OutlinedTextField(
                value = addressInput,
                onValueChange = { addressInput = it },
                placeholder = { Text("Search Google or enter URL", style = MaterialTheme.typography.labelSmall) },
                leadingIcon = {
                    val isHttps = activeTab.url.startsWith("https://")
                    Icon(
                        imageVector = if (isHttps) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        contentDescription = if (isHttps) "Secure HTTPS" else "Page",
                        tint = if (isHttps) WinSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { navigate(addressInput) }),
                modifier = Modifier.weight(1f).testTag("browser_address_bar")
            )
        }

        // Bookmarks bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            browserBookmarks.forEach { (label, url) ->
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { navigate(url) },
                    shape = RoundedCornerShape(6.dp),
                    color = glass.chipBg
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (progress in 1..99 && activeTab.url != "about:home") {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth().height(2.dp)
            )
        }

        // Web content or instant offline start page
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (activeTab.url == "about:home") {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        Text("Edge Browser", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Text("Instant offline start page • Enter any URL or search term above.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            browserBookmarks.take(4).forEach { (label, url) ->
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { navigate(url) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = glass.cardBg
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                                }
                            }
                        }
                    }
                }
            } else {
                key(activeTab.id) {
                    SafeWebView(
                        url = activeTab.url,
                        reloadNonce = reloadNonce,
                        modifier = Modifier.fillMaxSize(),
                        onWebViewReady = { webViewRef = it },
                        onProgressChanged = { progress = it },
                        onPageLoaded = { loadedUrl, title ->
                            val idx = tabs.indexOfFirst { it.id == activeTab.id }
                            if (idx >= 0) {
                                tabs[idx] = tabs[idx].copy(
                                    url = loadedUrl,
                                    title = title.ifBlank { loadedUrl.substringAfter("://").substringBefore('/') }
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}
