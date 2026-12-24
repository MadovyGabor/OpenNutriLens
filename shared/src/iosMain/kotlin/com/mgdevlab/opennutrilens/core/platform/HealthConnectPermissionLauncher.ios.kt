package com.mgdevlab.opennutrilens.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberHealthConnectPermissionLauncher(
    onResult: (grantedPermissionStrings: Set<String>) -> Unit,
): HealthConnectPermissionLauncher = remember(onResult) {
    object : HealthConnectPermissionLauncher {
        override fun requestPermissions(permissionStrings: Set<String>) {
            onResult(emptySet())
        }
    }
}
