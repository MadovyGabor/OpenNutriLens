package com.mgdevlab.opennutrilens

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.mgdevlab.opennutrilens.core.platform.EXTRA_OPEN_BACKUP_SETTINGS
import com.mgdevlab.opennutrilens.core.presentation.AppViewModel
import com.mgdevlab.opennutrilens.core.presentation.locale.reapplyAppLocale
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncGateway
import com.mgdevlab.opennutrilens.features.wear.data.PhoneWearSyncCoordinator
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : ComponentActivity() {

    private val appViewModel: AppViewModel by viewModel()
    private val phoneWearSyncCoordinator: PhoneWearSyncCoordinator by inject()
    private val healthConnectSyncGateway: HealthConnectSyncGateway by inject()
    private var showHealthConnectRationale by mutableStateOf(false)
    private var openBackupSettingsRequested by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        showHealthConnectRationale = isHealthConnectRationaleIntent(intent)
        openBackupSettingsRequested = isOpenBackupSettingsIntent(intent)

        splashScreen.setKeepOnScreenCondition {
            !appViewModel.failed.value && !appViewModel.startReady.value
        }

        setContent {
            App(
                appViewModel = appViewModel,
                showHealthConnectRationale = showHealthConnectRationale,
                onDismissHealthConnectRationale = { showHealthConnectRationale = false },
                openBackupSettingsRequested = openBackupSettingsRequested,
                onConsumeOpenBackupSettings = { openBackupSettingsRequested = false },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (isHealthConnectRationaleIntent(intent)) {
            showHealthConnectRationale = true
        }
        if (isOpenBackupSettingsIntent(intent)) {
            openBackupSettingsRequested = true
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        reapplyAppLocale()
    }

    override fun onResume() {
        super.onResume()
        reapplyAppLocale()
        phoneWearSyncCoordinator.onAppResumed()
        healthConnectSyncGateway.triggerForegroundSync()
    }

    private fun isHealthConnectRationaleIntent(intent: Intent?): Boolean {
        val action = intent?.action ?: return false
        return action == "androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE" ||
            action == "android.intent.action.VIEW_PERMISSION_USAGE"
    }

    private fun isOpenBackupSettingsIntent(intent: Intent?): Boolean =
        intent?.getBooleanExtra(EXTRA_OPEN_BACKUP_SETTINGS, false) == true
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
