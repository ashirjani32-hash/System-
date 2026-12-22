package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class WinGlassTokens(
    val isDark: Boolean,
    val taskbarBg: Color,
    val windowBg: Color,
    val windowTitleBarBg: Color,
    val windowBorder: Color,
    val windowBorderActive: Color,
    val panelBg: Color,
    val cardBg: Color,
    val chipBg: Color,
    val divider: Color,
    val desktopText: Color,
    val desktopTextShadow: Color,
    val terminalBg: Color,
    val terminalFg: Color
)

val LocalWinGlass = staticCompositionLocalOf {
    WinGlassTokens(
        isDark = true,
        taskbarBg = Color(0xD9161A22),
        windowBg = DarkSurfaceWindow,
        windowTitleBarBg = Color(0xF01C212A),
        windowBorder = DarkBorderGlass,
        windowBorderActive = Color(0x7060CDFF),
        panelBg = Color(0xE81C212B),
        cardBg = Color(0x22FFFFFF),
        chipBg = Color(0x1FFFFFFF),
        divider = Color(0x22FFFFFF),
        desktopText = Color.White,
        desktopTextShadow = Color(0xCC000000),
        terminalBg = Color(0xFF0C1018),
        terminalFg = Color(0xFFE5EDF8)
    )
}

val WinPocketShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp)
)

@Composable
fun WinPocketTheme(
    darkTheme: Boolean = true,
    accent: AccentColorOption = AccentColorOption.WINDOWS_BLUE,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accent.primaryDark,
            onPrimary = Color(0xFF041724),
            primaryContainer = accent.containerDark,
            onPrimaryContainer = Color(0xFFEAF5FF),
            secondary = accent.primaryDark.copy(alpha = 0.85f),
            onSecondary = Color(0xFF041724),
            secondaryContainer = DarkSurfaceHigh,
            onSecondaryContainer = DarkOnSurface,
            background = DarkSurfaceBase,
            onBackground = DarkOnSurface,
            surface = DarkSurfaceElevated,
            onSurface = DarkOnSurface,
            surfaceVariant = DarkSurfaceHigh,
            onSurfaceVariant = DarkOnSurfaceMuted,
            outline = Color(0x45FFFFFF),
            outlineVariant = Color(0x22FFFFFF),
            error = WinDanger,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = accent.primaryLight,
            onPrimary = Color.White,
            primaryContainer = accent.containerLight,
            onPrimaryContainer = Color(0xFF091B2D),
            secondary = accent.primaryLight.copy(alpha = 0.85f),
            onSecondary = Color.White,
            secondaryContainer = LightSurfaceHigh,
            onSecondaryContainer = LightOnSurface,
            background = LightSurfaceBase,
            onBackground = LightOnSurface,
            surface = LightSurfaceElevated,
            onSurface = LightOnSurface,
            surfaceVariant = LightSurfaceHigh,
            onSurfaceVariant = LightOnSurfaceMuted,
            outline = Color(0x380F172A),
            outlineVariant = Color(0x1C0F172A),
            error = WinDanger,
            onError = Color.White
        )
    }

    val glass = if (darkTheme) {
        WinGlassTokens(
            isDark = true,
            taskbarBg = Color(0xD9151921),
            windowBg = Color(0xEC1F242D),
            windowTitleBarBg = Color(0xF5191D25),
            windowBorder = Color(0x33FFFFFF),
            windowBorderActive = accent.primaryDark.copy(alpha = 0.65f),
            panelBg = Color(0xEB1B202A),
            cardBg = Color(0x1FFFFFFF),
            chipBg = Color(0x26FFFFFF),
            divider = Color(0x22FFFFFF),
            desktopText = Color.White,
            desktopTextShadow = Color(0xD8000000),
            terminalBg = Color(0xFF0B1018),
            terminalFg = Color(0xFFE6EDF7)
        )
    } else {
        WinGlassTokens(
            isDark = false,
            taskbarBg = Color(0xDCEEF3FA),
            windowBg = Color(0xEEF7F9FC),
            windowTitleBarBg = Color(0xF5EBF0F7),
            windowBorder = Color(0x260F172A),
            windowBorderActive = accent.primaryLight.copy(alpha = 0.55f),
            panelBg = Color(0xEEF2F6FB),
            cardBg = Color(0xA6FFFFFF),
            chipBg = Color(0x180F172A),
            divider = Color(0x1A0F172A),
            desktopText = Color.White,
            desktopTextShadow = Color(0xCC0A1628),
            terminalBg = Color(0xFF0F1724),
            terminalFg = Color(0xFFE6EDF7)
        )
    }

    CompositionLocalProvider(LocalWinGlass provides glass) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WinPocketTypography,
            shapes = WinPocketShapes,
            content = content
        )
    }
}
