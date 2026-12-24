package com.mgdevlab.opennutrilens.features.backup

import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferences
import com.mgdevlab.opennutrilens.core.domain.preferences.AutoBackupFrequency
import com.mgdevlab.opennutrilens.core.domain.preferences.BackupAutoError
import com.mgdevlab.opennutrilens.core.platform.BackupIoError
import com.mgdevlab.opennutrilens.core.platform.BackupIoResult
import com.mgdevlab.opennutrilens.core.platform.SecureKeyStore
import com.mgdevlab.opennutrilens.features.backup.domain.AutoBackupRunResult
import com.mgdevlab.opennutrilens.features.backup.domain.BackupSerializer
import com.mgdevlab.opennutrilens.features.backup.domain.ExportBackupUseCase
import com.mgdevlab.opennutrilens.features.backup.domain.RunAutoBackupUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class RunAutoBackupUseCaseTest {

    private fun createSut(
        initialPrefs: AppPreferences,
        keyStore: FakeSecureKeyStore = FakeSecureKeyStore(),
        fileBridge: FakeBackupFileBridge = FakeBackupFileBridge(),
    ): Triple<RunAutoBackupUseCase, FakeAppPreferencesRepository, FakeBackupFileBridge> {
        val prefsRepo = FakeAppPreferencesRepository(initialPrefs)
        val exportUseCase = ExportBackupUseCase(
            backupRepository = FakeBackupRepository(),
            serializer = BackupSerializer(),
            cryptoBridge = FakeBackupCryptoBridge(),
            appVersionProvider = { "1.0.0" },
        )
        val sut = RunAutoBackupUseCase(
            appPreferencesRepository = prefsRepo,
            exportBackupUseCase = exportUseCase,
            backupFileBridge = fileBridge,
            secureKeyStore = keyStore,
            clockEpochMs = { 999_000L },
        )
        return Triple(sut, prefsRepo, fileBridge)
    }

    @Test
    fun recordsFolderNotSelectedAndRevokedPermissionErrors() = runTest {
        val (noFolder, prefsNoFolder) = createSut(AppPreferences(backupAutoFrequency = AutoBackupFrequency.DAILY))
        assertEquals(AutoBackupRunResult.Failure(BackupAutoError.FOLDER_NOT_SELECTED), noFolder(true))
        assertEquals(BackupAutoError.FOLDER_NOT_SELECTED, prefsNoFolder.state.value.backupLastAutoErrorCode)

        val (revoked, prefsRevoked) = createSut(
            AppPreferences(
                backupAutoFrequency = AutoBackupFrequency.DAILY,
                backupAutoFolderUri = "content://folder/1",
            ),
        )
        assertEquals(AutoBackupRunResult.Failure(BackupAutoError.FOLDER_PERMISSION_REVOKED), revoked(true))
        assertEquals(BackupAutoError.FOLDER_PERMISSION_REVOKED, prefsRevoked.state.value.backupLastAutoErrorCode)
    }

    @Test
    fun recordsMissingKeyWhenEncryptionEnabled() = runTest {
        val fileBridge = FakeBackupFileBridge().apply { persistedFolders.add("content://folder/1") }
        val (sut, prefs) = createSut(
            initialPrefs = AppPreferences(
                backupAutoFrequency = AutoBackupFrequency.DAILY,
                backupAutoFolderUri = "content://folder/1",
                backupEncryptionEnabled = true,
            ),
            fileBridge = fileBridge,
        )
        assertEquals(AutoBackupRunResult.Failure(BackupAutoError.ENCRYPTION_KEY_MISSING), sut(true))
        assertEquals(BackupAutoError.ENCRYPTION_KEY_MISSING, prefs.state.value.backupLastAutoErrorCode)
    }

    @Test
    fun succeedsClearsPriorErrorAndMapsIoFailures() = runTest {
        val fileBridge = FakeBackupFileBridge().apply { persistedFolders.add("content://folder/1") }
        val keyStore = FakeSecureKeyStore().apply { putString(SecureKeyStore.BACKUP_ENCRYPTION_KEY, "ONL-TEST-KEY") }
        val (sut, prefs) = createSut(
            initialPrefs = AppPreferences(
                backupAutoFrequency = AutoBackupFrequency.DAILY,
                backupAutoFolderUri = "content://folder/1",
                backupEncryptionEnabled = true,
                backupLastAutoErrorCode = BackupAutoError.STORAGE_OR_IO_ERROR,
            ),
            keyStore = keyStore,
            fileBridge = fileBridge,
        )

        val ok = sut(true)
        assertIs<AutoBackupRunResult.Success>(ok)
        assertEquals(999_000L, prefs.state.value.backupLastAutoEpochMs)
        assertNull(prefs.state.value.backupLastAutoErrorCode)

        fileBridge.writeResultOverride = BackupIoResult.Failure(BackupIoError.WRITE_FAILED)
        assertEquals(AutoBackupRunResult.Failure(BackupAutoError.STORAGE_OR_IO_ERROR), sut(false))
    }
}
