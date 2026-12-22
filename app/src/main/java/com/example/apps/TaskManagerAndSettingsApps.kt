package com.example.apps

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.fs.formatFileSize
import com.example.core.model.TaskbarAlignment
import com.example.core.model.WallpaperOption
import com.example.core.telemetry.formatUptime
import com.example.ui.theme.AccentColorOption
import com.example.ui.theme.LocalWinGlass
import com.example.ui.theme.WinDanger
import com.example.ui.theme.WinSuccess
import com.example.vm.DesktopViewModel

@Composable
fun TaskManagerApp(vm: DesktopViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val glass = LocalWinGlass.current
    val tel = state.telemetry

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                SparklineCard(
                    title = "CPU Usage",
                    value = "${tel.cpuEstimatePercent}%  (${tel.cpuCores} threads)",
                    history = tel.cpuHistory,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                SparklineCard(
                    title = "Memory (RAM)",
                    value = "${tel.ramPercent}%  (${formatFileSize(tel.ramUsedBytes)} / ${formatFileSize(tel.ramTotalBytes)})",
                    history = tel.ramHistory,
                    color = WinSuccess,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Surface(shape = RoundedCornerShape(10.dp), color = glass.cardBg, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    StatMini("Battery", "${tel.batteryPercent}%${if (tel.isCharging) " ⚡" else ""}")
                    StatMini("Temp", "${tel.batteryTempC}°C")
                    StatMini("Voltage", "${tel.batteryVoltageMv} mV")
                    StatMini("Network", tel.networkType)
                    StatMini("Uptime", formatUptime(tel.uptimeMillis))
                }
            }
        }
        item {
            Text("Running Window Processes (${state.windows.size}/8)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        }
        items(state.windows, key = { it.instanceId }) { w ->
            Surface(shape = RoundedCornerShape(8.dp), color = glass.cardBg, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(w.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                        Text(
                            text = if (w.isMinimized) "Suspended (Minimized)" else "Active • ${w.snapMode.name}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(onClick = { vm.closeWindow(w.instanceId) }) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = WinDanger, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("End Task", color = WinDanger, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun SparklineCard(
    title: String,
    value: String,
    history: List<Float>,
    color: Color,
    modifier: Modifier = Modifier
) {
    val glass = LocalWinGlass.current
    Surface(shape = RoundedCornerShape(12.dp), color = glass.cardBg, modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Canvas(modifier = Modifier.fillMaxWidth().height(52.dp)) {
                if (history.size >= 2) {
                    val path = Path()
                    val step = size.width / (history.size - 1).coerceAtLeast(1)
                    history.forEachIndexed { idx, v ->
                        val x = idx * step
                        val y = size.height - (v.coerceIn(0f, 1f) * size.height)
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawLine(color.copy(alpha = 0.25f), Offset(0f, size.height), Offset(size.width, size.height), 1f)
                    drawPath(path, color = color, style = Stroke(width = 3f))
                }
            }
        }
    }
}

@Composable
private fun StatMini(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SettingsApp(vm: DesktopViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val settings = state.settings
    val glass = LocalWinGlass.current
    var nameDraft by remember(settings.userName) { mutableStateOf(settings.userName) }

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.importCustomWallpaper(uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Wallpaper", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(WallpaperOption.SAPPHIRE_BLOOM, WallpaperOption.NIGHT_AURORA, WallpaperOption.GLASS_HORIZON).forEach { wp ->
                    val active = settings.wallpaper == wp
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .border(if (active) 2.dp else 1.dp, if (active) MaterialTheme.colorScheme.primary else glass.divider, RoundedCornerShape(10.dp))
                            .clickable { vm.updateSettings { it.copy(wallpaper = wp) } }
                    ) {
                        Image(
                            painter = painterResource(wp.resId),
                            contentDescription = wp.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(64.dp)
                        )
                        Text(wp.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(6.dp))
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedButton(onClick = { wallpaperPicker.launch(arrayOf("image/*")) }) {
                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Choose Custom Photo Wallpaper")
            }
        }

        item {
            HorizontalDivider(color = glass.divider)
            Spacer(Modifier.height(6.dp))
            Text("Accent Color", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AccentColorOption.entries.forEach { accent ->
                    val selected = settings.accent == accent
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { vm.updateSettings { it.copy(accent = accent) } }
                            .testTag("accent_${accent.id}"),
                        shape = CircleShape,
                        color = if (settings.darkTheme) accent.primaryDark else accent.primaryLight,
                        border = if (selected) BorderStroke(3.dp, Color.White) else null
                    ) {}
                }
            }
        }

        item {
            HorizontalDivider(color = glass.divider)
            SettingToggleRow("Dark Mode", settings.darkTheme) { v -> vm.updateSettings { it.copy(darkTheme = v) } }
            SettingToggleRow("Double-Tap Desktop Icons", settings.doubleTapToOpen) { v -> vm.updateSettings { it.copy(doubleTapToOpen = v) } }
            SettingToggleRow("Virtual Mouse Trackpad", settings.virtualMouseEnabled) { v -> vm.updateSettings { it.copy(virtualMouseEnabled = v) } }
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Taskbar Alignment", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskbarAlignment.entries.forEach { align ->
                        val active = settings.taskbarAlignment == align
                        if (active) {
                            Button(onClick = { vm.updateSettings { it.copy(taskbarAlignment = align) } }) { Text(align.label) }
                        } else {
                            OutlinedButton(onClick = { vm.updateSettings { it.copy(taskbarAlignment = align) } }) { Text(align.label) }
                        }
                    }
                }
            }
        }

        item {
            HorizontalDivider(color = glass.divider)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    vm.updateSettings { it.copy(userName = nameDraft.ifBlank { "User" }) }
                    vm.showToast("Saved display name")
                }) { Text("Save") }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = { vm.resetSettings() }) {
                Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Restore Default Settings")
            }
        }
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
