package com.mgdevlab.opennutrilens.core.di

import com.mgdevlab.opennutrilens.core.database.DatabaseDriverFactory
import com.mgdevlab.opennutrilens.core.database.IosDatabaseDriverFactory
import com.mgdevlab.opennutrilens.core.platform.BackupCryptoBridge
import com.mgdevlab.opennutrilens.core.platform.BackupFileBridge
import com.mgdevlab.opennutrilens.core.platform.BackupSchedulerBridge
import com.mgdevlab.opennutrilens.core.platform.BarcodeScannerBridge
import com.mgdevlab.opennutrilens.core.platform.HealthConnectBridge
import com.mgdevlab.opennutrilens.core.platform.IosBackupCryptoBridge
import com.mgdevlab.opennutrilens.core.platform.IosBackupFileBridge
import com.mgdevlab.opennutrilens.core.platform.IosBackupSchedulerBridge
import com.mgdevlab.opennutrilens.core.platform.IosBarcodeScannerBridge
import com.mgdevlab.opennutrilens.core.platform.IosHealthConnectBridge
import com.mgdevlab.opennutrilens.core.platform.IosMealPhotoStorage
import com.mgdevlab.opennutrilens.core.platform.IosSecureKeyStore
import com.mgdevlab.opennutrilens.core.platform.IosSpeechRecognizerBridge
import com.mgdevlab.opennutrilens.core.platform.IosWearSyncBridge
import com.mgdevlab.opennutrilens.core.platform.MealPhotoStorage
import com.mgdevlab.opennutrilens.core.platform.SecureKeyStore
import com.mgdevlab.opennutrilens.core.platform.SpeechRecognizerBridge
import com.mgdevlab.opennutrilens.core.platform.WearSyncBridge
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun platformModule(): Module = module {
    single<DatabaseDriverFactory> { IosDatabaseDriverFactory() }
    single<SecureKeyStore> { IosSecureKeyStore() }
    single<SpeechRecognizerBridge> { IosSpeechRecognizerBridge() }
    single<BarcodeScannerBridge> { IosBarcodeScannerBridge() }
    single<HealthConnectBridge> { IosHealthConnectBridge() }
    single<BackupFileBridge> { IosBackupFileBridge() }
    single<BackupCryptoBridge> { IosBackupCryptoBridge() }
    single<BackupSchedulerBridge> { IosBackupSchedulerBridge() }
    single<MealPhotoStorage> { IosMealPhotoStorage() }
    single<WearSyncBridge> { IosWearSyncBridge() }
}
