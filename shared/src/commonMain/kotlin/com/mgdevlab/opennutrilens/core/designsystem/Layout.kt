package com.mgdevlab.opennutrilens.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Responsive breakpoints, maximum widths, touch targets, icon sizes, and border tokens
 * mirrored 1:1 from `docs/design-system/tokens.json` (`layout`).
 */
@Immutable
data class AppLayout(
    val compactMaxWidth: Dp = 600.dp,
    val mediumMaxWidth: Dp = 840.dp,
    val maxContentWidth: Dp = 600.dp,
    val maxDialogWidth: Dp = 480.dp,
    val touchTargetMin: Dp = 48.dp,
    val buttonHeight: Dp = 52.dp,
    val inputHeight: Dp = 52.dp,
    val chipHeight: Dp = 36.dp,
    val pillHeight: Dp = 40.dp,
    val iconSm: Dp = 16.dp,
    val iconMd: Dp = 20.dp,
    val iconLg: Dp = 24.dp,
    val progressBarHeight: Dp = 8.dp,
    val borderHairline: Dp = 1.dp,
    val borderSelected: Dp = 2.dp,
)

val LocalAppLayout = staticCompositionLocalOf { AppLayout() }
