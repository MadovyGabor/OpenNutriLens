package com.mgdevlab.opennutrilens.core.platform

/**
 * Hardware-backed encrypted key-value storage for sensitive BYOK API keys.
 */
interface SecureKeyStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
}
