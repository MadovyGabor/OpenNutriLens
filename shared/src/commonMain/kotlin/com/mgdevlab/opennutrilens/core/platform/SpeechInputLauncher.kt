package com.mgdevlab.opennutrilens.core.platform

import androidx.compose.runtime.Composable

/** Error categories emitted by native speech-to-text dictation. */
enum class SpeechInputError {
    NOT_AVAILABLE,
    NO_MATCH,
    FAILED,
}

/** Platform bridge for launching native speech-to-text dictation. */
interface SpeechInputLauncher {
    val isAvailable: Boolean
    fun launch(languageTag: String)
}

/**
 * Remembers a platform-native [SpeechInputLauncher] (`RecognizerIntent` on Android) that returns
 * the recognized transcript via [onResult].
 */
@Composable
expect fun rememberSpeechInputLauncher(
    onResult: (transcript: String) -> Unit,
    onError: (SpeechInputError) -> Unit,
): SpeechInputLauncher
