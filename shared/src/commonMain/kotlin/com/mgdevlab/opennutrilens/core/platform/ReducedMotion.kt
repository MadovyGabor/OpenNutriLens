package com.mgdevlab.opennutrilens.core.platform

import androidx.compose.runtime.Composable

/**
 * Returns `true` when the host OS requests reduced / disabled UI animations.
 */
@Composable
expect fun rememberIsReducedMotionEnabled(): Boolean
