package com.mgdevlab.opennutrilens.core.platform

/**
 * Hardware-backed encrypted key-value storage for sensitive BYOK API keys.
 */
interface SecureKeyStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)

    companion object {
        const val GEMINI_API_KEY = "gemini_api_key"
        const val BACKUP_ENCRYPTION_KEY = "backup_encryption_key"
    }
}
