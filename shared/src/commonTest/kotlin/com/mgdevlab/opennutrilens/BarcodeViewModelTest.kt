package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferences
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesError
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.domain.preferences.ThemeMode
import com.mgdevlab.opennutrilens.core.platform.BarcodeScannerBridge
import com.mgdevlab.opennutrilens.core.platform.MealPhotoStorage
import com.mgdevlab.opennutrilens.features.barcode.domain.AiPortionSuggestion
import com.mgdevlab.opennutrilens.features.barcode.domain.AnalyzeBarcodeLabelUseCase
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeAiError
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheError
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheRepository
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCustomPortion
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
import com.mgdevlab.opennutrilens.features.barcode.presentation.BarcodeProductValidationError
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
    fun startScanSessionStaysInScanningAndBackEmitsPopBack() = runTest(testDispatcher) {
        val vm = createViewModel(scanResult = Result.success(null))
        vm.onIntent(BarcodeIntent.StartScanSession(today, MealSlot.BREAKFAST, "en"))
        advanceUntilIdle()
        assertEquals(BarcodeFlowStep.SCANNING, vm.state.value.step)

        vm.onIntent(BarcodeIntent.NavigateBack)
        assertEquals(BarcodeEffect.PopBack, vm.effects.first())
    }

    @Test
    fun externalScannerFallbackCancelEmitsPopBack() = runTest(testDispatcher) {
        val vm = createViewModel(scanResult = Result.success(null))
        vm.onIntent(BarcodeIntent.StartScanSession(today, MealSlot.BREAKFAST, "en"))
        vm.onIntent(BarcodeIntent.LaunchExternalScanner)
        advanceUntilIdle()
        assertEquals(BarcodeEffect.PopBack, vm.effects.first())
    }

    @Test
    fun inAppBarcodeScanTriggersLookupOnceAndIgnoresDuplicate() = runTest(testDispatcher) {
        val vm = createViewModel()
        vm.onIntent(BarcodeIntent.StartScanSession(today, MealSlot.LUNCH, "hu"))
        vm.onIntent(BarcodeIntent.OnBarcodeScanned("5990001112223"))
        vm.onIntent(BarcodeIntent.OnBarcodeScanned("9999999999999"))
        advanceUntilIdle()

        assertEquals(BarcodeFlowStep.NOT_FOUND, vm.state.value.step)
        assertEquals("5990001112223", vm.state.value.barcode)
    }

    @Test
    fun editorProductPhotoCaptureAndRemoveUpdateEditorWithoutAi() = runTest(testDispatcher) {
        val existing = CachedProduct(
            barcode = "599888",
            productName = "Test Product",
            caloriesPer100g = 120.0,
            proteinPer100g = 10.0,
            carbsPer100g = 12.0,
            fatPer100g = 3.0,
            source = BarcodeSource.OPEN_FOOD_FACTS,
            imageUrl = "https://example.com/old.jpg",
            cachedAtEpochMs = 1L,
            updatedAtEpochMs = 1L,
        )
        val vm = createViewModel(cache = FakeBarcodeCache(mutableMapOf(existing.barcode to existing)))
        vm.onIntent(BarcodeIntent.StartEditExistingProduct(existing, today, MealSlot.DINNER, "hu"))

        // Open camera capture step and navigate back
        vm.onIntent(BarcodeIntent.StartProductPhotoCapture)
        assertEquals(BarcodeFlowStep.CAPTURE_PRODUCT_PHOTO, vm.state.value.step)
        vm.onIntent(BarcodeIntent.NavigateBack)
        assertEquals(BarcodeFlowStep.REVIEW_EDIT, vm.state.value.step)

        // Capture a new product photo -> returns straight to REVIEW_EDIT with no AI job running
        vm.onIntent(BarcodeIntent.StartProductPhotoCapture)
        vm.onIntent(BarcodeIntent.OnProductPhotoCaptured("meal_photos/new_product.jpg"))
        assertEquals(BarcodeFlowStep.REVIEW_EDIT, vm.state.value.step)
        assertEquals("meal_photos/new_product.jpg", vm.state.value.editor.frontPhotoPath)
        assertEquals(StepJobStatus.IDLE, vm.state.value.frontStatus)

        // Remove photo clears both local and remote image URLs
        vm.onIntent(BarcodeIntent.RemoveFrontPhoto)
        assertNull(vm.state.value.editor.frontPhotoPath)
        assertNull(vm.state.value.editor.remoteImageUrl)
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
        vm.onIntent(BarcodeIntent.OnBarcodeScanned("5990001112223"))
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

    @Test
    fun editExistingProductAutoPopulatesWholePackagePortionAndSyncsOnPackageWeightEdit() = runTest(testDispatcher) {
        val existing = CachedProduct(
            barcode = "5991112223334",
            productName = "Greek Yogurt",
            caloriesPer100g = 97.0,
            proteinPer100g = 9.0,
            carbsPer100g = 3.6,
            fatPer100g = 5.0,
            packageWeightG = 400.0,
            source = BarcodeSource.OPEN_FOOD_FACTS,
            cachedAtEpochMs = 100L,
            updatedAtEpochMs = 100L,
        )
        val vm = createViewModel(cache = FakeBarcodeCache(mutableMapOf(existing.barcode to existing)))
        vm.onIntent(BarcodeIntent.StartEditExistingProduct(existing, today, MealSlot.BREAKFAST, "en"))

        val initialWhole = vm.state.value.editor.customPortions.firstOrNull {
            it.id == BarcodeCustomPortion.WHOLE_PACKAGE_ID
        }
        assertNotNull(initialWhole)
        assertEquals("400", initialWhole.gramsInput)
        assertEquals(false, initialWhole.isAiSuggested)

        // Package weight -> whole-package portion sync
        vm.onIntent(BarcodeIntent.UpdateEditorPackageWeight("450"))
        assertEquals(
            "450",
            vm.state.value.editor.customPortions.first { it.id == BarcodeCustomPortion.WHOLE_PACKAGE_ID }.gramsInput,
        )

        // Whole-package portion -> package weight bi-directional sync
        vm.onIntent(BarcodeIntent.UpdateCustomPortionWeight(BarcodeCustomPortion.WHOLE_PACKAGE_ID, "500"))
        assertEquals("500", vm.state.value.editor.packageWeightInput)

        // Removing whole-package row marks dismissed; subsequent package edits do not re-add it
        vm.onIntent(BarcodeIntent.RemoveCustomPortion(BarcodeCustomPortion.WHOLE_PACKAGE_ID))
        assertTrue(vm.state.value.editor.customPortions.none { it.id == BarcodeCustomPortion.WHOLE_PACKAGE_ID })
        vm.onIntent(BarcodeIntent.UpdateEditorPackageWeight("600"))
        assertTrue(vm.state.value.editor.customPortions.none { it.id == BarcodeCustomPortion.WHOLE_PACKAGE_ID })
    }

    @Test
    fun aiMergeAutoAddsBadgedPortionsAndSupportsInlineEditAndDelete() = runTest(testDispatcher) {
        val cache = FakeBarcodeCache()
        val analyzer = object : GeminiLabelAnalyzer {
            override suspend fun analyzeFrontPhoto(
                apiKey: String,
                photoJpegBase64: String,
                languageTag: String,
                modelId: String,
            ): OperationResult<FrontPhotoExtraction, BarcodeAiError> = OperationResult.Success(
                FrontPhotoExtraction(
                    productName = "Oat Biscuits",
                    packageWeightG = 200.0,
                    suggestedPortions = listOf(AiPortionSuggestion("Half pack", 100.0)),
                ),
            )

            override suspend fun analyzeNutritionLabel(
                apiKey: String,
                photoJpegBase64: String,
                languageTag: String,
                modelId: String,
            ): OperationResult<NutritionLabelExtraction, BarcodeAiError> = OperationResult.Success(
                NutritionLabelExtraction(
                    caloriesPer100g = 450.0,
                    proteinPer100g = 8.0,
                    carbsPer100g = 62.0,
                    fatPer100g = 18.0,
                    suggestedPortions = listOf(AiPortionSuggestion("1 slice", 25.0)),
                ),
            )
        }
        val vm = createViewModel(cache = cache, analyzer = analyzer)
        vm.onIntent(BarcodeIntent.StartScanSession(today, MealSlot.SNACK, "en"))
        vm.onIntent(BarcodeIntent.OnBarcodeScanned("5995556667778"))
        advanceUntilIdle()
        vm.onIntent(BarcodeIntent.StartAiLabelScan)
        vm.onIntent(BarcodeIntent.OnFrontPhotoCaptured("meal_photos/f.jpg"))
        vm.onIntent(BarcodeIntent.OnBackPhotoCaptured("meal_photos/b.jpg"))
        advanceUntilIdle()

        val portions = vm.state.value.editor.customPortions
        val slice = portions.firstOrNull { it.label == "1 slice" }
        val half = portions.firstOrNull { it.label == "Half pack" }
        assertNotNull(slice)
        assertNotNull(half)
        assertTrue(slice.isAiSuggested)
        assertTrue(half.isAiSuggested)

        vm.onIntent(BarcodeIntent.UpdateCustomPortionWeight(slice.id, "30"))
        vm.onIntent(BarcodeIntent.RemoveCustomPortion(half.id))
        vm.onIntent(BarcodeIntent.SaveProduct)
        advanceUntilIdle()

        val saved = cache.map["5995556667778"]
        assertNotNull(saved)
        val savedSlice = saved.customPortions.firstOrNull { it.label == "1 slice" }
        assertNotNull(savedSlice)
        assertEquals(30.0, savedSlice.grams)
        assertTrue(savedSlice.isAiSuggested)
        assertTrue(saved.customPortions.none { it.label == "Half pack" })
    }

    @Test
    fun customPortionDialogValidationAndInvalidPortionSaveGuard() = runTest(testDispatcher) {
        val existing = CachedProduct(
            barcode = "599777",
            productName = "Cottage Cheese",
            caloriesPer100g = 98.0,
            proteinPer100g = 13.0,
            carbsPer100g = 3.0,
            fatPer100g = 4.0,
            source = BarcodeSource.MANUAL,
            cachedAtEpochMs = 1L,
            updatedAtEpochMs = 1L,
        )
        val vm = createViewModel(cache = FakeBarcodeCache(mutableMapOf(existing.barcode to existing)))
        vm.onIntent(BarcodeIntent.StartEditExistingProduct(existing, today, MealSlot.LUNCH, "en"))

        vm.onIntent(BarcodeIntent.OpenCustomPortionDialog)
        vm.onIntent(BarcodeIntent.ConfirmCustomPortionDialog)
        assertTrue(vm.state.value.editor.portionDialog?.isLabelError == true)
        assertTrue(vm.state.value.editor.portionDialog?.isWeightError == true)

        vm.onIntent(BarcodeIntent.UpdateCustomPortionDialogLabel("Big spoon"))
        vm.onIntent(BarcodeIntent.UpdateCustomPortionDialogWeight("45"))
        vm.onIntent(BarcodeIntent.ConfirmCustomPortionDialog)
        assertNull(vm.state.value.editor.portionDialog)
        val added = vm.state.value.editor.customPortions.single()
        assertEquals("Big spoon", added.label)
        assertEquals("45", added.gramsInput)
        assertEquals(false, added.isAiSuggested)

        // Blank inline weight blocks save
        vm.onIntent(BarcodeIntent.UpdateCustomPortionWeight(added.id, ""))
        vm.onIntent(BarcodeIntent.SaveProduct)
        assertEquals(BarcodeProductValidationError.INVALID_CUSTOM_PORTIONS, vm.state.value.editor.validationError)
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
