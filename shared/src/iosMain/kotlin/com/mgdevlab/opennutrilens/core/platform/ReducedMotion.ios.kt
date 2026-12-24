package com.mgdevlab.opennutrilens.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

@Composable
actual fun rememberIsReducedMotionEnabled(): Boolean {
    return remember { UIAccessibilityIsReduceMotionEnabled() }
}
