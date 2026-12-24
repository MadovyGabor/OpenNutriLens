package com.mgdevlab.opennutrilens.features.backup.di

import com.mgdevlab.opennutrilens.core.platform.getPlatformInfo
import com.mgdevlab.opennutrilens.features.backup.data.LocalBackupRepository
import com.mgdevlab.opennutrilens.features.backup.domain.BackupCsvFormatter
import com.mgdevlab.opennutrilens.features.backup.domain.BackupRepository
import com.mgdevlab.opennutrilens.features.backup.domain.BackupSerializer
import com.mgdevlab.opennutrilens.features.backup.domain.ExecuteBackupImportUseCase
import com.mgdevlab.opennutrilens.features.backup.domain.ExportBackupUseCase
import com.mgdevlab.opennutrilens.features.backup.domain.ExportCsvUseCase
import com.mgdevlab.opennutrilens.features.backup.domain.ManageBackupKeyUseCase
import com.mgdevlab.opennutrilens.features.backup.domain.ObserveBackupBannerStateUseCase
import com.mgdevlab.opennutrilens.features.backup.domain.PrepareBackupImportUseCase
import com.mgdevlab.opennutrilens.features.backup.domain.RunAutoBackupUseCase
import com.mgdevlab.opennutrilens.features.backup.presentation.BackupSettingsViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val backupModule: Module = module {
    single { BackupSerializer() }
    single { BackupCsvFormatter() }
    single<BackupRepository> {
        LocalBackupRepository(
            database = get(),
            mealPhotoStorage = get(),
        )
    }
    single {
        ManageBackupKeyUseCase(
            secureKeyStore = get(),
            cryptoBridge = get(),
        )
    }
    single {
        ExportBackupUseCase(
            backupRepository = get(),
            serializer = get(),
            cryptoBridge = get(),
            appVersionProvider = { getPlatformInfo().appVersion },
        )
    }
    single {
        ExportCsvUseCase(
            backupRepository = get(),
            csvFormatter = get(),
            appVersionProvider = { getPlatformInfo().appVersion },
        )
    }
    single {
        PrepareBackupImportUseCase(
            backupFileBridge = get(),
            cryptoBridge = get(),
            serializer = get(),
            backupRepository = get(),
            secureKeyStore = get(),
        )
    }
    single { ExecuteBackupImportUseCase(backupRepository = get()) }
    single {
        RunAutoBackupUseCase(
            appPreferencesRepository = get(),
            exportBackupUseCase = get(),
            backupFileBridge = get(),
            secureKeyStore = get(),
        )
    }
    single {
        ObserveBackupBannerStateUseCase(
            appPreferencesRepository = get(),
            backupRepository = get(),
        )
    }
    viewModel {
        BackupSettingsViewModel(
            appPreferencesRepository = get(),
            manageBackupKeyUseCase = get(),
            exportBackupUseCase = get(),
            exportCsvUseCase = get(),
            prepareBackupImportUseCase = get(),
            executeBackupImportUseCase = get(),
            runAutoBackupUseCase = get(),
            backupFileBridge = get(),
            backupSchedulerBridge = get(),
        )
    }
}
