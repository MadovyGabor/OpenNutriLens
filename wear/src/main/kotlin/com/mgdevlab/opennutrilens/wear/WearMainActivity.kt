package com.mgdevlab.opennutrilens.wear

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.mgdevlab.opennutrilens.wear.ui.WearApp
import com.mgdevlab.opennutrilens.wear.ui.WearViewModel

class WearMainActivity : ComponentActivity() {

    private lateinit var viewModel: WearViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as WearApplication
        viewModel = WearViewModel(
            stateStore = app.stateStore,
            syncManager = app.syncManager,
        )
        handleLaunchExtras(intent)
        setContent {
            WearApp(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchExtras(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
    }

    private fun handleLaunchExtras(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_CONTAINER_PICKER, false) == true) {
            viewModel.onOpenContainerPicker()
        }
    }

    companion object {
        const val EXTRA_OPEN_CONTAINER_PICKER: String = "open_container_picker"
    }
}
