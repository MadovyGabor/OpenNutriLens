package com.mgdevlab.opennutrilens.core.di

import com.mgdevlab.opennutrilens.core.database.AndroidDatabaseDriverFactory
import com.mgdevlab.opennutrilens.core.database.DatabaseDriverFactory
import com.mgdevlab.opennutrilens.core.platform.AndroidBackupCryptoBridge
import com.mgdevlab.opennutrilens.core.platform.AndroidBackupFileBridge
import com.mgdevlab.opennutrilens.core.platform.AndroidBackupSchedulerBridge
import com.mgdevlab.opennutrilens.core.platform.AndroidBarcodeScannerBridge
import com.mgdevlab.opennutrilens.core.platform.AndroidHealthConnectBridge
import com.mgdevlab.opennutrilens.core.platform.AndroidMealPhotoStorage
import com.mgdevlab.opennutrilens.core.platform.AndroidSecureKeyStore
import com.mgdevlab.opennutrilens.core.platform.AndroidSpeechRecognizerBridge
import com.mgdevlab.opennutrilens.core.platform.AndroidWearSyncBridge
import com.mgdevlab.opennutrilens.core.platform.BackupCryptoBridge
import com.mgdevlab.opennutrilens.core.platform.BackupFileBridge
import com.mgdevlab.opennutrilens.core.platform.BackupSchedulerBridge
import com.mgdevlab.opennutrilens.core.platform.BarcodeScannerBridge
import com.mgdevlab.opennutrilens.core.platform.HealthConnectBridge
import com.mgdevlab.opennutrilens.core.platform.MealPhotoStorage
import com.mgdevlab.opennutrilens.core.platform.SecureKeyStore
import com.mgdevlab.opennutrilens.core.platform.SpeechRecognizerBridge
import com.mgdevlab.opennutrilens.core.platform.WearSyncBridge
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun platformModule(): Module = module {
    single<DatabaseDriverFactory> { AndroidDatabaseDriverFactory(androidContext()) }
    single<SecureKeyStore> { AndroidSecureKeyStore(androidContext()) }
    single<SpeechRecognizerBridge> { AndroidSpeechRecognizerBridge(androidContext()) }
    single<BarcodeScannerBridge> { AndroidBarcodeScannerBridge(androidContext()) }
    single<HealthConnectBridge> { AndroidHealthConnectBridge(androidContext()) }
    single<BackupFileBridge> { AndroidBackupFileBridge(androidContext()) }
    single<BackupCryptoBridge> { AndroidBackupCryptoBridge(androidContext().cacheDir) }
    single<BackupSchedulerBridge> { AndroidBackupSchedulerBridge(androidContext()) }
    single<MealPhotoStorage> { AndroidMealPhotoStorage(androidContext()) }
    single<WearSyncBridge> { AndroidWearSyncBridge(androidContext()) }
}
