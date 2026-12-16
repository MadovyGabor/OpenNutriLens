package com.mgdevlab.opennutrilens.core.platform

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent

class AndroidSpeechRecognizerBridge(
    private val context: Context,
) : SpeechRecognizerBridge {
    override fun isAvailable(): Boolean {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        return context.packageManager.queryIntentActivities(
            intent,
            PackageManager.MATCH_DEFAULT_ONLY,
        ).isNotEmpty()
    }
}
