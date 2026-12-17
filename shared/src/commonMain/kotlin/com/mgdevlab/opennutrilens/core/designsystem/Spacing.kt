package com.mgdevlab.opennutrilens.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 8dp spatial grid tokens and minimum Fitts's Law touch-target dimensions for OpenNutriLens.
 */
@Immutable
data class AppSpacing(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val section: Dp = 20.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
    val touchTargetMin: Dp = 48.dp,
    val buttonHeight: Dp = 52.dp,
)

val LocalAppSpacing = staticCompositionLocalOf { AppSpacing() }
