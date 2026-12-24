package com.mgdevlab.opennutrilens.features.backup.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.domain.preferences.AutoBackupFrequency
import com.mgdevlab.opennutrilens.core.domain.preferences.BackupKeyMode
import com.mgdevlab.opennutrilens.core.platform.BackupFileBridge
import com.mgdevlab.opennutrilens.core.platform.BackupIoResult
import com.mgdevlab.opennutrilens.features.backup.domain.AutoBackupRunResult
import com.mgdevlab.opennutrilens.features.backup.domain.BackupExportArtifact
import com.mgdevlab.opennutrilens.features.backup.domain.BackupImportMode
import com.mgdevlab.opennutrilens.features.backup.domain.ExecuteBackupImportUseCase
import com.mgdevlab.opennutrilens.features.backup.domain.ExportBackupResult
import com.mgdevlab.opennutrilens.features.backup.domain.ExportBackupUseCase
import com.mgdevlab.opennutrilens.features.backup.domain.ExportCsvUseCase
import com.mgdevlab.opennutrilens.features.backup.domain.ManageBackupKeyUseCase
import com.mgdevlab.opennutrilens.features.backup.domain.PrepareBackupImportResult
import com.mgdevlab.opennutrilens.features.backup.domain.PrepareBackupImportUseCase
import com.mgdevlab.opennutrilens.features.backup.domain.RunAutoBackupUseCase
import com.mgdevlab.opennutrilens.core.platform.BackupSchedulerBridge
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class BackupSettingsViewModel(
    private val appPreferencesRepository: AppPreferencesRepository,
    private val manageBackupKeyUseCase: ManageBackupKeyUseCase,
    private val exportBackupUseCase: ExportBackupUseCase,
    private val exportCsvUseCase: ExportCsvUseCase,
    private val prepareBackupImportUseCase: PrepareBackupImportUseCase,
    private val executeBackupImportUseCase: ExecuteBackupImportUseCase,
    private val runAutoBackupUseCase: RunAutoBackupUseCase,
    private val backupFileBridge: BackupFileBridge,
    private val backupSchedulerBridge: BackupSchedulerBridge,
    private val clockEpochMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : ViewModel() {

    private val _state = MutableStateFlow(
        BackupSettingsState(
            savedKey = manageBackupKeyUseCase.getSavedKey(),
        ),
    )
    val state: StateFlow<BackupSettingsState> = _state.asStateFlow()

    private val _effects = Channel<BackupSettingsEffect>(Channel.BUFFERED)
    val effects: Flow<BackupSettingsEffect> = _effects.receiveAsFlow()

    private var pendingExportKind: BackupExportKind? = null
    private var pendingExportArtifact: BackupExportArtifact? = null

    init {
        viewModelScope.launch {
            appPreferencesRepository.observePreferences().collect { prefs ->
                _state.update { current ->
                    current.copy(
                        encryptionEnabled = prefs.backupEncryptionEnabled,
                        keyMode = prefs.backupKeyMode,
                        savedKey = manageBackupKeyUseCase.getSavedKey(),
                        autoBackupFrequency = prefs.backupAutoFrequency,
                        autoBackupFolderUri = prefs.backupAutoFolderUri,
                        autoBackupFolderDisplayName = prefs.backupAutoFolderDisplayName,
                        lastManualBackupEpochMs = prefs.backupLastManualEpochMs,
                        lastAutoBackupEpochMs = prefs.backupLastAutoEpochMs,
                        lastAutoBackupError = prefs.backupLastAutoErrorCode,
                        lastAutoBackupErrorEpochMs = prefs.backupLastAutoErrorEpochMs,
                        reminderIntervalDays = prefs.backupReminderIntervalDays,
                        isOnboardingCompleted = prefs.isOnboardingCompleted,
                    )
                }
            }
        }
    }

    fun onIntent(intent: BackupSettingsIntent) {
        when (intent) {
            BackupSettingsIntent.ExportBackupClicked -> prepareBackupExport()
            BackupSettingsIntent.ExportCsvClicked -> prepareCsvExport()
            BackupSettingsIntent.ImportBackupClicked -> {
                viewModelScope.launch { _effects.send(BackupSettingsEffect.LaunchOpenDocument) }
            }
            is BackupSettingsIntent.CreateDocumentResult -> handleCreateDocumentResult(intent.uriString)
            is BackupSettingsIntent.OpenDocumentResult -> handleOpenDocumentResult(intent.uriString)
            BackupSettingsIntent.ShareLastExportClicked -> handleShareLastExport()

            is BackupSettingsIntent.EncryptionToggled -> handleEncryptionToggled(intent.enabled)
            is BackupSettingsIntent.KeyModeSelected -> handleKeyModeSelected(intent.mode)
            BackupSettingsIntent.ToggleKeyVisibility -> {
                _state.update { it.copy(isKeyRevealed = !it.isKeyRevealed) }
            }
            BackupSettingsIntent.CopyKeyClicked -> handleCopyKey()
            BackupSettingsIntent.RequestSaveKeyTxt -> {
                _state.update { it.copy(isKeyExportWarningOpen = true) }
            }
            BackupSettingsIntent.DismissKeyExportWarning -> {
                _state.update { it.copy(isKeyExportWarningOpen = false) }
            }
            BackupSettingsIntent.ConfirmSaveKeyTxt -> handleConfirmSaveKeyTxt()
            BackupSettingsIntent.RequestRegenerateKey -> {
                _state.update { it.copy(isRegenerateKeyConfirmOpen = true) }
            }
            BackupSettingsIntent.DismissRegenerateKeyConfirm -> {
                _state.update { it.copy(isRegenerateKeyConfirmOpen = false) }
            }
            BackupSettingsIntent.ConfirmRegenerateKey -> handleRegenerateKey()

            is BackupSettingsIntent.CustomPasswordChanged -> {
                _state.update {
                    it.copy(
                        customPasswordInput = intent.value,
                        customPasswordError = null,
                    )
                }
            }
            BackupSettingsIntent.ToggleCustomPasswordVisibility -> {
                _state.update { it.copy(isCustomPasswordVisible = !it.isCustomPasswordVisible) }
            }
            is BackupSettingsIntent.RememberCustomPasswordToggled -> handleRememberPasswordToggle(intent.remember)
            BackupSettingsIntent.SaveCustomPasswordClicked -> handleSaveCustomPassword()

            is BackupSettingsIntent.AutoBackupFrequencySelected -> handleAutoBackupFrequency(intent.frequency)
            BackupSettingsIntent.SelectAutoBackupFolderClicked -> {
                viewModelScope.launch { _effects.send(BackupSettingsEffect.LaunchSelectFolder) }
            }
            is BackupSettingsIntent.AutoBackupFolderSelected -> handleFolderSelected(
                intent.uriString,
                intent.displayName,
            )
            BackupSettingsIntent.RunAutoBackupNowClicked -> handleRunAutoBackupNow()

            BackupSettingsIntent.OpenReminderIntervalSheet -> {
                _state.update { it.copy(isReminderSheetOpen = true) }
            }
            BackupSettingsIntent.DismissReminderIntervalSheet -> {
                _state.update { it.copy(isReminderSheetOpen = false) }
            }
            is BackupSettingsIntent.ReminderIntervalSelected -> handleReminderIntervalSelected(intent.days)

            is BackupSettingsIntent.DecryptPasswordChanged -> {
                _state.update { current ->
                    current.copy(
                        decryptDialog = current.decryptDialog?.copy(
                            passwordInput = intent.value,
                            wrongPasswordError = false,
                        ),
                    )
                }
            }
            BackupSettingsIntent.ToggleDecryptPasswordVisibility -> {
                _state.update { current ->
                    current.copy(
                        decryptDialog = current.decryptDialog?.copy(
                            isPasswordVisible = !current.decryptDialog.isPasswordVisible,
                        ),
                    )
                }
            }
            BackupSettingsIntent.ConfirmDecryptUnlock -> handleConfirmDecryptUnlock()
            BackupSettingsIntent.DismissDecryptDialog -> {
                _state.update { it.copy(decryptDialog = null) }
            }

            is BackupSettingsIntent.ImportModeSelected -> {
                _state.update { current ->
                    current.copy(
                        selectedImportMode = intent.mode,
                        restorePreferencesOnImport = when (intent.mode) {
                            BackupImportMode.FULL_OVERWRITE -> true
                            BackupImportMode.MERGE -> !current.isOnboardingCompleted
                        },
                    )
                }
            }
            is BackupSettingsIntent.RestorePreferencesToggled -> {
                _state.update { it.copy(restorePreferencesOnImport = intent.enabled) }
            }
            BackupSettingsIntent.ConfirmImportPreview -> handleConfirmImportPreview()
            BackupSettingsIntent.DismissImportPreview -> {
                _state.update { it.copy(importPreview = null, isOverwriteConfirmOpen = false) }
            }
            BackupSettingsIntent.ConfirmOverwriteImport -> executeImport(BackupImportMode.FULL_OVERWRITE)
            BackupSettingsIntent.DismissOverwriteConfirm -> {
                _state.update { it.copy(isOverwriteConfirmOpen = false) }
            }
            BackupSettingsIntent.DismissImportResult -> {
                _state.update { it.copy(importResult = null) }
            }
        }
    }

    private fun prepareBackupExport() {
        val snapshot = _state.value
        if (snapshot.isBusy) return
        val encrypted = snapshot.encryptionEnabled
        val password = if (encrypted) {
            if (snapshot.keyMode == BackupKeyMode.CUSTOM && !snapshot.rememberCustomPassword) {
                snapshot.customPasswordInput.takeIf { it.isNotBlank() }
            } else {
                manageBackupKeyUseCase.getSavedKey()
                    ?: if (snapshot.keyMode == BackupKeyMode.GENERATED) {
                        manageBackupKeyUseCase.ensureGeneratedKey()
                    } else {
                        null
                    }
            }
        } else {
            null
        }
        if (encrypted && password.isNullOrBlank()) {
            viewModelScope.launch {
                _effects.send(BackupSettingsEffect.ShowMessage(BackupFeedbackMessage.MISSING_KEY_FOR_EXPORT))
            }
            return
        }

        _state.update { it.copy(isBusy = true, savedKey = manageBackupKeyUseCase.getSavedKey()) }
        viewModelScope.launch {
            when (val result = exportBackupUseCase(encrypted = encrypted, password = password)) {
                is ExportBackupResult.Success -> {
                    pendingExportKind = BackupExportKind.BACKUP
                    pendingExportArtifact = result.artifact
                    _state.update { it.copy(isBusy = false) }
                    _effects.send(
                        BackupSettingsEffect.LaunchCreateDocument(
                            fileName = result.artifact.fileName,
                            mimeType = result.artifact.mimeType,
                        ),
                    )
                }
                is ExportBackupResult.Failure -> {
                    _state.update { it.copy(isBusy = false) }
                    _effects.send(BackupSettingsEffect.ShowMessage(BackupFeedbackMessage.EXPORT_FAILED))
                }
            }
        }
    }

    private fun prepareCsvExport() {
        if (_state.value.isBusy) return
        _state.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            val artifact = exportCsvUseCase()
            pendingExportKind = BackupExportKind.CSV
            pendingExportArtifact = artifact
            _state.update { it.copy(isBusy = false) }
            _effects.send(
                BackupSettingsEffect.LaunchCreateDocument(
                    fileName = artifact.fileName,
                    mimeType = artifact.mimeType,
                ),
            )
        }
    }

    private fun handleCreateDocumentResult(uriString: String?) {
        val kind = pendingExportKind
        val artifact = pendingExportArtifact
        pendingExportKind = null
        pendingExportArtifact = null
        if (uriString == null || kind == null || artifact == null) return

        _state.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            when (backupFileBridge.writeBytesToUri(uriString, artifact.bytes)) {
                is BackupIoResult.Success -> {
                    when (kind) {
                        BackupExportKind.BACKUP -> {
                            appPreferencesRepository.setBackupLastManualEpochMs(clockEpochMs())
                            _state.update {
                                it.copy(isBusy = false, lastExportArtifact = artifact)
                            }
                            _effects.send(
                                BackupSettingsEffect.ShowMessage(BackupFeedbackMessage.EXPORT_SUCCESS),
                            )
                        }
                        BackupExportKind.CSV -> {
                            _state.update {
                                it.copy(isBusy = false, lastExportArtifact = artifact)
                            }
                            _effects.send(
                                BackupSettingsEffect.ShowMessage(BackupFeedbackMessage.CSV_EXPORT_SUCCESS),
                            )
                        }
                        BackupExportKind.KEY_TXT -> {
                            _state.update { it.copy(isBusy = false) }
                            _effects.send(
                                BackupSettingsEffect.ShowMessage(BackupFeedbackMessage.KEY_SAVED_TXT),
                            )
                        }
                    }
                }
                is BackupIoResult.Failure -> {
                    _state.update { it.copy(isBusy = false) }
                    _effects.send(BackupSettingsEffect.ShowMessage(BackupFeedbackMessage.EXPORT_FAILED))
                }
            }
        }
    }

    private fun handleShareLastExport() {
        val artifact = _state.value.lastExportArtifact ?: return
        viewModelScope.launch {
            _effects.send(BackupSettingsEffect.ShareArtifact(artifact))
        }
    }

    private fun handleOpenDocumentResult(uriString: String?) {
        if (uriString == null) return
        _state.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            when (val result = prepareBackupImportUseCase.fromUri(uriString)) {
                is PrepareBackupImportResult.ReadyForPreview -> {
                    val defaultRestorePrefs = !_state.value.isOnboardingCompleted
                    _state.update {
                        it.copy(
                            isBusy = false,
                            importPreview = result.preview,
                            selectedImportMode = BackupImportMode.MERGE,
                            restorePreferencesOnImport = defaultRestorePrefs,
                        )
                    }
                }
                is PrepareBackupImportResult.NeedsPassword -> {
                    _state.update {
                        it.copy(
                            isBusy = false,
                            decryptDialog = DecryptDialogState(
                                rawBytes = result.rawBytes,
                                attemptedSavedKeyFailed = result.attemptedSavedKeyFailed,
                            ),
                        )
                    }
                }
                is PrepareBackupImportResult.Failure -> {
                    _state.update { it.copy(isBusy = false) }
                    _effects.send(BackupSettingsEffect.ShowImportError(result.error))
                }
            }
        }
    }

    private fun handleConfirmDecryptUnlock() {
        val dialog = _state.value.decryptDialog ?: return
        if (dialog.passwordInput.isEmpty() || dialog.isUnlocking) return

        _state.update {
            it.copy(decryptDialog = dialog.copy(isUnlocking = true, wrongPasswordError = false))
        }
        viewModelScope.launch {
            when (
                val result = prepareBackupImportUseCase.fromBytes(
                    rawBytes = dialog.rawBytes,
                    passwordOverride = dialog.passwordInput,
                )
            ) {
                is PrepareBackupImportResult.ReadyForPreview -> {
                    val defaultRestorePrefs = !_state.value.isOnboardingCompleted
                    _state.update {
                        it.copy(
                            decryptDialog = null,
                            importPreview = result.preview,
                            selectedImportMode = BackupImportMode.MERGE,
                            restorePreferencesOnImport = defaultRestorePrefs,
                        )
                    }
                }
                is PrepareBackupImportResult.Failure -> {
                    if (result.error == com.mgdevlab.opennutrilens.features.backup.domain.BackupImportError.WrongPassword) {
                        _state.update { current ->
                            current.copy(
                                decryptDialog = current.decryptDialog?.copy(
                                    isUnlocking = false,
                                    wrongPasswordError = true,
                                ),
                            )
                        }
                    } else {
                        _state.update { it.copy(decryptDialog = null) }
                        _effects.send(BackupSettingsEffect.ShowImportError(result.error))
                    }
                }
                is PrepareBackupImportResult.NeedsPassword -> {
                    _state.update { current ->
                        current.copy(
                            decryptDialog = current.decryptDialog?.copy(
                                isUnlocking = false,
                                wrongPasswordError = true,
                            ),
                        )
                    }
                }
            }
        }
    }

    private fun handleEncryptionToggled(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled && _state.value.keyMode == BackupKeyMode.GENERATED) {
                val ensured = manageBackupKeyUseCase.ensureGeneratedKey()
                _state.update { it.copy(savedKey = ensured) }
            }
            appPreferencesRepository.setBackupEncryptionEnabled(enabled)
        }
    }

    private fun handleKeyModeSelected(mode: BackupKeyMode) {
        viewModelScope.launch {
            appPreferencesRepository.setBackupKeyMode(mode)
            if (mode == BackupKeyMode.GENERATED && !manageBackupKeyUseCase.hasSavedKey()) {
                val generated = manageBackupKeyUseCase.ensureGeneratedKey()
                _state.update { it.copy(savedKey = generated) }
            }
        }
    }

    private fun handleCopyKey() {
        val key = _state.value.savedKey ?: return
        viewModelScope.launch {
            _effects.send(BackupSettingsEffect.CopyToClipboard(key))
            _effects.send(BackupSettingsEffect.ShowMessage(BackupFeedbackMessage.KEY_COPIED))
        }
    }

    private fun handleConfirmSaveKeyTxt() {
        val key = _state.value.savedKey ?: manageBackupKeyUseCase.ensureGeneratedKey()
        _state.update { it.copy(isKeyExportWarningOpen = false, savedKey = key) }
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()
        val content = manageBackupKeyUseCase.buildKeyExportText(key, today)
        val artifact = BackupExportArtifact(
            fileName = "opennutrilens-recovery-key-$today.txt",
            mimeType = "text/plain",
            bytes = content.encodeToByteArray(),
            isEncrypted = false,
        )
        pendingExportKind = BackupExportKind.KEY_TXT
        pendingExportArtifact = artifact
        viewModelScope.launch {
            _effects.send(
                BackupSettingsEffect.LaunchCreateDocument(
                    fileName = artifact.fileName,
                    mimeType = artifact.mimeType,
                ),
            )
        }
    }

    private fun handleRegenerateKey() {
        val newKey = manageBackupKeyUseCase.regenerateKey()
        _state.update {
            it.copy(
                isRegenerateKeyConfirmOpen = false,
                savedKey = newKey,
                isKeyRevealed = true,
            )
        }
        viewModelScope.launch {
            _effects.send(BackupSettingsEffect.ShowMessage(BackupFeedbackMessage.KEY_REGENERATED))
        }
    }

    private fun handleRememberPasswordToggle(remember: Boolean) {
        _state.update { it.copy(rememberCustomPassword = remember) }
        if (!remember) {
            manageBackupKeyUseCase.clearSavedKey()
            _state.update { it.copy(savedKey = null) }
            if (_state.value.autoBackupFrequency != AutoBackupFrequency.OFF) {
                viewModelScope.launch {
                    _effects.send(
                        BackupSettingsEffect.ShowMessage(
                            BackupFeedbackMessage.PASSWORD_NOT_SAVED_AUTO_WARNING,
                        ),
                    )
                }
            }
        }
    }

    private fun handleSaveCustomPassword() {
        val password = _state.value.customPasswordInput
        val validationError = manageBackupKeyUseCase.validateCustomPassword(password)
        if (validationError != null) {
            _state.update { it.copy(customPasswordError = validationError) }
            return
        }
        if (_state.value.rememberCustomPassword) {
            manageBackupKeyUseCase.saveCustomPassword(password)
            _state.update { it.copy(savedKey = password, customPasswordError = null) }
            viewModelScope.launch {
                _effects.send(BackupSettingsEffect.ShowMessage(BackupFeedbackMessage.PASSWORD_SAVED))
            }
        } else {
            manageBackupKeyUseCase.clearSavedKey()
            _state.update { it.copy(savedKey = null, customPasswordError = null) }
            viewModelScope.launch {
                _effects.send(
                    BackupSettingsEffect.ShowMessage(
                        BackupFeedbackMessage.PASSWORD_NOT_SAVED_AUTO_WARNING,
                    ),
                )
            }
        }
    }

    private fun handleAutoBackupFrequency(frequency: AutoBackupFrequency) {
        val previous = _state.value.autoBackupFrequency
        viewModelScope.launch {
            appPreferencesRepository.setBackupAutoFrequency(frequency)
            backupSchedulerBridge.syncSchedule(frequency)
            if (previous == AutoBackupFrequency.OFF && frequency != AutoBackupFrequency.OFF) {
                _effects.send(BackupSettingsEffect.RequestNotificationPermission)
            }
        }
    }

    private fun handleFolderSelected(uriString: String?, displayName: String?) {
        if (uriString == null) return
        val oldUri = _state.value.autoBackupFolderUri
        viewModelScope.launch {
            if (!oldUri.isNullOrBlank() && oldUri != uriString) {
                backupFileBridge.releaseFolderPermission(oldUri)
            }
            appPreferencesRepository.setBackupAutoFolder(uriString, displayName ?: uriString)
            _effects.send(BackupSettingsEffect.ShowMessage(BackupFeedbackMessage.AUTO_BACKUP_FOLDER_SELECTED))
        }
    }

    private fun handleRunAutoBackupNow() {
        if (_state.value.isAutoBackupRunning) return
        _state.update { it.copy(isAutoBackupRunning = true) }
        viewModelScope.launch {
            when (val result = runAutoBackupUseCase(isBackgroundTrigger = false)) {
                is AutoBackupRunResult.Success -> {
                    _state.update { it.copy(isAutoBackupRunning = false) }
                    _effects.send(BackupSettingsEffect.ShowMessage(BackupFeedbackMessage.AUTO_BACKUP_SUCCESS))
                }
                is AutoBackupRunResult.Failure -> {
                    _state.update { it.copy(isAutoBackupRunning = false) }
                    _effects.send(BackupSettingsEffect.ShowAutoBackupError(result.error))
                }
                AutoBackupRunResult.Skipped -> {
                    _state.update { it.copy(isAutoBackupRunning = false) }
                }
            }
        }
    }

    private fun handleReminderIntervalSelected(days: Int) {
        _state.update { it.copy(isReminderSheetOpen = false) }
        viewModelScope.launch {
            appPreferencesRepository.setBackupReminderIntervalDays(days)
            if (days > 0) {
                appPreferencesRepository.setBackupReminderSnoozedUntilEpochMs(null)
            }
        }
    }

    private fun handleConfirmImportPreview() {
        val current = _state.value
        if (current.importPreview == null) return
        if (current.selectedImportMode == BackupImportMode.FULL_OVERWRITE) {
            _state.update { it.copy(isOverwriteConfirmOpen = true) }
        } else {
            executeImport(BackupImportMode.MERGE)
        }
    }

    private fun executeImport(mode: BackupImportMode) {
        val preview = _state.value.importPreview ?: return
        val restorePrefs = if (mode == BackupImportMode.FULL_OVERWRITE) {
            true
        } else {
            _state.value.restorePreferencesOnImport
        }
        _state.update { it.copy(isBusy = true, isOverwriteConfirmOpen = false) }
        viewModelScope.launch {
            val result = executeBackupImportUseCase(
                payload = preview.payload,
                mode = mode,
                restorePreferences = restorePrefs,
            )
            _state.update {
                it.copy(
                    isBusy = false,
                    importPreview = null,
                    importResult = result,
                )
            }
        }
    }
}
