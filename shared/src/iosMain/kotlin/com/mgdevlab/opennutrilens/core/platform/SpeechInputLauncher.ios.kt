package com.mgdevlab.opennutrilens.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberSpeechInputLauncher(
    onResult: (transcript: String) -> Unit,
    onError: (SpeechInputError) -> Unit,
): SpeechInputLauncher = remember {
    object : SpeechInputLauncher {
        override val isAvailable: Boolean = false
        override fun launch(languageTag: String) = onError(SpeechInputError.NOT_AVAILABLE)
    }
}
