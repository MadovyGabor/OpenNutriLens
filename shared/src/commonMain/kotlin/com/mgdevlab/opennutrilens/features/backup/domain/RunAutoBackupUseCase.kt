package com.mgdevlab.opennutrilens.features.backup.domain

import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.domain.preferences.AutoBackupFrequency
import com.mgdevlab.opennutrilens.core.domain.preferences.BackupAutoError
import com.mgdevlab.opennutrilens.core.platform.BackupFileBridge
import com.mgdevlab.opennutrilens.core.platform.BackupIoError
import com.mgdevlab.opennutrilens.core.platform.BackupIoResult
import com.mgdevlab.opennutrilens.core.platform.SecureKeyStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock

sealed interface AutoBackupRunResult {
    data class Success(val fileName: String, val epochMs: Long) : AutoBackupRunResult
    data object Skipped : AutoBackupRunResult
    data class Failure(val error: BackupAutoError) : AutoBackupRunResult
}

/**
 * Headless automatic backup runner shared by Android WorkManager and the manual "Retry" / "Run now" button.
 * Serialized with a [Mutex] so background and manual triggers never race.
 */
class RunAutoBackupUseCase(
    private val appPreferencesRepository: AppPreferencesRepository,
    private val exportBackupUseCase: ExportBackupUseCase,
    private val backupFileBridge: BackupFileBridge,
    private val secureKeyStore: SecureKeyStore,
    private val clockEpochMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    private val mutex = Mutex()

    suspend operator fun invoke(isBackgroundTrigger: Boolean): AutoBackupRunResult = mutex.withLock {
        val prefs = appPreferencesRepository.observePreferences().first()
        if (isBackgroundTrigger && prefs.backupAutoFrequency == AutoBackupFrequency.OFF) {
            return@withLock AutoBackupRunResult.Skipped
        }

        val nowEpochMs = clockEpochMs()
        val folderUri = prefs.backupAutoFolderUri
        if (folderUri.isNullOrBlank()) {
            appPreferencesRepository.recordAutoBackupError(BackupAutoError.FOLDER_NOT_SELECTED, nowEpochMs)
            return@withLock AutoBackupRunResult.Failure(BackupAutoError.FOLDER_NOT_SELECTED)
        }

        if (!backupFileBridge.hasPersistedFolderAccess(folderUri)) {
            appPreferencesRepository.recordAutoBackupError(BackupAutoError.FOLDER_PERMISSION_REVOKED, nowEpochMs)
            return@withLock AutoBackupRunResult.Failure(BackupAutoError.FOLDER_PERMISSION_REVOKED)
        }

        val encrypted = prefs.backupEncryptionEnabled
        val password = if (encrypted) {
            secureKeyStore.getString(SecureKeyStore.BACKUP_ENCRYPTION_KEY)?.takeIf { it.isNotBlank() }
        } else {
            null
        }
        if (encrypted && password == null) {
            appPreferencesRepository.recordAutoBackupError(BackupAutoError.ENCRYPTION_KEY_MISSING, nowEpochMs)
            return@withLock AutoBackupRunResult.Failure(BackupAutoError.ENCRYPTION_KEY_MISSING)
        }

        val artifact = when (
            val exportResult = exportBackupUseCase(
                encrypted = encrypted,
                password = password,
                filePrefix = BackupFileBridge.AUTO_BACKUP_FILE_PREFIX,
                includeTimeInFileName = true,
            )
        ) {
            is ExportBackupResult.Success -> exportResult.artifact
            is ExportBackupResult.Failure -> {
                appPreferencesRepository.recordAutoBackupError(BackupAutoError.UNKNOWN, nowEpochMs)
                return@withLock AutoBackupRunResult.Failure(BackupAutoError.UNKNOWN)
            }
        }

        when (
            val writeResult = backupFileBridge.writeAutoBackupToFolder(
                treeUriString = folderUri,
                fileName = artifact.fileName,
                mimeType = artifact.mimeType,
                bytes = artifact.bytes,
                rotationPrefix = BackupFileBridge.AUTO_BACKUP_FILE_PREFIX,
                maxRetainedFiles = BackupFileBridge.AUTO_BACKUP_RETENTION_COUNT,
            )
        ) {
            is BackupIoResult.Success -> {
                appPreferencesRepository.recordAutoBackupSuccess(nowEpochMs)
                AutoBackupRunResult.Success(artifact.fileName, nowEpochMs)
            }
            is BackupIoResult.Failure -> {
                val mappedError = when (writeResult.reason) {
                    BackupIoError.PERMISSION_REVOKED -> BackupAutoError.FOLDER_PERMISSION_REVOKED
                    BackupIoError.FOLDER_NOT_FOUND -> BackupAutoError.FOLDER_NOT_FOUND
                    BackupIoError.WRITE_FAILED,
                    BackupIoError.READ_FAILED,
                    BackupIoError.FILE_TOO_LARGE,
                    -> BackupAutoError.STORAGE_OR_IO_ERROR
                    BackupIoError.UNSUPPORTED_PLATFORM -> BackupAutoError.UNKNOWN
                }
                appPreferencesRepository.recordAutoBackupError(mappedError, nowEpochMs)
                AutoBackupRunResult.Failure(mappedError)
            }
        }
    }
}
