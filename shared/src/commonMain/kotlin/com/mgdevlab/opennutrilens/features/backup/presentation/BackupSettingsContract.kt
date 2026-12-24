package com.mgdevlab.opennutrilens.features.backup.presentation

import com.mgdevlab.opennutrilens.core.domain.preferences.AutoBackupFrequency
import com.mgdevlab.opennutrilens.core.domain.preferences.BackupAutoError
import com.mgdevlab.opennutrilens.core.domain.preferences.BackupKeyMode
import com.mgdevlab.opennutrilens.features.backup.domain.BackupExportArtifact
import com.mgdevlab.opennutrilens.features.backup.domain.BackupImportError
import com.mgdevlab.opennutrilens.features.backup.domain.BackupImportMode
import com.mgdevlab.opennutrilens.features.backup.domain.BackupImportPreview
import com.mgdevlab.opennutrilens.features.backup.domain.BackupImportResult
import com.mgdevlab.opennutrilens.features.backup.domain.PasswordValidationError

enum class BackupExportKind {
    BACKUP,
    CSV,
    KEY_TXT,
}

data class DecryptDialogState(
    val rawBytes: ByteArray,
    val passwordInput: String = "",
    val isPasswordVisible: Boolean = false,
    val isUnlocking: Boolean = false,
    val attemptedSavedKeyFailed: Boolean = false,
    val wrongPasswordError: Boolean = false,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DecryptDialogState) return false
        return passwordInput == other.passwordInput &&
            isPasswordVisible == other.isPasswordVisible &&
            isUnlocking == other.isUnlocking &&
            attemptedSavedKeyFailed == other.attemptedSavedKeyFailed &&
            wrongPasswordError == other.wrongPasswordError &&
            rawBytes.contentEquals(other.rawBytes)
    }

    override fun hashCode(): Int {
        var result = rawBytes.contentHashCode()
        result = 31 * result + passwordInput.hashCode()
        result = 31 * result + isPasswordVisible.hashCode()
        result = 31 * result + isUnlocking.hashCode()
        result = 31 * result + attemptedSavedKeyFailed.hashCode()
        result = 31 * result + wrongPasswordError.hashCode()
        return result
    }
}

data class BackupSettingsState(
    val isBusy: Boolean = false,
    val isAutoBackupRunning: Boolean = false,
    val encryptionEnabled: Boolean = false,
    val keyMode: BackupKeyMode = BackupKeyMode.GENERATED,
    val savedKey: String? = null,
    val isKeyRevealed: Boolean = false,
    val customPasswordInput: String = "",
    val isCustomPasswordVisible: Boolean = false,
    val rememberCustomPassword: Boolean = true,
    val customPasswordError: PasswordValidationError? = null,
    val autoBackupFrequency: AutoBackupFrequency = AutoBackupFrequency.OFF,
    val autoBackupFolderUri: String? = null,
    val autoBackupFolderDisplayName: String? = null,
    val lastManualBackupEpochMs: Long? = null,
    val lastAutoBackupEpochMs: Long? = null,
    val lastAutoBackupError: BackupAutoError? = null,
    val lastAutoBackupErrorEpochMs: Long? = null,
    val reminderIntervalDays: Int = 30,
    val isReminderSheetOpen: Boolean = false,
    val lastExportArtifact: BackupExportArtifact? = null,
    val isKeyExportWarningOpen: Boolean = false,
    val isRegenerateKeyConfirmOpen: Boolean = false,
    val decryptDialog: DecryptDialogState? = null,
    val importPreview: BackupImportPreview? = null,
    val selectedImportMode: BackupImportMode = BackupImportMode.MERGE,
    val restorePreferencesOnImport: Boolean = false,
    val isOverwriteConfirmOpen: Boolean = false,
    val importResult: BackupImportResult? = null,
    val isOnboardingCompleted: Boolean = false,
)

sealed interface BackupSettingsIntent {
    data object ExportBackupClicked : BackupSettingsIntent
    data object ExportCsvClicked : BackupSettingsIntent
    data object ImportBackupClicked : BackupSettingsIntent
    data class CreateDocumentResult(val uriString: String?) : BackupSettingsIntent
    data class OpenDocumentResult(val uriString: String?) : BackupSettingsIntent
    data object ShareLastExportClicked : BackupSettingsIntent

    data class EncryptionToggled(val enabled: Boolean) : BackupSettingsIntent
    data class KeyModeSelected(val mode: BackupKeyMode) : BackupSettingsIntent
    data object ToggleKeyVisibility : BackupSettingsIntent
    data object CopyKeyClicked : BackupSettingsIntent
    data object RequestSaveKeyTxt : BackupSettingsIntent
    data object DismissKeyExportWarning : BackupSettingsIntent
    data object ConfirmSaveKeyTxt : BackupSettingsIntent
    data object RequestRegenerateKey : BackupSettingsIntent
    data object DismissRegenerateKeyConfirm : BackupSettingsIntent
    data object ConfirmRegenerateKey : BackupSettingsIntent

    data class CustomPasswordChanged(val value: String) : BackupSettingsIntent
    data object ToggleCustomPasswordVisibility : BackupSettingsIntent
    data class RememberCustomPasswordToggled(val remember: Boolean) : BackupSettingsIntent
    data object SaveCustomPasswordClicked : BackupSettingsIntent

    data class AutoBackupFrequencySelected(val frequency: AutoBackupFrequency) : BackupSettingsIntent
    data object SelectAutoBackupFolderClicked : BackupSettingsIntent
    data class AutoBackupFolderSelected(val uriString: String?, val displayName: String?) : BackupSettingsIntent
    data object RunAutoBackupNowClicked : BackupSettingsIntent

    data object OpenReminderIntervalSheet : BackupSettingsIntent
    data object DismissReminderIntervalSheet : BackupSettingsIntent
    data class ReminderIntervalSelected(val days: Int) : BackupSettingsIntent

    data class DecryptPasswordChanged(val value: String) : BackupSettingsIntent
    data object ToggleDecryptPasswordVisibility : BackupSettingsIntent
    data object ConfirmDecryptUnlock : BackupSettingsIntent
    data object DismissDecryptDialog : BackupSettingsIntent

    data class ImportModeSelected(val mode: BackupImportMode) : BackupSettingsIntent
    data class RestorePreferencesToggled(val enabled: Boolean) : BackupSettingsIntent
    data object ConfirmImportPreview : BackupSettingsIntent
    data object DismissImportPreview : BackupSettingsIntent
    data object ConfirmOverwriteImport : BackupSettingsIntent
    data object DismissOverwriteConfirm : BackupSettingsIntent
    data object DismissImportResult : BackupSettingsIntent
}

enum class BackupFeedbackMessage {
    EXPORT_SUCCESS,
    CSV_EXPORT_SUCCESS,
    KEY_SAVED_TXT,
    KEY_COPIED,
    KEY_REGENERATED,
    PASSWORD_SAVED,
    PASSWORD_NOT_SAVED_AUTO_WARNING,
    EXPORT_FAILED,
    AUTO_BACKUP_SUCCESS,
    AUTO_BACKUP_FOLDER_SELECTED,
    SHARE_FAILED,
    MISSING_KEY_FOR_EXPORT,
}

sealed interface BackupSettingsEffect {
    data class LaunchCreateDocument(val fileName: String, val mimeType: String) : BackupSettingsEffect
    data object LaunchOpenDocument : BackupSettingsEffect
    data object LaunchSelectFolder : BackupSettingsEffect
    data class ShareArtifact(val artifact: BackupExportArtifact) : BackupSettingsEffect
    data class CopyToClipboard(val text: String) : BackupSettingsEffect
    data object RequestNotificationPermission : BackupSettingsEffect
    data class ShowMessage(val message: BackupFeedbackMessage) : BackupSettingsEffect
    data class ShowImportError(val error: BackupImportError) : BackupSettingsEffect
    data class ShowAutoBackupError(val error: BackupAutoError) : BackupSettingsEffect
}
