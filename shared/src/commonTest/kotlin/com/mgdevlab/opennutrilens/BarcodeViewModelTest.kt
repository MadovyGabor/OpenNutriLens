package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferences
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesError
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.domain.preferences.ThemeMode
import com.mgdevlab.opennutrilens.core.platform.BarcodeScannerBridge
import com.mgdevlab.opennutrilens.core.platform.MealPhotoStorage
import com.mgdevlab.opennutrilens.features.barcode.domain.AnalyzeBarcodeLabelUseCase
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeAiError
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheError
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheRepository
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeSource
import com.mgdevlab.opennutrilens.features.barcode.domain.CachedProduct
import com.mgdevlab.opennutrilens.features.barcode.domain.FrontPhotoExtraction
import com.mgdevlab.opennutrilens.features.barcode.domain.GeminiLabelAnalyzer
import com.mgdevlab.opennutrilens.features.barcode.domain.LookupBarcodeUseCase
import com.mgdevlab.opennutrilens.features.barcode.domain.MergeLabelExtractionsUseCase
import com.mgdevlab.opennutrilens.features.barcode.domain.NutritionLabelExtraction
import com.mgdevlab.opennutrilens.features.barcode.domain.OpenFoodFactsClient
import com.mgdevlab.opennutrilens.features.barcode.domain.OpenFoodFactsError
import com.mgdevlab.opennutrilens.features.barcode.domain.SaveBarcodeProductUseCase
import com.mgdevlab.opennutrilens.features.barcode.presentation.BarcodeEffect
import com.mgdevlab.opennutrilens.features.barcode.presentation.BarcodeFlowStep
import com.mgdevlab.opennutrilens.features.barcode.presentation.BarcodeIntent
import com.mgdevlab.opennutrilens.features.barcode.presentation.BarcodeViewModel
import com.mgdevlab.opennutrilens.features.barcode.presentation.StepJobStatus
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyRepository
import com.mgdevlab.opennutrilens.features.settings.domain.SettingsError
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class BarcodeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val today = LocalDate(2026, 6, 17)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun scanCancelEmitsPopBack() = runTest(testDispatcher) {
        val vm = createViewModel(scanResult = Result.success(null))
        vm.onIntent(BarcodeIntent.StartScanSession(today, MealSlot.BREAKFAST, "en"))
        advanceUntilIdle()
        assertEquals(BarcodeEffect.PopBack, vm.effects.first())
    }

    @Test
    fun parallelTwoStepAiPartialFailureAndRetryPreservesSuccessfulFront() = runTest(testDispatcher) {
        val frontGate = CompletableDeferred<OperationResult<FrontPhotoExtraction, BarcodeAiError>>()
        var backAttempt = 0
        val deletedPaths = mutableListOf<String>()
        val cache = FakeBarcodeCache()
        val analyzer = object : GeminiLabelAnalyzer {
            override suspend fun analyzeFrontPhoto(
                apiKey: String,
                photoJpegBase64: String,
                languageTag: String,
                modelId: String,
            ) = frontGate.await()

            override suspend fun analyzeNutritionLabel(
                apiKey: String,
                photoJpegBase64: String,
                languageTag: String,
                modelId: String,
            ): OperationResult<NutritionLabelExtraction, BarcodeAiError> {
                backAttempt++
                return if (backAttempt == 1) {
                    OperationResult.Error(BarcodeAiError.MalformedResponse)
                } else {
                    OperationResult.Success(
                        NutritionLabelExtraction(
                            caloriesPer100g = 210.0,
                            proteinPer100g = 14.0,
                            carbsPer100g = 20.0,
                            fatPer100g = 8.0,
                        ),
                    )
                }
            }
        }
        val photos = object : MealPhotoStorage {
            override suspend fun deleteIfExists(relativePath: String) {
                deletedPaths.add(relativePath)
            }
            override suspend fun readBytes(relativePath: String): ByteArray = byteArrayOf(1, 2, 3)
            override fun resolveDisplayModel(relativePath: String): Any = relativePath
        }
        val vm = createViewModel(
            scanResult = Result.success("5990001112223"),
            cache = cache,
            analyzer = analyzer,
            photos = photos,
        )

        vm.onIntent(BarcodeIntent.StartScanSession(today, MealSlot.LUNCH, "hu"))
        advanceUntilIdle()
        assertEquals(BarcodeFlowStep.NOT_FOUND, vm.state.value.step)
        assertTrue(vm.state.value.hasApiKey)

        // Start AI flow & capture front photo -> immediately advances to CAPTURE_BACK while front is running!
        vm.onIntent(BarcodeIntent.StartAiLabelScan)
        vm.onIntent(BarcodeIntent.OnFrontPhotoCaptured("meal_photos/front.jpg"))
        runCurrent()
        assertEquals(BarcodeFlowStep.CAPTURE_BACK, vm.state.value.step)
        assertEquals(StepJobStatus.RUNNING, vm.state.value.frontStatus)

        // Capture back photo -> transitions to ANALYZING_LABEL
        vm.onIntent(BarcodeIntent.OnBackPhotoCaptured("meal_photos/back.jpg"))
        runCurrent()
        assertEquals(BarcodeFlowStep.ANALYZING_LABEL, vm.state.value.step)

        // Front completes successfully while back failed -> merges into REVIEW_EDIT preserving front!
        frontGate.complete(OperationResult.Success(FrontPhotoExtraction(productName = "Túró Rudi", brand = "Pöttyös")))
        advanceUntilIdle()
        assertEquals(BarcodeFlowStep.REVIEW_EDIT, vm.state.value.step)
        assertEquals("Túró Rudi", vm.state.value.editor.productName)
        assertNotNull(vm.state.value.backError)
        assertNull(vm.state.value.frontError)

        // Retry only retries failed back step
        vm.onIntent(BarcodeIntent.RetryFailedAiSteps)
        advanceUntilIdle()
        assertEquals(2, backAttempt)
        assertEquals(BarcodeFlowStep.REVIEW_EDIT, vm.state.value.step)
        assertEquals("Túró Rudi", vm.state.value.editor.productName)
        assertEquals("210", vm.state.value.editor.caloriesInput)
        assertNull(vm.state.value.backError)

        // Save cleans up temporary back photo and keeps front photo
        vm.onIntent(BarcodeIntent.SaveProduct)
        advanceUntilIdle()
        assertEquals(listOf("meal_photos/back.jpg"), deletedPaths)
        val saved = cache.map["5990001112223"]
        assertNotNull(saved)
        assertTrue(saved.isUserOverride)
        assertEquals(BarcodeSource.AI_LABEL, saved.source)
        assertEquals("meal_photos/front.jpg", saved.localImagePath)
    }

    @Test
    fun editExistingProductPrefillsAndSavesOverride() = runTest(testDispatcher) {
        val existing = CachedProduct(
            barcode = "599999",
            productName = "Old Name",
            brand = "Old Brand",
            caloriesPer100g = 100.0,
            proteinPer100g = 5.0,
            carbsPer100g = 10.0,
            fatPer100g = 4.0,
            source = BarcodeSource.OPEN_FOOD_FACTS,
            cachedAtEpochMs = 500L,
            updatedAtEpochMs = 500L,
        )
        val cache = FakeBarcodeCache(mutableMapOf(existing.barcode to existing))
        val vm = createViewModel(cache = cache)

        vm.onIntent(BarcodeIntent.StartEditExistingProduct(existing, today, MealSlot.DINNER, "en"))
        assertEquals(BarcodeFlowStep.REVIEW_EDIT, vm.state.value.step)
        assertEquals("Old Name", vm.state.value.editor.productName)

        vm.onIntent(BarcodeIntent.UpdateEditorName("Fixed Name"))
        vm.onIntent(BarcodeIntent.SaveProduct)
        advanceUntilIdle()

        val saved = cache.map["599999"]
        assertNotNull(saved)
        assertEquals("Fixed Name", saved.productName)
        assertTrue(saved.isUserOverride)
        assertEquals(500L, saved.cachedAtEpochMs)
    }

    private fun createViewModel(
        scanResult: Result<String?> = Result.success(null),
        cache: FakeBarcodeCache = FakeBarcodeCache(),
        analyzer: GeminiLabelAnalyzer = object : GeminiLabelAnalyzer {
            override suspend fun analyzeFrontPhoto(apiKey: String, photoJpegBase64: String, languageTag: String, modelId: String): OperationResult<FrontPhotoExtraction, BarcodeAiError> =
                OperationResult.Success(FrontPhotoExtraction())
            override suspend fun analyzeNutritionLabel(apiKey: String, photoJpegBase64: String, languageTag: String, modelId: String): OperationResult<NutritionLabelExtraction, BarcodeAiError> =
                OperationResult.Success(NutritionLabelExtraction())
        },
        photos: MealPhotoStorage = object : MealPhotoStorage {
            override suspend fun deleteIfExists(relativePath: String) = Unit
            override suspend fun readBytes(relativePath: String): ByteArray = byteArrayOf(1)
            override fun resolveDisplayModel(relativePath: String): Any = relativePath
        },
    ): BarcodeViewModel {
        val scanner = object : BarcodeScannerBridge {
            override fun isAvailable(): Boolean = true
            override suspend fun scanBarcode(): Result<String?> = scanResult
        }
        val off = object : OpenFoodFactsClient {
            override suspend fun fetchByBarcode(barcode: String, languageTag: String): OperationResult<CachedProduct, OpenFoodFactsError> =
                OperationResult.Error(OpenFoodFactsError.NotFound)
            override suspend fun searchProducts(query: String, languageTag: String, pageSize: Int): OperationResult<List<CachedProduct>, OpenFoodFactsError> =
                OperationResult.Success(emptyList())
        }
        val keys = object : GeminiKeyRepository {
            override fun observeHasApiKey(): Flow<Boolean> = MutableStateFlow(true)
            override fun getApiKey(): String = "valid-key"
            override fun saveApiKey(apiKey: String): OperationResult<Unit, SettingsError> = OperationResult.Success(Unit)
            override fun clearApiKey(): OperationResult<Unit, SettingsError> = OperationResult.Success(Unit)
            override fun refreshKeyStatus() = Unit
        }
        val prefs = object : AppPreferencesRepository {
            override fun observePreferences(): Flow<AppPreferences> = MutableStateFlow(AppPreferences(aiModelTier = AiModelTier.FAST))
            override suspend fun setLanguageTag(languageTag: String?): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
            override suspend fun setThemeMode(themeMode: ThemeMode): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
            override suspend fun setAiModelTier(aiModelTier: AiModelTier): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
            override suspend fun setOnboardingCompleted(completed: Boolean): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
            override suspend fun setHealthConnectSyncEnabled(enabled: Boolean): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
            override suspend fun setModelOverrides(fastModelId: String?, complexModelId: String?, liteModelId: String?): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
        }
        return BarcodeViewModel(
            barcodeScannerBridge = scanner,
            lookupBarcodeUseCase = LookupBarcodeUseCase(cache, off),
            analyzeBarcodeLabelUseCase = AnalyzeBarcodeLabelUseCase(keys, prefs, photos, analyzer),
            mergeLabelExtractionsUseCase = MergeLabelExtractionsUseCase(),
            saveBarcodeProductUseCase = SaveBarcodeProductUseCase(cache, photos),
            geminiKeyRepository = keys,
            mealPhotoStorage = photos,
        )
    }

    private class FakeBarcodeCache(val map: MutableMap<String, CachedProduct> = mutableMapOf()) : BarcodeCacheRepository {
        override suspend fun getByBarcode(barcode: String): OperationResult<CachedProduct?, BarcodeCacheError> = OperationResult.Success(map[barcode])
        override suspend fun getAll(): OperationResult<List<CachedProduct>, BarcodeCacheError> = OperationResult.Success(map.values.toList())
        override suspend fun save(product: CachedProduct, forceOverwrite: Boolean): OperationResult<Boolean, BarcodeCacheError> {
            map[product.barcode] = product
            return OperationResult.Success(true)
        }
        override suspend fun deleteByBarcode(barcode: String): OperationResult<Unit, BarcodeCacheError> {
            map.remove(barcode)
            return OperationResult.Success(Unit)
        }
        override suspend fun clearAll(): OperationResult<Unit, BarcodeCacheError> {
            map.clear()
            return OperationResult.Success(Unit)
        }
    }
}
