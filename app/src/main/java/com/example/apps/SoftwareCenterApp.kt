package com.example.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.model.AppCatalog
import com.example.core.model.InstalledSoftware
import com.example.core.ui.isSafeWebUrl
import com.example.ui.theme.LocalWinGlass
import com.example.ui.theme.WinDanger
import com.example.vm.DesktopViewModel
import java.util.UUID

@Composable
fun SoftwareCenterApp(vm: DesktopViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val glass = LocalWinGlass.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }

    var customName by remember { mutableStateOf("") }
    var customUrl by remember { mutableStateOf("https://") }
    var customDesc by remember { mutableStateOf("") }

    val installedIds = remember(state.installedSoftware) { state.installedSoftware.map { it.id }.toSet() }
    val offlineHtmlFiles = remember(state.fsVersion) { vm.fs.listOfflineHtmlApps() }

    Column(modifier = Modifier.fillMaxSize()) {
        // Honest compatibility banner + Add App button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(glass.cardBg)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Runs lightweight web/PWA & offline HTML apps. Native Windows .exe binaries do not run on Android.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("store_add_custom_app")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add App")
            }
        }

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("PC Software Catalog") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Installed (${state.installedSoftware.size})") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Offline Apps (${offlineHtmlFiles.size})") })
        }

        when (selectedTab) {
            0 -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 230.dp),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(AppCatalog.curatedSoftwareCatalog, key = { it.id }) { sw ->
                        val isInstalled = sw.id in installedIds
                        SoftwareCard(
                            sw = sw,
                            isInstalled = isInstalled,
                            onInstall = { vm.installSoftware(sw) },
                            onLaunch = { vm.launchInstalledSoftware(sw) },
                            onUninstall = { vm.uninstallSoftware(sw.id) }
                        )
                    }
                }
            }
            1 -> {
                if (state.installedSoftware.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            "No installed software yet. Install tools from the Catalog or Offline Apps tab.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 230.dp),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(state.installedSoftware, key = { it.id }) { sw ->
                            SoftwareCard(
                                sw = sw,
                                isInstalled = true,
                                onInstall = {},
                                onLaunch = { vm.launchInstalledSoftware(sw) },
                                onUninstall = { vm.uninstallSoftware(sw.id) }
                            )
                        }
                    }
                }
            }
            2 -> {
                if (offlineHtmlFiles.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            "Place .html or .htm files in Projects/ to install them as offline desktop apps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 230.dp),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(offlineHtmlFiles, key = { it.relativePath }) { file ->
                            val swId = "offline_${file.relativePath.hashCode()}"
                            val sw = InstalledSoftware(
                                id = swId,
                                name = file.name.substringBeforeLast('.').replace('_', ' '),
                                description = "Local offline HTML app (${file.relativePath})",
                                url = file.relativePath,
                                category = "Offline HTML",
                                isLocalOffline = true,
                                colorHex = 0xFF6366F1
                            )
                            SoftwareCard(
                                sw = sw,
                                isInstalled = swId in installedIds,
                                onInstall = { vm.installSoftware(sw) },
                                onLaunch = { vm.launchInstalledSoftware(sw) },
                                onUninstall = { vm.uninstallSoftware(swId) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Custom Web App") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = customName, onValueChange = { customName = it }, label = { Text("App Name") }, singleLine = true)
                    OutlinedTextField(value = customUrl, onValueChange = { customUrl = it }, label = { Text("HTTPS URL") }, singleLine = true)
                    OutlinedTextField(value = customDesc, onValueChange = { customDesc = it }, label = { Text("Description") }, maxLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val trimmedUrl = customUrl.trim()
                    if (customName.isBlank() || !trimmedUrl.startsWith("https://") || !isSafeWebUrl(trimmedUrl)) {
                        vm.showToast("Enter a valid name and https:// URL")
                    } else {
                        vm.installSoftware(
                            InstalledSoftware(
                                id = "custom_${UUID.randomUUID().toString().take(8)}",
                                name = customName.trim(),
                                description = customDesc.trim().ifEmpty { "Custom web software" },
                                url = trimmedUrl,
                                category = "Custom",
                                isLocalOffline = false,
                                colorHex = 0xFF0EA5E9
                            )
                        )
                        customName = ""
                        customUrl = "https://"
                        customDesc = ""
                        showAddDialog = false
                    }
                }) { Text("Install") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SoftwareCard(
    sw: InstalledSoftware,
    isInstalled: Boolean,
    onInstall: () -> Unit,
    onLaunch: () -> Unit,
    onUninstall: () -> Unit
) {
    val glass = LocalWinGlass.current
    val accentColor = Color(sw.colorHex)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = glass.cardBg,
        border = BorderStroke(1.dp, glass.divider)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(accentColor.copy(alpha = 0.25f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (sw.isLocalOffline) {
                        Icon(Icons.Rounded.Code, contentDescription = null, tint = accentColor, modifier = Modifier.size(20.dp))
                    } else {
                        Text(
                            text = sw.name.take(2).uppercase(),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = accentColor
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(sw.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(sw.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = sw.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(34.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                if (isInstalled) {
                    Button(onClick = onLaunch, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Open")
                    }
                    OutlinedButton(
                        onClick = onUninstall,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = WinDanger)
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Uninstall", modifier = Modifier.size(15.dp))
                    }
                } else {
                    Button(
                        onClick = onInstall,
                        modifier = Modifier.fillMaxWidth().testTag("install_${sw.id}")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Install")
                    }
                }
            }
        }
    }
}
