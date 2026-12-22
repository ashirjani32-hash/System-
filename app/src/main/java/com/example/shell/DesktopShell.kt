package com.example.shell

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.apps.AppWindowContent
import com.example.core.model.ActiveOverlay
import com.example.core.model.AppCatalog
import com.example.core.model.AppId
import com.example.core.model.InstalledSoftware
import com.example.core.model.WallpaperOption
import com.example.core.ui.rememberDownsampledBitmap
import com.example.ui.theme.LocalWinGlass
import com.example.vm.DesktopViewModel

@Composable
fun DesktopShell(vm: DesktopViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val glass = LocalWinGlass.current
    val density = LocalDensity.current
    val rootView = LocalView.current

    // Proper BackHandler priority: context menu -> overlays -> lock -> focused window minimize
    BackHandler(enabled = state.showDesktopContextMenu) {
        vm.dismissContextMenu()
    }
    BackHandler(enabled = !state.showDesktopContextMenu && state.activeOverlay != ActiveOverlay.NONE) {
        vm.closeOverlays()
    }
    BackHandler(
        enabled = !state.showDesktopContextMenu &&
            state.activeOverlay == ActiveOverlay.NONE &&
            !state.isLocked &&
            state.windows.any { !it.isMinimized }
    ) {
        val topId = state.focusedWindowId ?: state.windows.filter { !it.isMinimized }.maxByOrNull { it.zIndex }?.instanceId
        if (topId != null) vm.minimizeWindow(topId)
    }

    val customWallpaperBitmap by rememberDownsampledBitmap(
        absolutePath = if (state.settings.wallpaper == WallpaperOption.CUSTOM) state.settings.customWallpaperPath else null,
        sampleSize = 2
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Wallpaper layer (full edge-to-edge bleed)
        if (state.settings.wallpaper == WallpaperOption.CUSTOM && customWallpaperBitmap != null) {
            Image(
                bitmap = customWallpaperBitmap!!,
                contentDescription = stringResource(R.string.desc_wallpaper_bg),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(state.settings.wallpaper.resId),
                contentDescription = stringResource(R.string.desc_wallpaper_bg),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Subtle scrim for crisp icon label contrast over light artwork
        if (!state.settings.wallpaper.isDarkArtwork) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.14f))
            )
        }

        // 2. Main Desktop workspace + Taskbar column
        Column(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { vm.closeOverlays() },
                            onLongPress = { pos ->
                                vm.openContextMenu(pos.x / density.density, pos.y / density.density)
                            }
                        )
                    }
            ) {
                val areaWidthDp = maxWidth.value
                val areaHeightDp = maxHeight.value

                // Desktop shortcut grid (flows vertically in columns like Windows 11)
                val desktopApps = remember { AppCatalog.builtInApps.filter { it.showOnDesktop } }
                DesktopIconGrid(
                    builtInApps = desktopApps,
                    installedSoftware = state.installedSoftware,
                    doubleTapToOpen = state.settings.doubleTapToOpen,
                    desktopText = glass.desktopText,
                    desktopTextShadow = glass.desktopTextShadow,
                    onLaunchApp = { vm.openApp(it) },
                    onLaunchSoftware = { vm.launchInstalledSoftware(it) },
                    onLongPressBg = { vm.openContextMenu(140f, 90f) }
                )

                // Floating multi-window layer (keyed by instanceId to preserve WebView/canvas state)
                state.windows.filter { !it.isMinimized }.forEach { win ->
                    key(win.instanceId) {
                        FloatingWindowFrame(
                            window = win,
                            isFocused = win.instanceId == state.focusedWindowId,
                            areaWidthDp = areaWidthDp,
                            areaHeightDp = areaHeightDp,
                            onFocus = { vm.focusWindow(win.instanceId) },
                            onMove = { x, y -> vm.moveWindow(win.instanceId, x, y, areaWidthDp, areaHeightDp) },
                            onResize = { w, h -> vm.resizeWindow(win.instanceId, w, h, areaWidthDp, areaHeightDp) },
                            onMinimize = { vm.minimizeWindow(win.instanceId) },
                            onSnap = { snap -> vm.setWindowSnap(win.instanceId, snap) },
                            onClose = { vm.closeWindow(win.instanceId) }
                        ) {
                            AppWindowContent(
                                window = win,
                                vm = vm,
                                rootView = rootView
                            )
                        }
                    }
                }

                // Active overlays
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.activeOverlay == ActiveOverlay.START_MENU,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    StartMenuOverlay(
                        userName = state.settings.userName,
                        installedSoftware = state.installedSoftware,
                        onLaunchApp = { vm.openApp(it) },
                        onLaunchSoftware = { vm.launchInstalledSoftware(it) },
                        onLock = { vm.lockScreen() },
                        onMinimizeAll = { vm.minimizeAllWindows() },
                        onOpenSettings = { vm.openApp(AppId.SETTINGS) },
                        onDismiss = { vm.closeOverlays() }
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = state.activeOverlay == ActiveOverlay.TASK_VIEW,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    TaskViewOverlay(
                        windows = state.windows,
                        onSelectWindow = { vm.focusWindow(it, restoreIfMinimized = true) },
                        onCloseWindow = { vm.closeWindow(it) },
                        onDismiss = { vm.closeOverlays() }
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = state.activeOverlay == ActiveOverlay.RUN_DIALOG,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    RunCommandOverlay(
                        onRun = { vm.runCommand(it) },
                        onDismiss = { vm.closeOverlays() }
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = state.activeOverlay == ActiveOverlay.QUICK_SETTINGS,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    QuickSettingsOverlay(
                        settings = state.settings,
                        onUpdateSettings = { vm.updateSettings(it) },
                        onOpenSettingsApp = { vm.openApp(AppId.SETTINGS) },
                        onDismiss = { vm.closeOverlays() }
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = state.activeOverlay == ActiveOverlay.NOTIFICATIONS,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    NotificationsFlyout(
                        notifications = state.notifications,
                        onClearAll = { vm.clearNotifications() },
                        onNotificationClick = { item ->
                            item.appId?.let { vm.openApp(it) }
                            vm.closeOverlays()
                        },
                        onDismiss = { vm.closeOverlays() }
                    )
                }

                if (state.showDesktopContextMenu) {
                    DesktopContextMenu(
                        xDp = state.contextMenuOffsetDp.first,
                        yDp = state.contextMenuOffsetDp.second,
                        onRefresh = { vm.bumpFsVersion(); vm.showToast("Desktop refreshed") },
                        onOpenTerminal = { vm.openApp(AppId.TERMINAL) },
                        onOpenExplorer = { vm.openApp(AppId.FILE_EXPLORER) },
                        onOpenSoftwareCenter = { vm.openApp(AppId.SOFTWARE_CENTER) },
                        onOpenSettings = { vm.openApp(AppId.SETTINGS) },
                        onToggleTheme = { vm.updateSettings { it.copy(darkTheme = !it.darkTheme) } },
                        onDismiss = { vm.dismissContextMenu() }
                    )
                }

                // Virtual mouse overlay
                if (state.settings.virtualMouseEnabled && !state.isLocked) {
                    VirtualMouseOverlay(
                        maxWidthDp = areaWidthDp,
                        maxHeightDp = areaHeightDp,
                        onClose = { vm.updateSettings { it.copy(virtualMouseEnabled = false) } }
                    )
                }

                // Transient toast pill
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.toastMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xE0141923),
                        modifier = Modifier.shadow(8.dp, RoundedCornerShape(50))
                    ) {
                        Text(
                            text = state.toastMessage.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // 3. Taskbar
            DesktopTaskbar(
                alignment = state.settings.taskbarAlignment,
                activeOverlay = state.activeOverlay,
                windows = state.windows,
                focusedWindowId = state.focusedWindowId,
                virtualMouseEnabled = state.settings.virtualMouseEnabled,
                telemetry = state.telemetry,
                notificationCount = state.notifications.size,
                onStartClick = { vm.toggleOverlay(ActiveOverlay.START_MENU) },
                onTaskViewClick = { vm.toggleOverlay(ActiveOverlay.TASK_VIEW) },
                onRunClick = { vm.toggleOverlay(ActiveOverlay.RUN_DIALOG) },
                onToggleVirtualMouse = {
                    vm.updateSettings { it.copy(virtualMouseEnabled = !it.virtualMouseEnabled) }
                },
                onPinnedAppClick = { vm.openApp(it) },
                onWindowClick = { vm.toggleMinimizeFromTaskbar(it) },
                onQuickSettingsClick = { vm.toggleOverlay(ActiveOverlay.QUICK_SETTINGS) },
                onNotificationsClick = { vm.toggleOverlay(ActiveOverlay.NOTIFICATIONS) }
            )
        }

        // 4. Brightness dimmer overlay (purely visual, never blocks touch)
        val dimAlpha = (1f - state.settings.brightness).coerceIn(0f, 0.65f)
        if (dimAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimAlpha))
            )
        }

        // 5. Lock Screen overlay
        AnimatedVisibility(
            visible = state.isLocked,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            LockScreenOverlay(
                userName = state.settings.userName,
                onUnlock = { vm.unlockScreen() }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DesktopIconGrid(
    builtInApps: List<com.example.core.model.BuiltInAppMeta>,
    installedSoftware: List<InstalledSoftware>,
    doubleTapToOpen: Boolean,
    desktopText: Color,
    desktopTextShadow: Color,
    onLaunchApp: (AppId) -> Unit,
    onLaunchSoftware: (InstalledSoftware) -> Unit,
    onLongPressBg: () -> Unit
) {
    LazyHorizontalGrid(
        rows = GridCells.Adaptive(minSize = 80.dp),
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentPadding = PaddingValues(10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(builtInApps, key = { it.id.name }) { app ->
            Column(
                modifier = Modifier
                    .width(78.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .combinedClickable(
                        onClick = { if (!doubleTapToOpen) onLaunchApp(app.id) },
                        onDoubleClick = { if (doubleTapToOpen) onLaunchApp(app.id) },
                        onLongClick = onLongPressBg
                    )
                    .padding(vertical = 6.dp, horizontal = 4.dp)
                    .testTag("desktop_icon_${app.id.name.lowercase()}"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = app.tint.copy(alpha = 0.24f),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = app.icon,
                            contentDescription = app.title,
                            tint = Color.White,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = app.shortTitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        shadow = Shadow(
                            color = desktopTextShadow,
                            offset = Offset(0f, 1.5f),
                            blurRadius = 4f
                        )
                    ),
                    color = desktopText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }

        items(installedSoftware, key = { "desk_sw_${it.id}" }) { sw ->
            val swColor = Color(sw.colorHex)
            Column(
                modifier = Modifier
                    .width(78.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .combinedClickable(
                        onClick = { if (!doubleTapToOpen) onLaunchSoftware(sw) },
                        onDoubleClick = { if (doubleTapToOpen) onLaunchSoftware(sw) },
                        onLongClick = onLongPressBg
                    )
                    .padding(vertical = 6.dp, horizontal = 4.dp)
                    .testTag("desktop_sw_${sw.id}"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = swColor.copy(alpha = 0.85f),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = sw.name.take(2).uppercase(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = sw.name,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        shadow = Shadow(
                            color = desktopTextShadow,
                            offset = Offset(0f, 1.5f),
                            blurRadius = 4f
                        )
                    ),
                    color = desktopText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
