package com.mgdevlab.opennutrilens.features.backup

import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferences
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesError
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.domain.preferences.AutoBackupFrequency
import com.mgdevlab.opennutrilens.core.domain.preferences.BackupAutoError
import com.mgdevlab.opennutrilens.core.domain.preferences.BackupKeyMode
import com.mgdevlab.opennutrilens.core.domain.preferences.ThemeMode
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.platform.BackupArchiveKind
import com.mgdevlab.opennutrilens.core.platform.BackupCryptoBridge
import com.mgdevlab.opennutrilens.core.platform.BackupCryptoError
import com.mgdevlab.opennutrilens.core.platform.BackupCryptoResult
import com.mgdevlab.opennutrilens.core.platform.BackupFileBridge
import com.mgdevlab.opennutrilens.core.platform.BackupIoError
import com.mgdevlab.opennutrilens.core.platform.BackupIoResult
import com.mgdevlab.opennutrilens.core.platform.BackupSchedulerBridge
import com.mgdevlab.opennutrilens.core.platform.SecureKeyStore
import com.mgdevlab.opennutrilens.features.backup.domain.BackupImportMode
import com.mgdevlab.opennutrilens.features.backup.domain.BackupImportResult
import com.mgdevlab.opennutrilens.features.backup.domain.BackupPayloadV1
import com.mgdevlab.opennutrilens.features.backup.domain.BackupRepository
import com.mgdevlab.opennutrilens.features.backup.domain.LocalDataCounts
import com.mgdevlab.opennutrilens.features.backup.domain.ReminderActivityStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeSecureKeyStore : SecureKeyStore {
    val store = mutableMapOf<String, String>()
    override fun getString(key: String): String? = store[key]
    override fun putString(key: String, value: String) {
        store[key] = value
    }
    override fun remove(key: String) {
        store.remove(key)
    }
}

class FakeBackupCryptoBridge : BackupCryptoBridge {
    var nextKeyIndex = 0
    var failEncrypt = false
    val encryptedEntries = mutableMapOf<String, Pair<String, String>>() // token -> (password, json)

    override fun generateRecoveryKey(): String {
        nextKeyIndex++
        val suffix = nextKeyIndex.toString().padStart(4, 'A')
        return "ONL-$suffix-BCDE-FGHI-JKLM-NPQR"
    }

    override suspend fun inspectBytes(bytes: ByteArray): BackupArchiveKind {
        val text = bytes.decodeToString()
        return when {
            text.startsWith("ENC:") -> BackupArchiveKind.ZIP_ENCRYPTED
            text.startsWith("PLAINZIP:") -> BackupArchiveKind.ZIP_PLAIN
            text.trimStart().startsWith("{") -> BackupArchiveKind.PLAIN_JSON
            else -> BackupArchiveKind.INVALID
        }
    }

    override suspend fun createEncryptedZip(
        jsonContent: String,
        password: String,
    ): BackupCryptoResult<ByteArray> {
        if (failEncrypt) return BackupCryptoResult.Failure(BackupCryptoError.EncryptionFailed)
        val token = "ENC:$password:$jsonContent"
        return BackupCryptoResult.Success(token.encodeToByteArray())
    }

    override suspend fun extractBackupJsonFromZip(
        zipBytes: ByteArray,
        password: String?,
    ): BackupCryptoResult<String> {
        val text = zipBytes.decodeToString()
        if (text.startsWith("PLAINZIP:")) {
            return BackupCryptoResult.Success(text.removePrefix("PLAINZIP:"))
        }
        if (text.startsWith("ENC:")) {
            val rest = text.removePrefix("ENC:")
            val sep = rest.indexOf(':')
            if (sep <= 0) return BackupCryptoResult.Failure(BackupCryptoError.CorruptedArchive)
            val expectedPw = rest.substring(0, sep)
            val json = rest.substring(sep + 1)
            return if (password == expectedPw) {
                BackupCryptoResult.Success(json)
            } else {
                BackupCryptoResult.Failure(BackupCryptoError.WrongPassword)
            }
        }
        return BackupCryptoResult.Failure(BackupCryptoError.CorruptedArchive)
    }
}

class FakeBackupFileBridge : BackupFileBridge {
    var persistedFolders = mutableSetOf<String>()
    var writeResultOverride: BackupIoResult<Unit>? = null
    var readBytesOverride: BackupIoResult<ByteArray>? = null
    val writtenFiles = mutableListOf<Pair<String, ByteArray>>()
    val folderFiles = mutableMapOf<String, MutableList<Pair<String, ByteArray>>>()
    val releasedFolders = mutableListOf<String>()

    override fun isSupported(): Boolean = true

    override suspend fun writeBytesToUri(uriString: String, bytes: ByteArray): BackupIoResult<Unit> {
        writeResultOverride?.let { return it }
        writtenFiles.add(uriString to bytes)
        return BackupIoResult.Success(Unit)
    }

    override suspend fun readBytesFromUri(uriString: String, maxBytes: Long): BackupIoResult<ByteArray> {
        return readBytesOverride ?: BackupIoResult.Failure(BackupIoError.READ_FAILED)
    }

    override suspend fun writeAutoBackupToFolder(
        treeUriString: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        rotationPrefix: String,
        maxRetainedFiles: Int,
    ): BackupIoResult<Unit> {
        if (treeUriString !in persistedFolders) {
            return BackupIoResult.Failure(BackupIoError.PERMISSION_REVOKED)
        }
        writeResultOverride?.let { return it }
        val list = folderFiles.getOrPut(treeUriString) { mutableListOf() }
        list.add(fileName to bytes)
        val retained = list
            .filter { it.first.startsWith(rotationPrefix) }
            .sortedByDescending { it.first }
            .take(maxRetainedFiles)
            .map { it.first }
            .toSet()
        list.removeAll { it.first.startsWith(rotationPrefix) && it.first !in retained }
        return BackupIoResult.Success(Unit)
    }

    override fun hasPersistedFolderAccess(treeUriString: String): Boolean = treeUriString in persistedFolders

    override fun releaseFolderPermission(treeUriString: String) {
        releasedFolders.add(treeUriString)
        persistedFolders.remove(treeUriString)
    }
}

class FakeBackupSchedulerBridge : BackupSchedulerBridge {
    val scheduledFrequencies = mutableListOf<AutoBackupFrequency>()
    override suspend fun syncSchedule(frequency: AutoBackupFrequency) {
        scheduledFrequencies.add(frequency)
    }
}

class FakeBackupRepository : BackupRepository {
    var snapshot: BackupPayloadV1 = BackupPayloadV1(appVersion = "1.0.0", exportedAtEpochMs = 1_000L)
    var localCounts: LocalDataCounts = LocalDataCounts(mealsCount = 5, templatesCount = 2)
    var lastImportMode: BackupImportMode? = null
    var lastRestorePreferences: Boolean? = null
    val statsFlow = MutableStateFlow(ReminderActivityStats())

    override suspend fun readSnapshot(appVersion: String, exportedAtEpochMs: Long): BackupPayloadV1 =
        snapshot.copy(appVersion = appVersion, exportedAtEpochMs = exportedAtEpochMs)

    override suspend fun getLocalDataCounts(): LocalDataCounts = localCounts

    override suspend fun importBackup(
        payload: BackupPayloadV1,
        mode: BackupImportMode,
        restorePreferences: Boolean,
    ): BackupImportResult {
        lastImportMode = mode
        lastRestorePreferences = restorePreferences
        return BackupImportResult(
            mode = mode,
            mealsAdded = payload.data.loggedMeals.size,
            preferencesRestored = restorePreferences,
        )
    }

    override fun observeReminderActivityStats(): Flow<ReminderActivityStats> = statsFlow
}

class FakeAppPreferencesRepository(
    initial: AppPreferences = AppPreferences(),
) : AppPreferencesRepository {
    val state = MutableStateFlow(initial)

    override fun observePreferences(): Flow<AppPreferences> = state

    override suspend fun setLanguageTag(languageTag: String?): OperationResult<Unit, AppPreferencesError> {
        state.update { it.copy(languageTag = languageTag) }
        return OperationResult.Success(Unit)
    }

    override suspend fun setThemeMode(themeMode: ThemeMode): OperationResult<Unit, AppPreferencesError> {
        state.update { it.copy(themeMode = themeMode) }
        return OperationResult.Success(Unit)
    }

    override suspend fun setAiModelTier(aiModelTier: AiModelTier): OperationResult<Unit, AppPreferencesError> {
        state.update { it.copy(aiModelTier = aiModelTier) }
        return OperationResult.Success(Unit)
    }

    override suspend fun setOnboardingCompleted(completed: Boolean): OperationResult<Unit, AppPreferencesError> {
        state.update { it.copy(isOnboardingCompleted = completed) }
        return OperationResult.Success(Unit)
    }

    override suspend fun setHealthConnectSyncEnabled(enabled: Boolean): OperationResult<Unit, AppPreferencesError> {
        state.update { it.copy(healthConnectSyncEnabled = enabled) }
        return OperationResult.Success(Unit)
    }

    override suspend fun setModelOverrides(
        fastModelId: String?,
        complexModelId: String?,
        liteModelId: String?,
    ): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)

    override suspend fun setBackupEncryptionEnabled(enabled: Boolean): OperationResult<Unit, AppPreferencesError> {
        state.update { it.copy(backupEncryptionEnabled = enabled) }
        return OperationResult.Success(Unit)
    }

    override suspend fun setBackupKeyMode(mode: BackupKeyMode): OperationResult<Unit, AppPreferencesError> {
        state.update { it.copy(backupKeyMode = mode) }
        return OperationResult.Success(Unit)
    }

    override suspend fun setBackupAutoFrequency(frequency: AutoBackupFrequency): OperationResult<Unit, AppPreferencesError> {
        state.update { it.copy(backupAutoFrequency = frequency) }
        return OperationResult.Success(Unit)
    }

    override suspend fun setBackupAutoFolder(uri: String?, displayName: String?): OperationResult<Unit, AppPreferencesError> {
        state.update { it.copy(backupAutoFolderUri = uri, backupAutoFolderDisplayName = displayName) }
        return OperationResult.Success(Unit)
    }

    override suspend fun setBackupLastManualEpochMs(epochMs: Long?): OperationResult<Unit, AppPreferencesError> {
        state.update { it.copy(backupLastManualEpochMs = epochMs) }
        return OperationResult.Success(Unit)
    }

    override suspend fun recordAutoBackupSuccess(epochMs: Long): OperationResult<Unit, AppPreferencesError> {
        state.update {
            it.copy(
                backupLastAutoEpochMs = epochMs,
                backupLastAutoErrorCode = null,
                backupLastAutoErrorEpochMs = null,
            )
        }
        return OperationResult.Success(Unit)
    }

    override suspend fun recordAutoBackupError(error: BackupAutoError, epochMs: Long): OperationResult<Unit, AppPreferencesError> {
        state.update {
            it.copy(
                backupLastAutoErrorCode = error,
                backupLastAutoErrorEpochMs = epochMs,
            )
        }
        return OperationResult.Success(Unit)
    }

    override suspend fun setBackupErrorDismissedEpochMs(epochMs: Long?): OperationResult<Unit, AppPreferencesError> {
        state.update { it.copy(backupErrorDismissedEpochMs = epochMs) }
        return OperationResult.Success(Unit)
    }

    override suspend fun setBackupReminderIntervalDays(days: Int): OperationResult<Unit, AppPreferencesError> {
        state.update { it.copy(backupReminderIntervalDays = days) }
        return OperationResult.Success(Unit)
    }

    override suspend fun setBackupReminderSnoozedUntilEpochMs(epochMs: Long?): OperationResult<Unit, AppPreferencesError> {
        state.update { it.copy(backupReminderSnoozedUntilEpochMs = epochMs) }
        return OperationResult.Success(Unit)
    }
}
