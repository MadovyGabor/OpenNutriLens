package com.mgdevlab.opennutrilens.features.backup.domain

/** Executes a validated backup import transaction in Merge or Full Overwrite mode. */
class ExecuteBackupImportUseCase(
    private val backupRepository: BackupRepository,
) {
    suspend operator fun invoke(
        payload: BackupPayloadV1,
        mode: BackupImportMode,
        restorePreferences: Boolean = true,
    ): BackupImportResult = backupRepository.importBackup(
        payload = payload,
        mode = mode,
        restorePreferences = restorePreferences,
    )
}
