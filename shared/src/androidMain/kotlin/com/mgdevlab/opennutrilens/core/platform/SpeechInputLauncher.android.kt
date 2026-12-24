package com.mgdevlab.opennutrilens.core.platform

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberSpeechInputLauncher(
    onResult: (transcript: String) -> Unit,
    onError: (SpeechInputError) -> Unit,
): SpeechInputLauncher {
    val context = LocalContext.current
    val currentOnResult by rememberUpdatedState(onResult)
    val currentOnError by rememberUpdatedState(onError)

    val isAvailable = remember(context) {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        intent.resolveActivity(context.packageManager) != null
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val transcript = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull { it.isNotBlank() }
            ?.trim()
        if (!transcript.isNullOrEmpty()) {
            currentOnResult(transcript)
        } else {
            currentOnError(SpeechInputError.NO_MATCH)
        }
    }

    return remember(isAvailable, speechLauncher) {
        object : SpeechInputLauncher {
            override val isAvailable: Boolean = isAvailable

            override fun launch(languageTag: String) {
                if (!isAvailable) {
                    currentOnError(SpeechInputError.NOT_AVAILABLE)
                    return
                }
                val speechLocale = toSpeechLocale(languageTag)
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, speechLocale)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, speechLocale)
                    putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
                }
                try {
                    speechLauncher.launch(intent)
                } catch (_: ActivityNotFoundException) {
                    currentOnError(SpeechInputError.NOT_AVAILABLE)
                } catch (_: Throwable) {
                    currentOnError(SpeechInputError.FAILED)
                }
            }
        }
    }
}

private fun toSpeechLocale(languageTag: String): String {
    val normalized = languageTag.trim().lowercase()
    return when {
        normalized.startsWith("hu") -> "hu-HU"
        normalized.startsWith("sk") -> "sk-SK"
        else -> "en-US"
    }
}
