package com.mgdevlab.opennutrilens.features.backup.domain

import kotlinx.coroutines.flow.Flow

/** Pure-Kotlin repository contract for backup snapshot reads, counts, and transactional restores. */
interface BackupRepository {
    suspend fun readSnapshot(
        appVersion: String,
        exportedAtEpochMs: Long,
    ): BackupPayloadV1

    suspend fun getLocalDataCounts(): LocalDataCounts

    suspend fun importBackup(
        payload: BackupPayloadV1,
        mode: BackupImportMode,
        restorePreferences: Boolean = true,
    ): BackupImportResult

    fun observeReminderActivityStats(): Flow<ReminderActivityStats>
}
