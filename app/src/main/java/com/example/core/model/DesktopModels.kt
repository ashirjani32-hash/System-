package com.example.core.model

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R
import com.example.ui.theme.AccentColorOption

enum class AppId {
    THIS_PC,
    FILE_EXPLORER,
    SOFTWARE_CENTER,
    BROWSER,
    CODE_STUDIO,
    TERMINAL,
    WORDPAD,
    EXCEL_SHEETS,
    NOTEPAD,
    STICKY_NOTES,
    TASKS,
    MEDIA_PLAYER,
    PAINT,
    PHOTOS,
    SNIPPING_TOOL,
    CALCULATOR,
    CLOCK,
    TASK_MANAGER,
    MINESWEEPER,
    SETTINGS,
    RECYCLE_BIN,
    WEB_APP
}

enum class AppCategory(val label: String) {
    SYSTEM("System"),
    OFFICE("Office"),
    CODE_WEB("Code & Web"),
    MEDIA_ART("Media & Art"),
    TOOLS_GAME("Tools & Game")
}

enum class WallpaperOption(
    val id: String,
    val label: String,
    @DrawableRes val resId: Int,
    val isDarkArtwork: Boolean
) {
    SAPPHIRE_BLOOM("sapphire", "Sapphire Bloom", R.drawable.img_wallpaper_sapphire, true),
    NIGHT_AURORA("aurora", "Night Aurora", R.drawable.img_wallpaper_aurora, true),
    GLASS_HORIZON("horizon", "Glass Horizon", R.drawable.img_wallpaper_horizon, false),
    CUSTOM("custom", "Custom Photo", R.drawable.img_wallpaper_sapphire, true);

    companion object {
        fun fromId(id: String?): WallpaperOption =
            entries.firstOrNull { it.id == id } ?: SAPPHIRE_BLOOM
    }
}

enum class TaskbarAlignment(val id: String, val label: String) {
    CENTER("center", "Center"),
    LEFT("left", "Left");

    companion object {
        fun fromId(id: String?): TaskbarAlignment =
            entries.firstOrNull { it.id == id } ?: CENTER
    }
}

enum class SnapMode {
    NONE,
    LEFT,
    RIGHT,
    MAXIMIZED
}

@Immutable
data class BuiltInAppMeta(
    val id: AppId,
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val category: AppCategory,
    val icon: ImageVector,
    val tint: Color,
    val pinnedByDefault: Boolean = false,
    val showOnDesktop: Boolean = true,
    val runAliases: List<String> = emptyList()
)

@Immutable
data class InstalledSoftware(
    val id: String,
    val name: String,
    val description: String,
    val url: String,
    val category: String = "Web Tool",
    val isLocalOffline: Boolean = false,
    val colorHex: Long = 0xFF0067C0
)

@Immutable
data class WindowState(
    val instanceId: String,
    val appId: AppId,
    val title: String,
    val xDp: Float = 80f,
    val yDp: Float = 24f,
    val widthDp: Float = 600f,
    val heightDp: Float = 360f,
    val isMinimized: Boolean = false,
    val snapMode: SnapMode = SnapMode.NONE,
    val zIndex: Int = 1,
    val initialPath: String? = null,
    val initialUrl: String? = null,
    val softwareId: String? = null
)

@Immutable
data class DesktopSettings(
    val darkTheme: Boolean = true,
    val accent: AccentColorOption = AccentColorOption.WINDOWS_BLUE,
    val wallpaper: WallpaperOption = WallpaperOption.SAPPHIRE_BLOOM,
    val customWallpaperPath: String? = null,
    val taskbarAlignment: TaskbarAlignment = TaskbarAlignment.CENTER,
    val doubleTapToOpen: Boolean = false,
    val userName: String = "User",
    val virtualMouseEnabled: Boolean = false,
    val brightness: Float = 1.0f,
    val volume: Float = 0.7f,
    val wifiEnabled: Boolean = true,
    val bluetoothEnabled: Boolean = true
)

@Immutable
data class NotificationItem(
    val id: String,
    val title: String,
    val message: String,
    val timeLabel: String,
    val appId: AppId? = null
)

@Immutable
data class TelemetrySnapshot(
    val ramUsedBytes: Long = 0L,
    val ramTotalBytes: Long = 1L,
    val ramPercent: Int = 0,
    val storageUsedBytes: Long = 0L,
    val storageTotalBytes: Long = 1L,
    val storagePercent: Int = 0,
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val batteryTempC: Float = 28.0f,
    val batteryVoltageMv: Int = 4000,
    val networkConnected: Boolean = false,
    val networkType: String = "Offline",
    val cpuCores: Int = 4,
    val jvmUsedMb: Long = 0L,
    val jvmMaxMb: Long = 1L,
    val cpuEstimatePercent: Int = 12,
    val uptimeMillis: Long = 0L,
    val cpuHistory: List<Float> = emptyList(),
    val ramHistory: List<Float> = emptyList()
)

enum class ActiveOverlay {
    NONE,
    START_MENU,
    TASK_VIEW,
    RUN_DIALOG,
    QUICK_SETTINGS,
    NOTIFICATIONS
}

@Immutable
data class VirtualFileEntry(
    val name: String,
    val relativePath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val extension: String
)

@Immutable
data class ClipboardItem(
    val sourcePath: String,
    val isCut: Boolean
)
