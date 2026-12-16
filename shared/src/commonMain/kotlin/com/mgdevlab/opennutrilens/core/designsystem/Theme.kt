package com.mgdevlab.opennutrilens.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

@Composable
fun OpenNutriLensTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val macroColors = if (darkTheme) DarkMacroColors else LightMacroColors
    val statusColors = if (darkTheme) DarkStatusColors else LightStatusColors
    val spacing = AppSpacing()

    CompositionLocalProvider(
        LocalMacroColors provides macroColors,
        LocalStatusColors provides statusColors,
        LocalAppSpacing provides spacing,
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

    val spacing: AppSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalAppSpacing.current
}
