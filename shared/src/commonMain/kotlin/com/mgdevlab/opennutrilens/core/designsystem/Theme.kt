package com.mgdevlab.opennutrilens.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import com.mgdevlab.opennutrilens.core.platform.rememberIsReducedMotionEnabled

@Composable
fun OpenNutriLensTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    reducedMotion: Boolean = rememberIsReducedMotionEnabled(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val macroColors = if (darkTheme) DarkMacroColors else LightMacroColors
    val statusColors = if (darkTheme) DarkStatusColors else LightStatusColors
    val overlayColors = if (darkTheme) DarkOverlayColors else LightOverlayColors
    val spacing = AppSpacing()
    val layout = AppLayout()
    val motion = AppMotion.forReducedMotion(reducedMotion)

    CompositionLocalProvider(
        LocalMacroColors provides macroColors,
        LocalStatusColors provides statusColors,
        LocalOverlayColors provides overlayColors,
        LocalAppSpacing provides spacing,
        LocalAppLayout provides layout,
        LocalAppMotion provides motion,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = OpenNutriLensTypography,
            shapes = OpenNutriLensShapes,
            content = content,
        )
    }
}

object OpenNutriLensTheme {
    val macroColors: MacroColors
        @Composable
        @ReadOnlyComposable
        get() = LocalMacroColors.current

    val statusColors: StatusColors
        @Composable
        @ReadOnlyComposable
        get() = LocalStatusColors.current

    val overlayColors: OverlayColors
        @Composable
        @ReadOnlyComposable
        get() = LocalOverlayColors.current

    val spacing: AppSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalAppSpacing.current

    val layout: AppLayout
        @Composable
        @ReadOnlyComposable
        get() = LocalAppLayout.current

    val motion: AppMotion
        @Composable
        @ReadOnlyComposable
        get() = LocalAppMotion.current
}
