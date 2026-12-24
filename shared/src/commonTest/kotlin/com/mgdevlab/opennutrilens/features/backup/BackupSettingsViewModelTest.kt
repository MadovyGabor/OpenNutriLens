package com.mgdevlab.opennutrilens.features.backup

import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferences
import com.mgdevlab.opennutrilens.core.domain.preferences.AutoBackupFrequency
import com.mgdevlab.opennutrilens.core.platform.BackupIoResult
import com.mgdevlab.opennutrilens.features.backup.domain.BackupImportMode
import com.mgdevlab.opennutrilens.features.backup.domain.BackupPayloadV1
import com.mgdevlab.opennutrilens.features.backup.domain.BackupSerializer
import com.mgdevlab.opennutrilens.features.backup.domain.ExecuteBackupImportUseCase
import com.mgdevlab.opennutrilens.features.backup.domain.ExportBackupUseCase
import com.mgdevlab.opennutrilens.features.backup.domain.ExportCsvUseCase
import com.mgdevlab.opennutrilens.features.backup.domain.BackupCsvFormatter
import com.mgdevlab.opennutrilens.features.backup.domain.ManageBackupKeyUseCase
import com.mgdevlab.opennutrilens.features.backup.domain.PrepareBackupImportUseCase
import com.mgdevlab.opennutrilens.features.backup.domain.RunAutoBackupUseCase
import com.mgdevlab.opennutrilens.features.backup.presentation.BackupSettingsEffect
import com.mgdevlab.opennutrilens.features.backup.presentation.BackupSettingsIntent
import com.mgdevlab.opennutrilens.features.backup.presentation.BackupSettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BackupSettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun encryptionToggleAutoGeneratesKeyAndAutoBackupSyncsScheduler() = runTest {
        val prefsRepo = FakeAppPreferencesRepository(AppPreferences(isOnboardingCompleted = true))
        val keyStore = FakeSecureKeyStore()
        val crypto = FakeBackupCryptoBridge()
        val fileBridge = FakeBackupFileBridge()
        val scheduler = FakeBackupSchedulerBridge()
        val backupRepo = FakeBackupRepository()
        val serializer = BackupSerializer()
        val exportUseCase = ExportBackupUseCase(backupRepo, serializer, crypto, { "1.0.0" })

        val vm = BackupSettingsViewModel(
            appPreferencesRepository = prefsRepo,
            manageBackupKeyUseCase = ManageBackupKeyUseCase(keyStore, crypto),
            exportBackupUseCase = exportUseCase,
            exportCsvUseCase = ExportCsvUseCase(backupRepo, BackupCsvFormatter(), { "1.0.0" }),
            prepareBackupImportUseCase = PrepareBackupImportUseCase(fileBridge, crypto, serializer, backupRepo, keyStore),
            executeBackupImportUseCase = ExecuteBackupImportUseCase(backupRepo),
            runAutoBackupUseCase = RunAutoBackupUseCase(prefsRepo, exportUseCase, fileBridge, keyStore),
            backupFileBridge = fileBridge,
            backupSchedulerBridge = scheduler,
            clockEpochMs = { 123_456L },
        )
        advanceUntilIdle()

        vm.onIntent(BackupSettingsIntent.EncryptionToggled(true))
        advanceUntilIdle()
        assertNotNull(vm.state.value.savedKey)
        assertTrue(prefsRepo.state.value.backupEncryptionEnabled)

        vm.onIntent(BackupSettingsIntent.AutoBackupFrequencySelected(AutoBackupFrequency.DAILY))
        advanceUntilIdle()
        assertEquals(listOf(AutoBackupFrequency.DAILY), scheduler.scheduledFrequencies)
    }

    @Test
    fun encryptedImportPromptsDecryptThenSupportsOverwriteConfirm() = runTest {
        val prefsRepo = FakeAppPreferencesRepository(AppPreferences(isOnboardingCompleted = true))
        val keyStore = FakeSecureKeyStore()
        val crypto = FakeBackupCryptoBridge()
        val fileBridge = FakeBackupFileBridge()
        val scheduler = FakeBackupSchedulerBridge()
        val backupRepo = FakeBackupRepository()
        val serializer = BackupSerializer()
        val exportUseCase = ExportBackupUseCase(backupRepo, serializer, crypto, { "1.0.0" })

        val payloadJson = serializer.encode(BackupPayloadV1(appVersion = "1.0.0"))
        fileBridge.readBytesOverride = BackupIoResult.Success("ENC:secret123:$payloadJson".encodeToByteArray())

        val vm = BackupSettingsViewModel(
            appPreferencesRepository = prefsRepo,
            manageBackupKeyUseCase = ManageBackupKeyUseCase(keyStore, crypto),
            exportBackupUseCase = exportUseCase,
            exportCsvUseCase = ExportCsvUseCase(backupRepo, BackupCsvFormatter(), { "1.0.0" }),
            prepareBackupImportUseCase = PrepareBackupImportUseCase(fileBridge, crypto, serializer, backupRepo, keyStore),
            executeBackupImportUseCase = ExecuteBackupImportUseCase(backupRepo),
            runAutoBackupUseCase = RunAutoBackupUseCase(prefsRepo, exportUseCase, fileBridge, keyStore),
            backupFileBridge = fileBridge,
            backupSchedulerBridge = scheduler,
        )
        advanceUntilIdle()

        vm.onIntent(BackupSettingsIntent.OpenDocumentResult("content://backup.zip"))
        advanceUntilIdle()
        assertNotNull(vm.state.value.decryptDialog)

        vm.onIntent(BackupSettingsIntent.DecryptPasswordChanged("wrong"))
        vm.onIntent(BackupSettingsIntent.ConfirmDecryptUnlock)
        advanceUntilIdle()
        assertTrue(vm.state.value.decryptDialog?.wrongPasswordError == true)

        vm.onIntent(BackupSettingsIntent.DecryptPasswordChanged("secret123"))
        vm.onIntent(BackupSettingsIntent.ConfirmDecryptUnlock)
        advanceUntilIdle()
        assertNull(vm.state.value.decryptDialog)
        assertNotNull(vm.state.value.importPreview)

        vm.onIntent(BackupSettingsIntent.ImportModeSelected(BackupImportMode.FULL_OVERWRITE))
        vm.onIntent(BackupSettingsIntent.ConfirmImportPreview)
        advanceUntilIdle()
        assertTrue(vm.state.value.isOverwriteConfirmOpen)

        vm.onIntent(BackupSettingsIntent.ConfirmOverwriteImport)
        advanceUntilIdle()
        assertEquals(BackupImportMode.FULL_OVERWRITE, backupRepo.lastImportMode)
        assertNotNull(vm.state.value.importResult)

        // Reminder interval update
        vm.onIntent(BackupSettingsIntent.ReminderIntervalSelected(60))
        advanceUntilIdle()
        assertEquals(60, prefsRepo.state.value.backupReminderIntervalDays)
    }

    @Test
    fun exportBackupEmitsCreateDocumentEffect() = runTest {
        val prefsRepo = FakeAppPreferencesRepository()
        val keyStore = FakeSecureKeyStore()
        val crypto = FakeBackupCryptoBridge()
        val fileBridge = FakeBackupFileBridge()
        val scheduler = FakeBackupSchedulerBridge()
        val backupRepo = FakeBackupRepository()
        val serializer = BackupSerializer()
        val exportUseCase = ExportBackupUseCase(backupRepo, serializer, crypto, { "1.0.0" })

        val vm = BackupSettingsViewModel(
            appPreferencesRepository = prefsRepo,
            manageBackupKeyUseCase = ManageBackupKeyUseCase(keyStore, crypto),
            exportBackupUseCase = exportUseCase,
            exportCsvUseCase = ExportCsvUseCase(backupRepo, BackupCsvFormatter(), { "1.0.0" }),
            prepareBackupImportUseCase = PrepareBackupImportUseCase(fileBridge, crypto, serializer, backupRepo, keyStore),
            executeBackupImportUseCase = ExecuteBackupImportUseCase(backupRepo),
            runAutoBackupUseCase = RunAutoBackupUseCase(prefsRepo, exportUseCase, fileBridge, keyStore),
            backupFileBridge = fileBridge,
            backupSchedulerBridge = scheduler,
        )
        advanceUntilIdle()

        vm.onIntent(BackupSettingsIntent.ExportBackupClicked)
        val effect = vm.effects.first()
        assertIs<BackupSettingsEffect.LaunchCreateDocument>(effect)
        assertEquals("application/json", effect.mimeType)
    }
}
