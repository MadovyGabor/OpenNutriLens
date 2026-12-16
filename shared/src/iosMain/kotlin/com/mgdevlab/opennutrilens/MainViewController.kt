package com.mgdevlab.opennutrilens

import androidx.compose.ui.window.ComposeUIViewController
import com.mgdevlab.opennutrilens.core.di.appModules
import org.koin.core.context.startKoin

private var isKoinStarted = false

fun MainViewController() = ComposeUIViewController {
    if (!isKoinStarted) {
        startKoin {
            modules(appModules())
        }
        isKoinStarted = true
    }
    App()
}
