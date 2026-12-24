package com.mgdevlab.opennutrilens

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.mgdevlab.opennutrilens.core.presentation.AppViewModel
import com.mgdevlab.opennutrilens.core.presentation.locale.reapplyAppLocale
import com.mgdevlab.opennutrilens.features.wear.data.PhoneWearSyncCoordinator
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : ComponentActivity() {

    private val appViewModel: AppViewModel by viewModel()
    private val phoneWearSyncCoordinator: PhoneWearSyncCoordinator by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        splashScreen.setKeepOnScreenCondition {
            !appViewModel.failed.value && !appViewModel.startReady.value
        }

        setContent {
            App(appViewModel = appViewModel)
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
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
