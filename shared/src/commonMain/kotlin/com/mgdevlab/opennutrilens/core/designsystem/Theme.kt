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

    CompositionLocalProvider(LocalMacroColors provides macroColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = OpenNutriLensTypography,
            content = content,
        )
    }
}

object OpenNutriLensTheme {
    val macroColors: MacroColors
        @Composable
        @ReadOnlyComposable
        get() = LocalMacroColors.current
}
