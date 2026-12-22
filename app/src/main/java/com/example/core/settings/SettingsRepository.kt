package com.example.core.settings

import android.content.Context
import com.example.core.model.DesktopSettings
import com.example.core.model.TaskbarAlignment
import com.example.core.model.WallpaperOption
import com.example.ui.theme.AccentColorOption

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("winpocket_prefs", Context.MODE_PRIVATE)

    fun load(): DesktopSettings = DesktopSettings(
        darkTheme = prefs.getBoolean("dark_theme", true),
        accent = AccentColorOption.fromId(prefs.getString("accent_id", "blue")),
        wallpaper = WallpaperOption.fromId(prefs.getString("wallpaper_id", "sapphire")),
        customWallpaperPath = prefs.getString("custom_wallpaper_path", null),
        taskbarAlignment = TaskbarAlignment.fromId(prefs.getString("taskbar_align", "center")),
        doubleTapToOpen = prefs.getBoolean("double_tap_open", false),
        userName = prefs.getString("user_name", "User")?.ifBlank { "User" } ?: "User",
        virtualMouseEnabled = prefs.getBoolean("virtual_mouse", false),
        brightness = prefs.getFloat("brightness", 1.0f).coerceIn(0.35f, 1.0f),
        volume = prefs.getFloat("volume", 0.7f).coerceIn(0f, 1f),
        wifiEnabled = prefs.getBoolean("wifi_enabled", true),
        bluetoothEnabled = prefs.getBoolean("bluetooth_enabled", true)
    )

    fun save(settings: DesktopSettings) {
        prefs.edit()
            .putBoolean("dark_theme", settings.darkTheme)
            .putString("accent_id", settings.accent.id)
            .putString("wallpaper_id", settings.wallpaper.id)
            .putString("custom_wallpaper_path", settings.customWallpaperPath)
            .putString("taskbar_align", settings.taskbarAlignment.id)
            .putBoolean("double_tap_open", settings.doubleTapToOpen)
            .putString("user_name", settings.userName)
            .putBoolean("virtual_mouse", settings.virtualMouseEnabled)
            .putFloat("brightness", settings.brightness)
            .putFloat("volume", settings.volume)
            .putBoolean("wifi_enabled", settings.wifiEnabled)
            .putBoolean("bluetooth_enabled", settings.bluetoothEnabled)
            .apply()
    }

    fun reset(): DesktopSettings {
        val defaults = DesktopSettings()
        prefs.edit().clear().apply()
        save(defaults)
        return defaults
    }
}
