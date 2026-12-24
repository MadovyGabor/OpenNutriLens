package com.mgdevlab.opennutrilens

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.mgdevlab.opennutrilens.core.database.DatabaseDriverFactory
import com.mgdevlab.opennutrilens.core.database.OpenNutriLensDatabase
import com.mgdevlab.opennutrilens.core.di.coreModule
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.platform.BackupArchiveKind
import com.mgdevlab.opennutrilens.core.platform.BackupCryptoBridge
import com.mgdevlab.opennutrilens.core.platform.BackupCryptoError
import com.mgdevlab.opennutrilens.core.platform.BackupCryptoResult
import com.mgdevlab.opennutrilens.core.platform.BackupFileBridge
import com.mgdevlab.opennutrilens.core.platform.BackupIoError
import com.mgdevlab.opennutrilens.core.platform.BackupIoResult
import com.mgdevlab.opennutrilens.core.platform.BackupSchedulerBridge
import com.mgdevlab.opennutrilens.core.platform.BarcodeScannerBridge
import com.mgdevlab.opennutrilens.core.platform.HealthConnectAvailability
import com.mgdevlab.opennutrilens.core.platform.HealthConnectBridge
import com.mgdevlab.opennutrilens.core.platform.MealPhotoStorage
import com.mgdevlab.opennutrilens.core.platform.SecureKeyStore
import com.mgdevlab.opennutrilens.core.platform.WearIncomingEvent
import com.mgdevlab.opennutrilens.core.platform.WearNodeAvailability
import com.mgdevlab.opennutrilens.core.platform.WearNodeStatus
import com.mgdevlab.opennutrilens.core.platform.WearPushResult
import com.mgdevlab.opennutrilens.core.platform.WearSyncBridge
import com.mgdevlab.opennutrilens.core.presentation.AppViewModel
import com.mgdevlab.opennutrilens.core.presentation.DashboardPlaceholderViewModel
import com.mgdevlab.opennutrilens.core.presentation.utils.snackbar.SnackbarController
import com.mgdevlab.opennutrilens.features.ailogger.di.aiLoggerModule
import com.mgdevlab.opennutrilens.features.ailogger.domain.GeminiMealAnalyzer
import com.mgdevlab.opennutrilens.features.ailogger.presentation.AiLoggerViewModel
import com.mgdevlab.opennutrilens.features.backup.di.backupModule
import com.mgdevlab.opennutrilens.features.backup.domain.BackupRepository
import com.mgdevlab.opennutrilens.features.backup.domain.ObserveBackupBannerStateUseCase
import com.mgdevlab.opennutrilens.features.backup.domain.RunAutoBackupUseCase
import com.mgdevlab.opennutrilens.features.backup.presentation.BackupSettingsViewModel
import com.mgdevlab.opennutrilens.features.barcode.di.barcodeModule
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheRepository
import com.mgdevlab.opennutrilens.features.barcode.domain.GeminiLabelAnalyzer
import com.mgdevlab.opennutrilens.features.barcode.domain.LookupBarcodeUseCase
import com.mgdevlab.opennutrilens.features.barcode.domain.OpenFoodFactsClient
import com.mgdevlab.opennutrilens.features.barcode.domain.SearchOpenFoodFactsUseCase
import com.mgdevlab.opennutrilens.features.barcode.presentation.BarcodeViewModel
import com.mgdevlab.opennutrilens.features.dashboard.di.dashboardModule
import com.mgdevlab.opennutrilens.features.dashboard.presentation.DashboardViewModel
import com.mgdevlab.opennutrilens.features.healthconnect.di.healthConnectModule
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncGateway
import com.mgdevlab.opennutrilens.features.hydration.di.hydrationModule
import com.mgdevlab.opennutrilens.features.hydration.domain.DrinkContainerRepository
import com.mgdevlab.opennutrilens.features.hydration.domain.SaveDrinkContainerUseCase
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterRepository
import com.mgdevlab.opennutrilens.features.meallogger.di.mealLoggerModule
import com.mgdevlab.opennutrilens.features.meallogger.domain.BaseFoodCatalog
import com.mgdevlab.opennutrilens.features.meallogger.domain.CreateTemplateUseCase
import com.mgdevlab.opennutrilens.features.meallogger.presentation.MealLoggerViewModel
import com.mgdevlab.opennutrilens.features.meals.di.mealsModule
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateRepository
import com.mgdevlab.opennutrilens.features.onboarding.di.onboardingModule
import com.mgdevlab.opennutrilens.features.onboarding.presentation.OnboardingViewModel
import com.mgdevlab.opennutrilens.features.profile.di.profileModule
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import com.mgdevlab.opennutrilens.features.settings.di.settingsModule
import com.mgdevlab.opennutrilens.features.settings.presentation.DrinkContainersSettingsViewModel
import com.mgdevlab.opennutrilens.features.settings.presentation.HealthConnectSettingsViewModel
import com.mgdevlab.opennutrilens.features.settings.presentation.WearSettingsViewModel
import com.mgdevlab.opennutrilens.features.wear.data.PhoneWearSyncCoordinator
import com.mgdevlab.opennutrilens.features.wear.di.wearModule
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import io.ktor.client.HttpClient
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import java.util.Properties
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class DatabaseAndDiHostTest {

    @AfterTest
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun sqlDelightMetadataQueriesCrudWorksInMemory() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OpenNutriLensDatabase.Schema.create(driver)
        val database = OpenNutriLensDatabase(driver)
        val queries = database.appMetadataQueries

        assertNull(queries.selectValueByKey("schema_owner").executeAsOneOrNull())

        queries.upsertValue("schema_owner", "mgdevlab")
        assertEquals("mgdevlab", queries.selectValueByKey("schema_owner").executeAsOneOrNull())

        queries.deleteByKey("schema_owner")
        assertNull(queries.selectValueByKey("schema_owner").executeAsOneOrNull())
        driver.close()
    }

    @Test
    fun koinCoreModuleResolvesDatabaseAndFeatureRepositories() {
        val testDriverModule = module {
            single<DatabaseDriverFactory> {
                object : DatabaseDriverFactory {
                    override fun createDriver(): SqlDriver =
                        JdbcSqliteDriver(
                            url = JdbcSqliteDriver.IN_MEMORY,
                            properties = Properties().apply { put("foreign_keys", "true") },
                        ).also { driver ->
                            OpenNutriLensDatabase.Schema.create(driver)
                        }
                }
            }
            single<MealPhotoStorage> {
                object : MealPhotoStorage {
                    override suspend fun deleteIfExists(relativePath: String) = Unit
                    override suspend fun readBytes(relativePath: String): ByteArray? = null
                    override fun resolveDisplayModel(relativePath: String): Any? = null
                }
            }
            single<BarcodeScannerBridge> {
                object : BarcodeScannerBridge {
                    override fun isAvailable(): Boolean = true
                    override suspend fun scanBarcode(): Result<String?> = Result.success(null)
                }
            }
            single<HealthConnectBridge> {
                object : HealthConnectBridge {
                    override fun getAvailability(): HealthConnectAvailability =
                        HealthConnectAvailability.AVAILABLE
                    override suspend fun hasNutritionPermissions(): Boolean = false
                    override fun requiredPermissionStrings(): Set<String> = emptySet()
                }
            }
            single<SecureKeyStore> {
                object : SecureKeyStore {
                    private val store = mutableMapOf<String, String>()
                    override fun getString(key: String): String? = store[key]
                    override fun putString(key: String, value: String) {
                        store[key] = value
                    }
                    override fun remove(key: String) {
                        store.remove(key)
                    }
                }
            }
            single<WearSyncBridge> {
                object : WearSyncBridge {
                    override val incomingEvents: SharedFlow<WearIncomingEvent> = MutableSharedFlow()
                    override fun isSupported(): Boolean = true
                    override suspend fun checkConnectedWatch(): WearNodeStatus =
                        WearNodeStatus(WearNodeAvailability.NO_WATCH_PAIRED)
                    override suspend fun putSnapshotDataItem(snapshotJson: String): Boolean = true
                    override suspend fun sendSnapshotPushAndAwaitAck(
                        nodeId: String,
                        snapshotJson: String,
                        expectedRefId: String,
                        timeoutMs: Long,
                    ): WearPushResult = WearPushResult.DataQueuedWatchUnreachable
                    override suspend fun sendAck(nodeId: String, ackJson: String): Boolean = true
                    override fun dispatchIncomingMessage(sourceNodeId: String, path: String, data: ByteArray) = Unit
                    override fun dispatchCapabilityChanged(status: WearNodeStatus) = Unit
                }
            }
            single<BackupFileBridge> {
                object : BackupFileBridge {
                    override fun isSupported(): Boolean = true
                    override suspend fun writeBytesToUri(uriString: String, bytes: ByteArray) =
                        BackupIoResult.Success(Unit)
                    override suspend fun readBytesFromUri(uriString: String, maxBytes: Long) =
                        BackupIoResult.Failure(BackupIoError.READ_FAILED)
                    override suspend fun writeAutoBackupToFolder(
                        treeUriString: String,
                        fileName: String,
                        mimeType: String,
                        bytes: ByteArray,
                        rotationPrefix: String,
                        maxRetainedFiles: Int,
                    ) = BackupIoResult.Success(Unit)
                    override fun hasPersistedFolderAccess(treeUriString: String): Boolean = false
                    override fun releaseFolderPermission(treeUriString: String) = Unit
                }
            }
            single<BackupCryptoBridge> {
                object : BackupCryptoBridge {
                    override fun generateRecoveryKey(): String = "ONL-AAAA-BBBB-CCCC-DDDD-EEEE"
                    override suspend fun inspectBytes(bytes: ByteArray) = BackupArchiveKind.INVALID
                    override suspend fun createEncryptedZip(jsonContent: String, password: String) =
                        BackupCryptoResult.Failure(BackupCryptoError.UnsupportedPlatform)
                    override suspend fun extractBackupJsonFromZip(zipBytes: ByteArray, password: String?) =
                        BackupCryptoResult.Failure(BackupCryptoError.UnsupportedPlatform)
                }
            }
            single<BackupSchedulerBridge> {
                object : BackupSchedulerBridge {
                    override suspend fun syncSchedule(
                        frequency: com.mgdevlab.opennutrilens.core.domain.preferences.AutoBackupFrequency,
                    ) = Unit
                }
            }
        }

        val koinApp = startKoin {
            modules(
                coreModule,
                testDriverModule,
                profileModule,
                mealsModule,
                barcodeModule,
                hydrationModule,
                onboardingModule,
                mealLoggerModule,
                settingsModule,
                aiLoggerModule,
                dashboardModule,
                healthConnectModule,
                wearModule,
                backupModule,
            )
        }

        val database = koinApp.koin.get<OpenNutriLensDatabase>()
        val httpClient = koinApp.koin.get<HttpClient>()
        val snackbarController = koinApp.koin.get<SnackbarController>()
        val prefsRepository = koinApp.koin.get<AppPreferencesRepository>()
        val profileRepository = koinApp.koin.get<ProfileRepository>()
        val mealRepository = koinApp.koin.get<MealRepository>()
        val templateRepository = koinApp.koin.get<TemplateRepository>()
        val barcodeCacheRepository = koinApp.koin.get<BarcodeCacheRepository>()
        val waterRepository = koinApp.koin.get<WaterRepository>()
        val appViewModel = koinApp.koin.get<AppViewModel>()
        val onboardingViewModel = koinApp.koin.get<OnboardingViewModel>()
        val dashboardPlaceholderViewModel = koinApp.koin.get<DashboardPlaceholderViewModel>()
        val baseFoodCatalog = koinApp.koin.get<BaseFoodCatalog>()
        val createTemplateUseCase = koinApp.koin.get<CreateTemplateUseCase>()
        val mealLoggerViewModel = koinApp.koin.get<MealLoggerViewModel>()
        val dashboardViewModel = koinApp.koin.get<DashboardViewModel>()
        val geminiMealAnalyzer = koinApp.koin.get<GeminiMealAnalyzer>()
        val aiLoggerViewModel = koinApp.koin.get<AiLoggerViewModel>()
        val openFoodFactsClient = koinApp.koin.get<OpenFoodFactsClient>()
        val geminiLabelAnalyzer = koinApp.koin.get<GeminiLabelAnalyzer>()
        val lookupBarcodeUseCase = koinApp.koin.get<LookupBarcodeUseCase>()
        val searchOpenFoodFactsUseCase = koinApp.koin.get<SearchOpenFoodFactsUseCase>()
        val barcodeViewModel = koinApp.koin.get<BarcodeViewModel>()
        val drinkContainerRepository = koinApp.koin.get<DrinkContainerRepository>()
        val saveDrinkContainerUseCase = koinApp.koin.get<SaveDrinkContainerUseCase>()
        val phoneWearSyncCoordinator = koinApp.koin.get<PhoneWearSyncCoordinator>()
        val drinkContainersSettingsViewModel = koinApp.koin.get<DrinkContainersSettingsViewModel>()
        val wearSettingsViewModel = koinApp.koin.get<WearSettingsViewModel>()
        val healthConnectSyncGateway = koinApp.koin.get<HealthConnectSyncGateway>()
        val healthConnectSettingsViewModel = koinApp.koin.get<HealthConnectSettingsViewModel>()
        val backupRepository = koinApp.koin.get<BackupRepository>()
        val runAutoBackupUseCase = koinApp.koin.get<RunAutoBackupUseCase>()
        val observeBackupBannerStateUseCase = koinApp.koin.get<ObserveBackupBannerStateUseCase>()
        val backupSettingsViewModel = koinApp.koin.get<BackupSettingsViewModel>()
        assertNotNull(database)
        assertNotNull(httpClient)
        assertNotNull(snackbarController)
        assertNotNull(prefsRepository)
        assertNotNull(profileRepository)
        assertNotNull(mealRepository)
        assertNotNull(templateRepository)
        assertNotNull(barcodeCacheRepository)
        assertNotNull(waterRepository)
        assertNotNull(appViewModel)
        assertNotNull(onboardingViewModel)
        assertNotNull(dashboardPlaceholderViewModel)
        assertNotNull(baseFoodCatalog)
        assertNotNull(createTemplateUseCase)
        assertNotNull(mealLoggerViewModel)
        assertNotNull(dashboardViewModel)
        assertNotNull(geminiMealAnalyzer)
        assertNotNull(aiLoggerViewModel)
        assertNotNull(openFoodFactsClient)
        assertNotNull(geminiLabelAnalyzer)
        assertNotNull(lookupBarcodeUseCase)
        assertNotNull(searchOpenFoodFactsUseCase)
        assertNotNull(barcodeViewModel)
        assertNotNull(drinkContainerRepository)
        assertNotNull(saveDrinkContainerUseCase)
        assertNotNull(phoneWearSyncCoordinator)
        assertNotNull(drinkContainersSettingsViewModel)
        assertNotNull(wearSettingsViewModel)
        assertNotNull(healthConnectSyncGateway)
        assertNotNull(healthConnectSettingsViewModel)
        assertNotNull(backupRepository)
        assertNotNull(runAutoBackupUseCase)
        assertNotNull(observeBackupBannerStateUseCase)
        assertNotNull(backupSettingsViewModel)
        httpClient.close()
    }
}
