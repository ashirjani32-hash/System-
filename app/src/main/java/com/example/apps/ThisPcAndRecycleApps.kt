package com.example.apps

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.fs.formatFileSize
import com.example.core.model.AppId
import com.example.ui.theme.LocalWinGlass
import com.example.ui.theme.WinDanger
import com.example.vm.DesktopViewModel

@Composable
fun ThisPcApp(vm: DesktopViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val glass = LocalWinGlass.current
    val tel = state.telemetry

    val quickFolders = remember {
        listOf(
            Triple("Desktop", Icons.Rounded.Folder, Color(0xFF0EA5E9)),
            Triple("Documents", Icons.Rounded.Description, Color(0xFF2563EB)),
            Triple("Downloads", Icons.Rounded.Download, Color(0xFF10B981)),
            Triple("Pictures", Icons.Rounded.Image, Color(0xFF14B8A6)),
            Triple("Music", Icons.Rounded.MusicNote, Color(0xFFEC4899)),
            Triple("Projects", Icons.Rounded.Code, Color(0xFF6366F1))
        )
    }

    val fsUsedBytes = remember(state.fsVersion) {
        vm.fs.folderTotalSize("")
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Quick Folders", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 150.dp),
                modifier = Modifier.height(112.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(quickFolders) { (name, icon, tint) ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { vm.openApp(AppId.FILE_EXPLORER, initialPath = name, forceNewInstance = true) },
                        shape = RoundedCornerShape(10.dp),
                        color = glass.cardBg
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, contentDescription = name, tint = tint, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(name, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }

        item {
            Text("Devices and Drives", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { vm.openApp(AppId.FILE_EXPLORER, initialPath = "", forceNewInstance = true) },
                    shape = RoundedCornerShape(12.dp),
                    color = glass.cardBg
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Local Disk (C:) — WinPocketFS", style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (tel.storagePercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${formatFileSize(tel.storageUsedBytes)} used of ${formatFileSize(tel.storageTotalBytes)} (FS: ${formatFileSize(fsUsedBytes)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { vm.openApp(AppId.TASK_MANAGER) },
                    shape = RoundedCornerShape(12.dp),
                    color = glass.cardBg
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("System Summary", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "RAM: ${formatFileSize(tel.ramUsedBytes)} / ${formatFileSize(tel.ramTotalBytes)} (${tel.ramPercent}%)",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "CPU: ${tel.cpuCores} threads • Est. ${tel.cpuEstimatePercent}%",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Battery: ${tel.batteryPercent}%${if (tel.isCharging) " (Charging)" else ""} • ${tel.networkType}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RecycleBinApp(vm: DesktopViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val glass = LocalWinGlass.current
    val items = remember(state.fsVersion) { vm.fs.listRecycleBin() }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Recycle Bin (${items.size} items)",
                style = MaterialTheme.typography.titleMedium
            )
            if (items.isNotEmpty()) {
                Button(
                    onClick = {
                        val n = vm.fs.emptyRecycleBin()
                        vm.bumpFsVersion()
                        vm.showToast("Permanently deleted $n item(s)")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WinDanger),
                    modifier = Modifier.testTag("btn_empty_recycle_bin")
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Empty Bin")
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        if (items.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(48.dp)
                )
                Spacer(Modifier.height(6.dp))
                Text("Recycle Bin is empty", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(items, key = { it.first.relativePath }) { (entry, origPath) ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = glass.cardBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "From: /$origPath • ${formatFileSize(entry.sizeBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    if (vm.fs.restoreFromRecycleBin(entry.relativePath)) {
                                        vm.bumpFsVersion()
                                        vm.showToast("Restored ${entry.name}")
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.RestoreFromTrash, contentDescription = "Restore", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Restore")
                            }
                            IconButton(
                                onClick = {
                                    if (vm.fs.deletePermanently(entry.relativePath)) {
                                        vm.bumpFsVersion()
                                        vm.showToast("Deleted ${entry.name}")
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = "Delete permanently", tint = WinDanger)
                            }
                        }
                    }
                }
            }
        }
    }
}
