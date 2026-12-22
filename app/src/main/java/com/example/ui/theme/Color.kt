package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class AccentColorOption(
    val id: String,
    val label: String,
    val primaryDark: Color,
    val primaryLight: Color,
    val containerDark: Color,
    val containerLight: Color
) {
    WINDOWS_BLUE(
        id = "blue",
        label = "Windows Blue",
        primaryDark = Color(0xFF60CDFF),
        primaryLight = Color(0xFF0067C0),
        containerDark = Color(0xFF003D73),
        containerLight = Color(0xFFD6E9FF)
    ),
    EMERALD(
        id = "emerald",
        label = "Emerald",
        primaryDark = Color(0xFF5EEAD4),
        primaryLight = Color(0xFF0D7C66),
        containerDark = Color(0xFF0A4036),
        containerLight = Color(0xFFCCF5EC)
    ),
    IRIS_VIOLET(
        id = "violet",
        label = "Iris Violet",
        primaryDark = Color(0xFFB4A0FF),
        primaryLight = Color(0xFF5B42C7),
        containerDark = Color(0xFF2D2266),
        containerLight = Color(0xFFE6E0FF)
    ),
    CORAL_ROSE(
        id = "coral",
        label = "Coral Rose",
        primaryDark = Color(0xFFFF8FA3),
        primaryLight = Color(0xFFC23B5B),
        containerDark = Color(0xFF5E1B2B),
        containerLight = Color(0xFFFFDCE3)
    ),
    AMBER_GOLD(
        id = "amber",
        label = "Amber Gold",
        primaryDark = Color(0xFFFFCA58),
        primaryLight = Color(0xFFB46900),
        containerDark = Color(0xFF573400),
        containerLight = Color(0xFFFFEBC2)
    );

    companion object {
        fun fromId(id: String?): AccentColorOption =
            entries.firstOrNull { it.id == id } ?: WINDOWS_BLUE
    }
}

val DarkSurfaceBase = Color(0xFF1A1E24)
val DarkSurfaceWindow = Color(0xEB20242C)
val DarkSurfaceElevated = Color(0xFF2B313C)
val DarkSurfaceHigh = Color(0xFF353C49)
val DarkBorderGlass = Color(0x38FFFFFF)
val DarkOnSurface = Color(0xFFF3F6FA)
val DarkOnSurfaceMuted = Color(0xFFB0B8C5)

val LightSurfaceBase = Color(0xFFF2F5FA)
val LightSurfaceWindow = Color(0xEAF7F9FC)
val LightSurfaceElevated = Color(0xFFFFFFFF)
val LightSurfaceHigh = Color(0xFFE5EAF2)
val LightBorderGlass = Color(0x220F172A)
val LightOnSurface = Color(0xFF131924)
val LightOnSurfaceMuted = Color(0xFF526071)

val WinSuccess = Color(0xFF22C55E)
val WinWarning = Color(0xFFF59E0B)
val WinDanger = Color(0xFFE81123)
val WinInfo = Color(0xFF38BDF8)
