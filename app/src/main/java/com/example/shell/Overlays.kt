package com.example.shell

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.AppCatalog
import com.example.core.model.AppCategory
import com.example.core.model.AppId
import com.example.core.model.DesktopSettings
import com.example.core.model.InstalledSoftware
import com.example.core.model.NotificationItem
import com.example.core.model.WindowState
import com.example.ui.theme.LocalWinGlass
import com.example.ui.theme.WinDanger
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun StartMenuOverlay(
    userName: String,
    installedSoftware: List<InstalledSoftware>,
    onLaunchApp: (AppId) -> Unit,
    onLaunchSoftware: (InstalledSoftware) -> Unit,
    onLock: () -> Unit,
    onMinimizeAll: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalWinGlass.current
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) }

    val filteredApps = remember(query, selectedCategory) {
        AppCatalog.builtInApps.filter { app ->
            val matchCat = selectedCategory == null || app.category == selectedCategory
            val matchQ = query.isBlank() ||
                app.title.contains(query, ignoreCase = true) ||
                app.subtitle.contains(query, ignoreCase = true) ||
                app.runAliases.any { it.contains(query, ignoreCase = true) }
            matchCat && matchQ
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.25f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .padding(bottom = 12.dp, start = 16.dp, end = 16.dp)
                .widthIn(max = 580.dp)
                .fillMaxWidth()
                .height(310.dp)
                .shadow(18.dp, RoundedCornerShape(16.dp))
                .clickable(enabled = false, onClick = {})
                .testTag("start_menu_panel"),
            shape = RoundedCornerShape(16.dp),
            color = glass.panelBg,
            border = BorderStroke(1.dp, glass.windowBorder)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Search bar + category chips
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search apps, tools & commands…", style = MaterialTheme.typography.bodySmall) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_menu_search"),
                        shape = RoundedCornerShape(10.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CategoryPill("All", selectedCategory == null) { selectedCategory = null }
                        AppCategory.entries.forEach { cat ->
                            CategoryPill(cat.label, selectedCategory == cat) { selectedCategory = cat }
                        }
                    }
                }

                // App grid
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 86.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filteredApps, key = { it.id.name }) { app ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onLaunchApp(app.id) }
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                .testTag("start_app_${app.id.name.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .background(app.tint.copy(alpha = 0.2f), RoundedCornerShape(9.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(app.icon, contentDescription = app.title, tint = app.tint, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = app.shortTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    if (selectedCategory == null && installedSoftware.isNotEmpty()) {
                        items(
                            installedSoftware.filter { query.isBlank() || it.name.contains(query, ignoreCase = true) },
                            key = { "sw_${it.id}" }
                        ) { sw ->
                            val swColor = Color(sw.colorHex)
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onLaunchSoftware(sw) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(swColor.copy(alpha = 0.25f), RoundedCornerShape(9.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = sw.name.take(2).uppercase(),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = swColor
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = sw.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // Bottom profile & power bar
                HorizontalDivider(color = glass.divider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = userName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("start_settings")) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onMinimizeAll, modifier = Modifier.testTag("start_show_desktop")) {
                        Icon(Icons.Rounded.Minimize, contentDescription = "Show Desktop", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onLock, modifier = Modifier.testTag("start_lock")) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Lock Screen", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onLock, modifier = Modifier.testTag("start_power")) {
                        Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Power Options", tint = WinDanger, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            maxLines = 1
        )
    }
}

@Composable
fun TaskViewOverlay(
    windows: List<WindowState>,
    onSelectWindow: (String) -> Unit,
    onCloseWindow: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalWinGlass.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onDismiss)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .clickable(enabled = false, onClick = {})
                .testTag("task_view_overlay"),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (windows.isEmpty()) "No Open Windows" else "Task View — ${windows.size} Window(s)",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White
            )
            Spacer(Modifier.height(14.dp))
            if (windows.isEmpty()) {
                Text(
                    text = "Tap Start or any Desktop icon to open apps.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.75f)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 180.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.height(230.dp)
                ) {
                    items(windows, key = { it.instanceId }) { w ->
                        val meta = AppCatalog.byId[w.appId]
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .clickable { onSelectWindow(w.instanceId) }
                                .testTag("taskview_card_${w.appId.name.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            color = glass.panelBg,
                            border = BorderStroke(1.dp, glass.windowBorder)
                        ) {
                            Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = meta?.icon ?: Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = meta?.tint ?: MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = w.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { onCloseWindow(w.instanceId) }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = WinDanger, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (w.isMinimized) "Minimized • Tap to restore" else "Active • ${w.snapMode.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RunCommandOverlay(
    onRun: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    val glass = LocalWinGlass.current
    var command by remember { mutableStateOf("") }
    val quickChips = listOf("explorer", "store", "cmd", "browser", "code", "notepad", "paint", "calc", "taskmgr", "settings")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomStart
    ) {
        Surface(
            modifier = Modifier
                .padding(start = 16.dp, bottom = 14.dp, end = 16.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .shadow(16.dp, RoundedCornerShape(14.dp))
                .clickable(enabled = false, onClick = {})
                .testTag("run_dialog_panel"),
            shape = RoundedCornerShape(14.dp),
            color = glass.panelBg,
            border = BorderStroke(1.dp, glass.windowBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Terminal, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Run (Win+R)", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = "Type an app shortcut (explorer, cmd, store, calc, minesweeper) or https:// URL.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = command,
                    onValueChange = { command = it },
                    placeholder = { Text("e.g. store, cmd, or https://github.com") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("run_command_input")
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickChips.take(5).forEach { chip ->
                        CategoryPill(chip, false) { command = chip }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (onRun(command)) onDismiss()
                        },
                        modifier = Modifier.testTag("run_execute_button")
                    ) {
                        Text("Open")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun QuickSettingsOverlay(
    settings: DesktopSettings,
    onUpdateSettings: ((DesktopSettings) -> DesktopSettings) -> Unit,
    onOpenSettingsApp: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalWinGlass.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomEnd
    ) {
        Surface(
            modifier = Modifier
                .padding(end = 12.dp, bottom = 10.dp)
                .width(310.dp)
                .shadow(16.dp, RoundedCornerShape(14.dp))
                .clickable(enabled = false, onClick = {})
                .testTag("quick_settings_panel"),
            shape = RoundedCornerShape(14.dp),
            color = glass.panelBg,
            border = BorderStroke(1.dp, glass.windowBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickToggleTile(
                        icon = Icons.Rounded.Wifi,
                        label = "Wi-Fi",
                        active = settings.wifiEnabled,
                        modifier = Modifier.weight(1f),
                        onClick = { onUpdateSettings { it.copy(wifiEnabled = !it.wifiEnabled) } }
                    )
                    QuickToggleTile(
                        icon = Icons.Rounded.Bluetooth,
                        label = "Bluetooth",
                        active = settings.bluetoothEnabled,
                        modifier = Modifier.weight(1f),
                        onClick = { onUpdateSettings { it.copy(bluetoothEnabled = !it.bluetoothEnabled) } }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickToggleTile(
                        icon = if (settings.darkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                        label = if (settings.darkTheme) "Dark" else "Light",
                        active = settings.darkTheme,
                        modifier = Modifier.weight(1f),
                        onClick = { onUpdateSettings { it.copy(darkTheme = !it.darkTheme) } }
                    )
                    QuickToggleTile(
                        icon = Icons.Rounded.Mouse,
                        label = "Mouse",
                        active = settings.virtualMouseEnabled,
                        modifier = Modifier.weight(1f),
                        onClick = { onUpdateSettings { it.copy(virtualMouseEnabled = !it.virtualMouseEnabled) } }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.BrightnessMedium, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Slider(
                        value = settings.brightness,
                        onValueChange = { v -> onUpdateSettings { it.copy(brightness = v.coerceIn(0.35f, 1f)) } },
                        valueRange = 0.35f..1f,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Slider(
                        value = settings.volume,
                        onValueChange = { v -> onUpdateSettings { it.copy(volume = v.coerceIn(0f, 1f)) } },
                        valueRange = 0f..1f,
                        modifier = Modifier.weight(1f)
                    )
                }
                HorizontalDivider(color = glass.divider)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Brightness ${(settings.brightness * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = onOpenSettingsApp) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("All Settings")
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickToggleTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
fun NotificationsFlyout(
    notifications: List<NotificationItem>,
    onClearAll: () -> Unit,
    onNotificationClick: (NotificationItem) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalWinGlass.current
    val todayLabel = remember { SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(Date()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomEnd
    ) {
        Surface(
            modifier = Modifier
                .padding(end = 12.dp, bottom = 10.dp)
                .width(320.dp)
                .height(300.dp)
                .shadow(16.dp, RoundedCornerShape(14.dp))
                .clickable(enabled = false, onClick = {})
                .testTag("notifications_panel"),
            shape = RoundedCornerShape(14.dp),
            color = glass.panelBg,
            border = BorderStroke(1.dp, glass.windowBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Notifications", style = MaterialTheme.typography.titleMedium)
                        Text(todayLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (notifications.isNotEmpty()) {
                        IconButton(onClick = onClearAll, modifier = Modifier.testTag("btn_clear_notifications")) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear all", modifier = Modifier.size(18.dp))
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = glass.divider)
                if (notifications.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No new notifications", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(notifications, key = { it.id }) { item ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNotificationClick(item) },
                                shape = RoundedCornerShape(10.dp),
                                color = glass.cardBg
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row {
                                        Text(
                                            item.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            item.timeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        item.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

@Composable
fun DesktopContextMenu(
    xDp: Float,
    yDp: Float,
    onRefresh: () -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenExplorer: () -> Unit,
    onOpenSoftwareCenter: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleTheme: () -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalWinGlass.current
    val density = LocalDensity.current
    val xPx = with(density) { xDp.coerceIn(12f, 420f).dp.toPx() }.roundToInt()
    val yPx = with(density) { yDp.coerceIn(12f, 160f).dp.toPx() }.roundToInt()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onDismiss)
    ) {
        Surface(
            modifier = Modifier
                .offset { IntOffset(xPx, yPx) }
                .width(200.dp)
                .shadow(14.dp, RoundedCornerShape(12.dp))
                .clickable(enabled = false, onClick = {})
                .testTag("desktop_context_menu"),
            shape = RoundedCornerShape(12.dp),
            color = glass.panelBg,
            border = BorderStroke(1.dp, glass.windowBorder)
        ) {
            Column(modifier = Modifier.padding(6.dp)) {
                ContextMenuRow(Icons.Rounded.Refresh, "Refresh Desktop") { onRefresh(); onDismiss() }
                ContextMenuRow(Icons.Rounded.Terminal, "Open Terminal") { onOpenTerminal(); onDismiss() }
                ContextMenuRow(Icons.Rounded.Search, "Open File Explorer") { onOpenExplorer(); onDismiss() }
                ContextMenuRow(Icons.Rounded.Settings, "Software Center") { onOpenSoftwareCenter(); onDismiss() }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = glass.divider)
                ContextMenuRow(Icons.Rounded.DarkMode, "Toggle Dark/Light") { onToggleTheme(); onDismiss() }
                ContextMenuRow(Icons.Rounded.Settings, "Personalize") { onOpenSettings(); onDismiss() }
            }
        }
    }
}

@Composable
private fun ContextMenuRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun LockScreenOverlay(
    userName: String,
    onUnlock: () -> Unit
) {
    var time by remember { mutableStateOf(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())) }
    var date by remember { mutableStateOf(SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date())) }

    LaunchedEffect(Unit) {
        while (true) {
            time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            date = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date())
            delay(10_000L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
            .clickable(onClick = onUnlock)
            .testTag("lock_screen_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = time,
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 72.sp, fontWeight = FontWeight.Light),
                color = Color.White
            )
            Text(
                text = date,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White.copy(alpha = 0.9f)
            )
            Spacer(Modifier.height(24.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "$userName • Tap anywhere to unlock",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun VirtualMouseOverlay(
    maxWidthDp: Float,
    maxHeightDp: Float,
    onClose: () -> Unit
) {
    val density = LocalDensity.current
    var cursorX by remember { mutableFloatStateOf(maxWidthDp * 0.5f) }
    var cursorY by remember { mutableFloatStateOf(maxHeightDp * 0.45f) }

    Box(modifier = Modifier.fillMaxSize()) {
        // Floating Windows-style arrow pointer
        Icon(
            imageVector = Icons.Rounded.Navigation,
            contentDescription = "Virtual mouse cursor",
            tint = Color.White,
            modifier = Modifier
                .offset {
                    IntOffset(
                        with(density) { cursorX.dp.toPx() }.roundToInt(),
                        with(density) { cursorY.dp.toPx() }.roundToInt()
                    )
                }
                .rotate(-22f)
                .size(26.dp)
                .shadow(4.dp, CircleShape)
        )

        // Compact movable trackpad widget in bottom-right
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = 58.dp)
                .width(156.dp)
                .height(98.dp)
                .shadow(12.dp, RoundedCornerShape(12.dp))
                .testTag("virtual_mouse_trackpad"),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xCC1B2230),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Trackpad",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close trackpad", tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                cursorX = (cursorX + dragAmount.x / density.density * 1.4f).coerceIn(8f, (maxWidthDp - 24f).coerceAtLeast(20f))
                                cursorY = (cursorY + dragAmount.y / density.density * 1.4f).coerceIn(8f, (maxHeightDp - 24f).coerceAtLeast(20f))
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Drag to move cursor",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.55f)
                    )
                }
            }
        }
    }
}
