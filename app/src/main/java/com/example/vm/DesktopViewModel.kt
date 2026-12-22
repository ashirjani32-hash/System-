package com.example.vm

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import androidx.core.view.drawToBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.fs.WinPocketFS
import com.example.core.model.ActiveOverlay
import com.example.core.model.AppCatalog
import com.example.core.model.AppId
import com.example.core.model.ClipboardItem
import com.example.core.model.DesktopSettings
import com.example.core.model.InstalledSoftware
import com.example.core.model.NotificationItem
import com.example.core.model.SnapMode
import com.example.core.model.TelemetrySnapshot
import com.example.core.model.WallpaperOption
import com.example.core.model.WindowState
import com.example.core.settings.SettingsRepository
import com.example.core.telemetry.TelemetryMonitor
import com.example.core.ui.isSafeWebUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

const val MAX_OPEN_WINDOWS = 8

data class DesktopUiState(
    val settings: DesktopSettings = DesktopSettings(),
    val windows: List<WindowState> = emptyList(),
    val focusedWindowId: String? = null,
    val activeOverlay: ActiveOverlay = ActiveOverlay.NONE,
    val isLocked: Boolean = false,
    val showDesktopContextMenu: Boolean = false,
    val contextMenuOffsetDp: Pair<Float, Float> = 120f to 80f,
    val installedSoftware: List<InstalledSoftware> = emptyList(),
    val notifications: List<NotificationItem> = emptyList(),
    val telemetry: TelemetrySnapshot = TelemetrySnapshot(),
    val clipboard: ClipboardItem? = null,
    val fsVersion: Int = 0,
    val toastMessage: String? = null
)

class DesktopViewModel(application: Application) : AndroidViewModel(application) {
    val fs = WinPocketFS(application.applicationContext)
    private val settingsRepo = SettingsRepository(application.applicationContext)
    private val telemetryMonitor = TelemetryMonitor(application.applicationContext)

    private var nextZ = 1
    private var openCounter = 0

    private val _uiState = MutableStateFlow(
        DesktopUiState(
            settings = settingsRepo.load(),
            installedSoftware = fs.loadInstalledSoftware(),
            notifications = listOf(
                NotificationItem(
                    id = "welcome",
                    title = "WinPocket PC Ready",
                    message = "All 21 apps & Software Center are ready. Tap Start or Win+R to launch.",
                    timeLabel = currentTimeShort(),
                    appId = AppId.SOFTWARE_CENTER
                )
            )
        )
    )
    val uiState: StateFlow<DesktopUiState> = _uiState.asStateFlow()

    init {
        startTelemetryPolling()
    }

    private fun startTelemetryPolling() {
        viewModelScope.launch {
            while (isActive) {
                val count = _uiState.value.windows.size
                val snap = withContext(Dispatchers.Default) {
                    telemetryMonitor.poll(count)
                }
                _uiState.update { it.copy(telemetry = snap) }
                delay(2000L)
            }
        }
    }

    private fun currentTimeShort(): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    fun bumpFsVersion() {
        _uiState.update { it.copy(fsVersion = it.fsVersion + 1) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
        viewModelScope.launch {
            delay(2600L)
            _uiState.update { if (it.toastMessage == message) it.copy(toastMessage = null) else it }
        }
    }

    fun pushNotification(title: String, message: String, appId: AppId? = null) {
        val item = NotificationItem(
            id = UUID.randomUUID().toString(),
            title = title,
            message = message,
            timeLabel = currentTimeShort(),
            appId = appId
        )
        _uiState.update { state ->
            state.copy(notifications = (listOf(item) + state.notifications).take(15))
        }
    }

    fun clearNotifications() {
        _uiState.update { it.copy(notifications = emptyList()) }
    }

    fun dismissToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    // ---- Overlays & Shell ----
    fun toggleOverlay(overlay: ActiveOverlay) {
        _uiState.update { state ->
            state.copy(
                activeOverlay = if (state.activeOverlay == overlay) ActiveOverlay.NONE else overlay,
                showDesktopContextMenu = false
            )
        }
    }

    fun closeOverlays() {
        _uiState.update { it.copy(activeOverlay = ActiveOverlay.NONE, showDesktopContextMenu = false) }
    }

    fun openContextMenu(xDp: Float, yDp: Float) {
        _uiState.update {
            it.copy(
                showDesktopContextMenu = true,
                contextMenuOffsetDp = xDp to yDp,
                activeOverlay = ActiveOverlay.NONE
            )
        }
    }

    fun dismissContextMenu() {
        _uiState.update { it.copy(showDesktopContextMenu = false) }
    }

    fun lockScreen() {
        _uiState.update {
            it.copy(
                isLocked = true,
                activeOverlay = ActiveOverlay.NONE,
                showDesktopContextMenu = false
            )
        }
    }

    fun unlockScreen() {
        _uiState.update { it.copy(isLocked = false) }
    }

    fun minimizeAllWindows() {
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map { it.copy(isMinimized = true) },
                focusedWindowId = null,
                activeOverlay = ActiveOverlay.NONE
            )
        }
    }

    // ---- Window Manager ----
    fun openApp(
        appId: AppId,
        initialPath: String? = null,
        initialUrl: String? = null,
        customTitle: String? = null,
        softwareId: String? = null,
        forceNewInstance: Boolean = false
    ) {
        val state = _uiState.value
        val existing = if (!forceNewInstance && initialPath == null && initialUrl == null && softwareId == null) {
            state.windows.firstOrNull { it.appId == appId }
        } else if (softwareId != null) {
            state.windows.firstOrNull { it.softwareId == softwareId }
        } else null

        if (existing != null) {
            focusWindow(existing.instanceId, restoreIfMinimized = true)
            closeOverlays()
            return
        }

        if (state.windows.size >= MAX_OPEN_WINDOWS) {
            showToast("Max $MAX_OPEN_WINDOWS open windows reached. Close one first.")
            pushNotification("Window Limit", "Close an open window to keep performance smooth.")
            closeOverlays()
            return
        }

        val meta = AppCatalog.byId[appId]
        val title = customTitle ?: meta?.title ?: "App"
        val offsetStep = (openCounter++ % 6) * 18f
        val (defaultW, defaultH) = when (appId) {
            AppId.CALCULATOR -> 320f to 330f
            AppId.MINESWEEPER -> 390f to 330f
            AppId.CLOCK -> 440f to 300f
            AppId.SNIPPING_TOOL -> 420f to 280f
            AppId.STICKY_NOTES -> 500f to 310f
            AppId.TASKS -> 460f to 320f
            AppId.BROWSER, AppId.CODE_STUDIO, AppId.WEB_APP, AppId.SOFTWARE_CENTER -> 660f to 350f
            else -> 580f to 330f
        }
        val win = WindowState(
            instanceId = UUID.randomUUID().toString(),
            appId = appId,
            title = title,
            xDp = 56f + offsetStep,
            yDp = 12f + (offsetStep * 0.6f),
            widthDp = defaultW,
            heightDp = defaultH,
            isMinimized = false,
            snapMode = if (appId == AppId.WEB_APP || appId == AppId.BROWSER) SnapMode.MAXIMIZED else SnapMode.NONE,
            zIndex = ++nextZ,
            initialPath = initialPath,
            initialUrl = initialUrl,
            softwareId = softwareId
        )

        _uiState.update {
            it.copy(
                windows = it.windows + win,
                focusedWindowId = win.instanceId,
                activeOverlay = ActiveOverlay.NONE,
                showDesktopContextMenu = false
            )
        }
    }

    fun launchInstalledSoftware(sw: InstalledSoftware) {
        if (sw.isLocalOffline) {
            openApp(
                appId = AppId.WEB_APP,
                initialPath = sw.url,
                customTitle = sw.name,
                softwareId = sw.id
            )
        } else {
            openApp(
                appId = AppId.WEB_APP,
                initialUrl = sw.url,
                customTitle = sw.name,
                softwareId = sw.id
            )
        }
    }

    fun runCommand(rawCommand: String): Boolean {
        val cmd = rawCommand.trim()
        if (cmd.isEmpty()) return false
        val lower = cmd.lowercase()
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            if (isSafeWebUrl(cmd)) {
                openApp(AppId.BROWSER, initialUrl = cmd, forceNewInstance = true)
                return true
            }
            showToast("Only http:// and https:// URLs are allowed")
            return false
        }
        if (lower.startsWith("www.")) {
            openApp(AppId.BROWSER, initialUrl = "https://$cmd", forceNewInstance = true)
            return true
        }
        val app = AppCatalog.findByCommand(lower)
        if (app != null) {
            openApp(app.id)
            return true
        }
        val installed = _uiState.value.installedSoftware.firstOrNull {
            it.name.equals(cmd, ignoreCase = true) || it.id.equals(cmd, ignoreCase = true)
        }
        if (installed != null) {
            launchInstalledSoftware(installed)
            return true
        }
        showToast("Unknown command: $cmd")
        return false
    }

    fun focusWindow(instanceId: String, restoreIfMinimized: Boolean = true) {
        _uiState.update { state ->
            val exists = state.windows.any { it.instanceId == instanceId }
            if (!exists) return@update state
            val z = ++nextZ
            state.copy(
                windows = state.windows.map { w ->
                    if (w.instanceId == instanceId) {
                        w.copy(
                            zIndex = z,
                            isMinimized = if (restoreIfMinimized) false else w.isMinimized
                        )
                    } else w
                },
                focusedWindowId = instanceId,
                activeOverlay = ActiveOverlay.NONE,
                showDesktopContextMenu = false
            )
        }
    }

    fun minimizeWindow(instanceId: String) {
        _uiState.update { state ->
            val updated = state.windows.map { w ->
                if (w.instanceId == instanceId) w.copy(isMinimized = true) else w
            }
            val nextFocus = updated.filter { !it.isMinimized }.maxByOrNull { it.zIndex }?.instanceId
            state.copy(windows = updated, focusedWindowId = nextFocus)
        }
    }

    fun toggleMinimizeFromTaskbar(instanceId: String) {
        val state = _uiState.value
        val win = state.windows.firstOrNull { it.instanceId == instanceId } ?: return
        if (win.isMinimized) {
            focusWindow(instanceId, restoreIfMinimized = true)
        } else if (state.focusedWindowId == instanceId) {
            minimizeWindow(instanceId)
        } else {
            focusWindow(instanceId, restoreIfMinimized = true)
        }
    }

    fun closeWindow(instanceId: String) {
        _uiState.update { state ->
            val remaining = state.windows.filterNot { it.instanceId == instanceId }
            val nextFocus = remaining.filter { !it.isMinimized }.maxByOrNull { it.zIndex }?.instanceId
            state.copy(windows = remaining, focusedWindowId = nextFocus)
        }
    }

    fun setWindowSnap(instanceId: String, snap: SnapMode) {
        _uiState.update { state ->
            val z = ++nextZ
            state.copy(
                windows = state.windows.map { w ->
                    if (w.instanceId == instanceId) {
                        val nextSnap = if (w.snapMode == snap && snap != SnapMode.NONE) SnapMode.NONE else snap
                        w.copy(snapMode = nextSnap, zIndex = z, isMinimized = false)
                    } else w
                },
                focusedWindowId = instanceId
            )
        }
    }

    fun moveWindow(instanceId: String, newX: Float, newY: Float, maxW: Float, maxH: Float) {
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map { w ->
                    if (w.instanceId == instanceId && w.snapMode == SnapMode.NONE) {
                        val clampedX = newX.coerceIn(-w.widthDp + 110f, (maxW - 80f).coerceAtLeast(0f))
                        val clampedY = newY.coerceIn(0f, (maxH - 44f).coerceAtLeast(0f))
                        w.copy(xDp = clampedX, yDp = clampedY)
                    } else w
                }
            )
        }
    }

    fun resizeWindow(instanceId: String, newW: Float, newH: Float, maxW: Float, maxH: Float) {
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map { w ->
                    if (w.instanceId == instanceId && w.snapMode == SnapMode.NONE) {
                        w.copy(
                            widthDp = newW.coerceIn(260f, maxW.coerceAtLeast(280f)),
                            heightDp = newH.coerceIn(190f, maxH.coerceAtLeast(200f))
                        )
                    } else w
                }
            )
        }
    }

    fun openFileInAppropriateApp(relativePath: String) {
        val ext = relativePath.substringAfterLast('.', "").lowercase()
        when (ext) {
            "csv" -> openApp(AppId.EXCEL_SHEETS, initialPath = relativePath, forceNewInstance = true)
            "html", "htm", "py", "js", "css", "kt", "json", "xml" ->
                openApp(AppId.CODE_STUDIO, initialPath = relativePath, forceNewInstance = true)
            "jpg", "jpeg", "png", "webp" ->
                openApp(AppId.PHOTOS, initialPath = relativePath, forceNewInstance = false)
            "mp3", "wav", "m4a", "ogg", "flac" ->
                openApp(AppId.MEDIA_PLAYER, initialPath = relativePath, forceNewInstance = false)
            "md" -> openApp(AppId.WORDPAD, initialPath = relativePath, forceNewInstance = true)
            else -> openApp(AppId.NOTEPAD, initialPath = relativePath, forceNewInstance = true)
        }
    }

    // ---- Software Center ----
    fun installSoftware(software: InstalledSoftware) {
        val current = _uiState.value.installedSoftware
        if (current.any { it.id == software.id || (it.url == software.url && it.name == software.name) }) {
            showToast("${software.name} is already installed")
            return
        }
        val updated = current + software
        viewModelScope.launch(Dispatchers.IO) {
            fs.saveInstalledSoftware(updated)
        }
        _uiState.update { it.copy(installedSoftware = updated) }
        showToast("Installed ${software.name} to Desktop")
        pushNotification("Software Installed", "${software.name} added as a desktop shortcut.", AppId.SOFTWARE_CENTER)
    }

    fun uninstallSoftware(softwareId: String) {
        val target = _uiState.value.installedSoftware.firstOrNull { it.id == softwareId } ?: return
        val updated = _uiState.value.installedSoftware.filterNot { it.id == softwareId }
        viewModelScope.launch(Dispatchers.IO) {
            fs.saveInstalledSoftware(updated)
        }
        _uiState.update { state ->
            state.copy(
                installedSoftware = updated,
                windows = state.windows.filterNot { it.softwareId == softwareId }
            )
        }
        showToast("Uninstalled ${target.name}")
    }

    // ---- Clipboard ----
    fun setClipboard(sourcePath: String, isCut: Boolean) {
        _uiState.update { it.copy(clipboard = ClipboardItem(sourcePath, isCut)) }
        showToast((if (isCut) "Cut " else "Copied ") + sourcePath.substringAfterLast('/'))
    }

    fun pasteClipboard(targetFolder: String): Boolean {
        val clip = _uiState.value.clipboard ?: return false
        val ok = if (clip.isCut) {
            fs.move(clip.sourcePath, targetFolder)
        } else {
            fs.copy(clip.sourcePath, targetFolder)
        }
        if (ok) {
            if (clip.isCut) _uiState.update { it.copy(clipboard = null) }
            bumpFsVersion()
            showToast("Pasted to /${targetFolder.ifEmpty { "root" }}")
        } else {
            showToast("Paste failed")
        }
        return ok
    }

    // ---- Settings ----
    fun updateSettings(transform: (DesktopSettings) -> DesktopSettings) {
        val updated = transform(_uiState.value.settings)
        settingsRepo.save(updated)
        _uiState.update { it.copy(settings = updated) }
    }

    fun resetSettings() {
        val defaults = settingsRepo.reset()
        _uiState.update { it.copy(settings = defaults) }
        showToast("Restored default settings")
    }

    fun setWallpaperFromPicture(relativePath: String) {
        val absPath = fs.getAbsolutePath(relativePath)
        updateSettings {
            it.copy(
                wallpaper = WallpaperOption.CUSTOM,
                customWallpaperPath = absPath
            )
        }
        showToast("Wallpaper updated")
    }

    fun importCustomWallpaper(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { fs.saveCustomWallpaperFromUri(uri) }
            result.onSuccess { relPath ->
                setWallpaperFromPicture(relPath)
                bumpFsVersion()
            }.onFailure {
                showToast("Could not set wallpaper: ${it.message}")
            }
        }
    }

    fun captureDesktopScreenshot(rootView: View, onDone: (Result<String>) -> Unit) {
        viewModelScope.launch {
            val res = runCatching {
                val bmp: Bitmap = rootView.drawToBitmap(Bitmap.Config.ARGB_8888)
                withContext(Dispatchers.IO) {
                    val saved = fs.saveBitmapToPictures(bmp, "Snip").getOrThrow()
                    bmp.recycle()
                    saved
                }
            }
            res.onSuccess { relPath ->
                bumpFsVersion()
                showToast("Saved $relPath")
                pushNotification("Screenshot Saved", "Captured to $relPath", AppId.PHOTOS)
            }.onFailure {
                showToast("Capture failed: ${it.message}")
            }
            onDone(res)
        }
    }
}
