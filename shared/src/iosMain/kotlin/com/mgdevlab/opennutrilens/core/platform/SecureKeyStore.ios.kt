package com.mgdevlab.opennutrilens.core.platform

import platform.Foundation.NSUserDefaults

class IosSecureKeyStore : SecureKeyStore {
    private val defaults = NSUserDefaults.standardUserDefaults

    override fun getString(key: String): String? = defaults.stringForKey(KEY_PREFIX + key)

    override fun putString(key: String, value: String) {
        defaults.setObject(value, forKey = KEY_PREFIX + key)
    }

    override fun remove(key: String) {
        defaults.removeObjectForKey(KEY_PREFIX + key)
    }

    private companion object {
        const val KEY_PREFIX = "opennutrilens_"
    }
}
