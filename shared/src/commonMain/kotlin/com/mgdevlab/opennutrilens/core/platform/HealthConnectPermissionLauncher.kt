package com.mgdevlab.opennutrilens.core.platform

import androidx.compose.runtime.Composable

/** Platform-specific launcher for requesting Health Connect permissions. */
interface HealthConnectPermissionLauncher {
    fun requestPermissions(permissionStrings: Set<String>)
}

/** Remembers a platform [HealthConnectPermissionLauncher] invoking [onResult] with granted keys. */
@Composable
expect fun rememberHealthConnectPermissionLauncher(
    onResult: (grantedPermissionStrings: Set<String>) -> Unit,
): HealthConnectPermissionLauncher
