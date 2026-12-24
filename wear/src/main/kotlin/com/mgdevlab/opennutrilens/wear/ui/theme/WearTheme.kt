package com.mgdevlab.opennutrilens.wear.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import com.mgdevlab.opennutrilens.wear.data.protocol.WatchDefaults

@Immutable
data class WearPalette(
    val background: Color,
    val heroGlowTop: Color,
    val heroArcTrack: Color,
    val heroArcFill: Color,
    val heroCardTop: Color,
    val heroCardBottom: Color,
    val pillFill: Color,
    val pillBorder: Color,
    val actionSurface: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val onBackground: Color,
    val onSurfaceMuted: Color,
    val waterAccent: Color,
    val onWaterAccent: Color,
    val waterTrack: Color,
    val kcalAccent: Color,
    val proteinAccent: Color,
    val carbsAccent: Color,
    val fatAccent: Color,
    val syncedDot: Color,
    val syncingDot: Color,
    val outOfDateDot: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
)

// Default: Soft water-blue fading into true OLED black + exact OpenNutriLens macro colors
private val BasicOledPalette = WearPalette(
    background = Color(0xFF000000),
    heroGlowTop = Color(0xFF124D75),
    heroArcTrack = Color(0xFF165B8A),
    heroArcFill = Color(0xFF56CCF2),
    heroCardTop = Color(0xFF2884BA),
    heroCardBottom = Color(0xFF155175),
    pillFill = Color(0x551F4C69),
    pillBorder = Color(0x5598DCFA),
    actionSurface = Color(0xFF3C3F44),
    surface = Color(0xFF16181B),
    surfaceHigh = Color(0xFF262A30),
    onBackground = Color(0xFFFFFFFF),
    onSurfaceMuted = Color(0xFFC2D4E3),
    waterAccent = Color(0xFF56CCF2),
    onWaterAccent = Color(0xFF002333),
    waterTrack = Color(0xFF1B4563),
    // Exact OpenNutriLens app macro palette (Terracotta & Sage)
    kcalAccent = Color(0xFFE76F51),
    proteinAccent = Color(0xFF6AD8C9),
    carbsAccent = Color(0xFFE9C46A),
    fatAccent = Color(0xFFF4A261),
    syncedDot = Color(0xFF6AD8C9),
    syncingDot = Color(0xFFE9C46A),
    outOfDateDot = Color(0xFFE76F51),
    errorContainer = Color(0xFF3B1A1A),
    onErrorContainer = Color(0xFFFCA5A5),
)

// Mirrored from docs/design-system/tokens.json dark Terracotta & Sage palette
private val TerracottaSagePalette = WearPalette(
    background = Color(0xFF141312),
    heroGlowTop = Color(0xFF143E3A),
    heroArcTrack = Color(0xFF1B4F4A),
    heroArcFill = Color(0xFF6AD8C9),
    heroCardTop = Color(0xFF28756C),
    heroCardBottom = Color(0xFF123632),
    pillFill = Color(0x55183431),
    pillBorder = Color(0x448EE6D9),
    actionSurface = Color(0xFF383431),
    surface = Color(0xFF1F1D1B),
    surfaceHigh = Color(0xFF2B2825),
    onBackground = Color(0xFFF3EFEA),
    onSurfaceMuted = Color(0xFFABA39B),
    waterAccent = Color(0xFF6AD8C9),
    onWaterAccent = Color(0xFF003731),
    waterTrack = Color(0xFF22423E),
    kcalAccent = Color(0xFFE76F51),
    proteinAccent = Color(0xFF6AD8C9),
    carbsAccent = Color(0xFFE9C46A),
    fatAccent = Color(0xFFF4A261),
    syncedDot = Color(0xFF6AD8C9),
    syncingDot = Color(0xFFE9C46A),
    outOfDateDot = Color(0xFFE76F51),
    errorContainer = Color(0xFF4A2018),
    onErrorContainer = Color(0xFFFFB4A1),
)

val LocalWearPalette = staticCompositionLocalOf { BasicOledPalette }

@Composable
fun OpenNutriLensWearTheme(
    themeMode: String,
    content: @Composable () -> Unit,
) {
    val palette = if (themeMode == WatchDefaults.THEME_APP_THEME) {
        TerracottaSagePalette
    } else {
        BasicOledPalette
    }

    val colorScheme = ColorScheme(
        primary = palette.waterAccent,
        onPrimary = palette.onWaterAccent,
        secondary = palette.kcalAccent,
        onSecondary = palette.background,
        surfaceContainer = palette.surface,
        surfaceContainerHigh = palette.surfaceHigh,
        onSurface = palette.onBackground,
        onSurfaceVariant = palette.onSurfaceMuted,
        background = palette.background,
        onBackground = palette.onBackground,
    )

    CompositionLocalProvider(LocalWearPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}
