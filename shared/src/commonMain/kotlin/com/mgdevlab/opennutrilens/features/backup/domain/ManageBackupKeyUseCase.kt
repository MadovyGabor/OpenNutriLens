package com.mgdevlab.opennutrilens.features.backup.domain

import com.mgdevlab.opennutrilens.core.platform.BackupCryptoBridge
import com.mgdevlab.opennutrilens.core.platform.SecureKeyStore

enum class PasswordValidationError {
    BLANK,
    MIN_LENGTH_8,
}

/** Manages encrypted-backup recovery keys and custom passwords inside hardware-backed [SecureKeyStore]. */
class ManageBackupKeyUseCase(
    private val secureKeyStore: SecureKeyStore,
    private val cryptoBridge: BackupCryptoBridge,
) {
    fun getSavedKey(): String? =
        secureKeyStore.getString(SecureKeyStore.BACKUP_ENCRYPTION_KEY)?.takeIf { it.isNotBlank() }

    fun hasSavedKey(): Boolean = getSavedKey() != null

    fun ensureGeneratedKey(): String {
        getSavedKey()?.let { return it }
        return regenerateKey()
    }

    fun regenerateKey(): String {
        val newKey = cryptoBridge.generateRecoveryKey()
        secureKeyStore.putString(SecureKeyStore.BACKUP_ENCRYPTION_KEY, newKey)
        return newKey
    }

    fun validateCustomPassword(password: String): PasswordValidationError? = when {
        password.isBlank() -> PasswordValidationError.BLANK
        password.length < MIN_PASSWORD_LENGTH -> PasswordValidationError.MIN_LENGTH_8
        else -> null
    }

    fun saveCustomPassword(password: String): PasswordValidationError? {
        val error = validateCustomPassword(password)
        if (error != null) return error
        secureKeyStore.putString(SecureKeyStore.BACKUP_ENCRYPTION_KEY, password)
        return null
    }

    fun clearSavedKey() {
        secureKeyStore.remove(SecureKeyStore.BACKUP_ENCRYPTION_KEY)
    }

    fun buildKeyExportText(key: String, exportedDateIso: String): String = buildString {
        appendLine("OpenNutriLens Backup Recovery Key")
        appendLine("Exported: $exportedDateIso")
        appendLine()
        appendLine("Recovery Key:")
        appendLine(key)
        appendLine()
        appendLine("IMPORTANT:")
        appendLine("- Store this file in a SEPARATE secure location (e.g., password manager or printed copy).")
        appendLine("- Do NOT save it in the same cloud folder as your backup files.")
        appendLine("- If you lose this key, encrypted backups cannot be recovered.")
    }

    companion object {
        const val MIN_PASSWORD_LENGTH: Int = 8
    }
}
