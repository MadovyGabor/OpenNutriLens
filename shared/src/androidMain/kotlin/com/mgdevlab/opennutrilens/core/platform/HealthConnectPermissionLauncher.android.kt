package com.mgdevlab.opennutrilens.core.platform

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.health.connect.client.PermissionController

@Composable
actual fun rememberHealthConnectPermissionLauncher(
    onResult: (grantedPermissionStrings: Set<String>) -> Unit,
): HealthConnectPermissionLauncher {
    val currentOnResult by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract(),
    ) { granted ->
        currentOnResult(granted)
    }
    return remember(launcher) {
        object : HealthConnectPermissionLauncher {
            override fun requestPermissions(permissionStrings: Set<String>) {
                if (permissionStrings.isEmpty()) {
                    currentOnResult(emptySet())
                    return
                }
                runCatching {
                    launcher.launch(permissionStrings)
                }.onFailure {
                    currentOnResult(emptySet())
                }
            }
        }
    }
}
