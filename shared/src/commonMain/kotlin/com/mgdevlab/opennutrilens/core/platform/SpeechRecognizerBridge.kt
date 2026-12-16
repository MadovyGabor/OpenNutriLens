package com.mgdevlab.opennutrilens.core.platform

/** Platform bridge for native speech-to-text dictation (RecognizerIntent on Android). */
interface SpeechRecognizerBridge {
    fun isAvailable(): Boolean
}
