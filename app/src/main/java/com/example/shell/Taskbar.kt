package com.example.shell

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.model.ActiveOverlay
import com.example.core.model.AppCatalog
import com.example.core.model.AppId
import com.example.core.model.TaskbarAlignment
import com.example.core.model.TelemetrySnapshot
import com.example.core.model.WindowState
import com.example.ui.theme.LocalWinGlass
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DesktopTaskbar(
    alignment: TaskbarAlignment,
    activeOverlay: ActiveOverlay,
    windows: List<WindowState>,
    focusedWindowId: String?,
    virtualMouseEnabled: Boolean,
    telemetry: TelemetrySnapshot,
    notificationCount: Int,
    onStartClick: () -> Unit,
    onTaskViewClick: () -> Unit,
    onRunClick: () -> Unit,
    onToggleVirtualMouse: () -> Unit,
    onPinnedAppClick: (AppId) -> Unit,
    onWindowClick: (String) -> Unit,
    onQuickSettingsClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalWinGlass.current
    val pinnedApps = remember { AppCatalog.builtInApps.filter { it.pinnedByDefault } }
    val scrollState = rememberScrollState()

    var timeText by remember { mutableStateOf(formatClockTime()) }
    var dateText by remember { mutableStateOf(formatClockDate()) }

    LaunchedEffect(Unit) {
        while (true) {
            timeText = formatClockTime()
            dateText = formatClockDate()
            delay(15_000L)
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .height(46.dp),
        color = glass.taskbarBg,
        border = BorderStroke(0.5.dp, glass.divider)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left anchor slot if Center alignment
            if (alignment == TaskbarAlignment.LEFT) {
                StartButton(
                    isActive = activeOverlay == ActiveOverlay.START_MENU,
                    onClick = onStartClick
                )
                IconButton(
                    onClick = onTaskViewClick,
                    modifier = Modifier.testTag("taskbar_task_view")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ViewCarousel,
                        contentDescription = stringResource(R.string.desc_task_view),
                        tint = if (activeOverlay == ActiveOverlay.TASK_VIEW) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Safe positive-weight scrollable dock container inside a Box (never weight 0f)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = if (alignment == TaskbarAlignment.CENTER) Alignment.Center else Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(scrollState)
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (alignment == TaskbarAlignment.CENTER) {
                        StartButton(
                            isActive = activeOverlay == ActiveOverlay.START_MENU,
                            onClick = onStartClick
                        )
                        IconButton(
                            onClick = onTaskViewClick,
                            modifier = Modifier.testTag("taskbar_task_view")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ViewCarousel,
                                contentDescription = stringResource(R.string.desc_task_view),
                                tint = if (activeOverlay == ActiveOverlay.TASK_VIEW) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Pinned apps
                    pinnedApps.forEach { app ->
                        val openForApp = windows.filter { it.appId == app.id }
                        val isOpen = openForApp.isNotEmpty()
                        val isFocused = openForApp.any { it.instanceId == focusedWindowId && !it.isMinimized }
                        TaskbarAppButton(
                            icon = app.icon,
                            tint = app.tint,
                            contentDescription = app.title,
                            isOpen = isOpen,
                            isFocused = isFocused,
                            testTag = "taskbar_app_${app.id.name.lowercase()}",
                            onClick = {
                                if (openForApp.size == 1) onWindowClick(openForApp.first().instanceId)
                                else onPinnedAppClick(app.id)
                            }
                        )
                    }

                    // Extra open windows (non-pinned or WebApp software)
                    windows.filter { w -> pinnedApps.none { it.id == w.appId } }.forEach { w ->
                        val meta = AppCatalog.byId[w.appId]
                        TaskbarAppButton(
                            icon = meta?.icon ?: Icons.Rounded.GridView,
                            tint = meta?.tint ?: MaterialTheme.colorScheme.primary,
                            contentDescription = w.title,
                            isOpen = true,
                            isFocused = w.instanceId == focusedWindowId && !w.isMinimized,
                            testTag = "taskbar_open_${w.instanceId.take(6)}",
                            onClick = { onWindowClick(w.instanceId) }
                        )
                    }
                }
            }

            // Right system tray
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                IconButton(
                    onClick = onRunClick,
                    modifier = Modifier.testTag("taskbar_run_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.desc_run_dialog),
                        tint = if (activeOverlay == ActiveOverlay.RUN_DIALOG) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onToggleVirtualMouse,
                    modifier = Modifier.testTag("taskbar_virtual_mouse")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mouse,
                        contentDescription = stringResource(R.string.desc_virtual_mouse),
                        tint = if (virtualMouseEnabled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Quick settings pill
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onQuickSettingsClick)
                        .testTag("taskbar_quick_settings"),
                    color = if (activeOverlay == ActiveOverlay.QUICK_SETTINGS)
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                    else Color.Transparent,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (telemetry.networkConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                            contentDescription = stringResource(R.string.desc_quick_settings),
                            tint = if (telemetry.networkConnected) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Icon(
                            imageVector = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull
                            else Icons.Rounded.BatteryStd,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${telemetry.batteryPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Clock & notifications trigger
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onNotificationsClick)
                        .testTag("taskbar_notifications"),
                    color = if (activeOverlay == ActiveOverlay.NOTIFICATIONS)
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                    else Color.Transparent,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = timeText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = dateText,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = stringResource(R.string.desc_notifications),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            if (notificationCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(6.dp)
                                        .background(MaterialTheme.colorScheme.primary, CircleShape)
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
private fun StartButton(
    isActive: Boolean,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else Color.Transparent,
        label = "start_bg"
    )
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .background(bg, RoundedCornerShape(8.dp))
            .testTag("taskbar_start_button")
    ) {
        Icon(
            imageVector = Icons.Rounded.GridView,
            contentDescription = stringResource(R.string.desc_start_menu),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun TaskbarAppButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    contentDescription: String,
    isOpen: Boolean,
    isFocused: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val bg = when {
        isFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
        isOpen -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        else -> Color.Transparent
    }
    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 44.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        if (isOpen) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 3.dp)
                    .width(if (isFocused) 16.dp else 6.dp)
                    .height(3.dp)
                    .background(
                        color = if (isFocused) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        shape = RoundedCornerShape(2.dp)
                    )
            )
        }
    }
}

private fun formatClockTime(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun formatClockDate(): String =
    SimpleDateFormat("MM/dd/yyyy", Locale.getDefault()).format(Date())
