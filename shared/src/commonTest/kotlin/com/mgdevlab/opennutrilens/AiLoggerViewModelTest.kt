package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferences
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesError
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.domain.preferences.ThemeMode
import com.mgdevlab.opennutrilens.core.platform.MealPhotoStorage
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiLoggerError
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiMealAnalysisRequest
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiMealAnalysisResult
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiMealRefinementRequest
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiParsedItem
import com.mgdevlab.opennutrilens.features.ailogger.domain.AnalyzeMealUseCase
import com.mgdevlab.opennutrilens.features.ailogger.domain.GeminiMealAnalyzer
import com.mgdevlab.opennutrilens.features.ailogger.domain.RefineMealUseCase
import com.mgdevlab.opennutrilens.features.ailogger.domain.SaveAiMealUseCase
import com.mgdevlab.opennutrilens.features.ailogger.presentation.AiLoggerEffect
import com.mgdevlab.opennutrilens.features.ailogger.presentation.AiLoggerIntent
import com.mgdevlab.opennutrilens.features.ailogger.presentation.AiLoggerViewModel
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheError
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheRepository
import com.mgdevlab.opennutrilens.features.barcode.domain.CachedProduct
import com.mgdevlab.opennutrilens.features.meallogger.domain.BaseFoodCatalog
import com.mgdevlab.opennutrilens.features.meallogger.domain.BaseFoodCategory
import com.mgdevlab.opennutrilens.features.meallogger.domain.BaseFoodItem
import com.mgdevlab.opennutrilens.features.meallogger.domain.SaveMealAsTemplateUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.SearchLocalFoodsUseCase
import com.mgdevlab.opennutrilens.features.meals.domain.AiConfidence
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealError
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.SavedTemplate
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateRepository
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyRepository
import com.mgdevlab.opennutrilens.features.settings.domain.SettingsError
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class AiLoggerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testDate = LocalDate(2026, 12, 23)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun reactsToApiKeyChangesAndPreservesDraftOnError() = runTest(testDispatcher) {
        val keyRepo = FakeKeyRepo(initial = null)
        val photoStorage = RecordingPhotoStorage()
        var failNext = true
        val analyzer = FakeAnalyzer(
            onAnalyze = { req ->
                if (failNext) {
                    failNext = false
                    OperationResult.Error(AiLoggerError.OfflineOrNetwork)
                } else {
                    OperationResult.Success(sampleResult(req.modelTier, req.modelId))
                }
            },
        )
        val vm = createViewModel(keyRepo, photoStorage, analyzer)
        advanceUntilIdle()
        assertFalse(vm.state.value.hasApiKey)

        keyRepo.saveApiKey("AIzaNewKey")
        advanceUntilIdle()
        assertTrue(vm.state.value.hasApiKey)

        vm.onIntent(AiLoggerIntent.StartSession(MealSlot.LUNCH, testDate, "hu"))
        vm.onIntent(AiLoggerIntent.AttachPhoto("meal_photos/1.jpg"))
        vm.onIntent(AiLoggerIntent.UpdatePromptText("gulyás"))
        vm.onIntent(AiLoggerIntent.Analyze)
        advanceUntilIdle()

        // Error preserves photo & prompt
        assertEquals(AiLoggerError.OfflineOrNetwork, vm.state.value.inputError)
        assertEquals("meal_photos/1.jpg", vm.state.value.attachedPhotoPath)
        assertEquals("gulyás", vm.state.value.promptText)

        // Retry succeeds
        vm.onIntent(AiLoggerIntent.RetryAnalysis)
        advanceUntilIdle()
        assertNull(vm.state.value.inputError)
        assertNotNull(vm.state.value.draft)
        assertEquals(AiLoggerEffect.NavigateToPreview, vm.effects.first())
    }

    @Test
    fun cleansUpReplacedAndDiscardedPhotosButKeepsSavedPhoto() = runTest(testDispatcher) {
        val photoStorage = RecordingPhotoStorage()
        val analyzer = FakeAnalyzer(
            onAnalyze = { req -> OperationResult.Success(sampleResult(req.modelTier, req.modelId)) },
        )
        val vm = createViewModel(FakeKeyRepo("valid"), photoStorage, analyzer)
        vm.onIntent(AiLoggerIntent.StartSession(MealSlot.DINNER, testDate, "en"))
        vm.onIntent(AiLoggerIntent.AttachPhoto("meal_photos/old.jpg"))
        vm.onIntent(AiLoggerIntent.AttachPhoto("meal_photos/new.jpg"))
        advanceUntilIdle()

        assertTrue("meal_photos/old.jpg" in photoStorage.deleted)
        assertFalse("meal_photos/new.jpg" in photoStorage.deleted)

        vm.onIntent(AiLoggerIntent.Analyze)
        advanceUntilIdle()
        vm.onIntent(AiLoggerIntent.SaveMeal)
        advanceUntilIdle()

        assertFalse("meal_photos/new.jpg" in photoStorage.deleted)
    }

    @Test
    fun reanalyzeWithComplexHidesButtonAndRefinementClearsInput() = runTest(testDispatcher) {
        val analyzer = FakeAnalyzer(
            onAnalyze = { req -> OperationResult.Success(sampleResult(req.modelTier, req.modelId)) },
            onRefine = { req ->
                OperationResult.Success(
                    sampleResult(req.modelTier, req.modelId).copy(mealName = "Refined Meal"),
                )
            },
        )
        val vm = createViewModel(FakeKeyRepo("valid"), RecordingPhotoStorage(), analyzer)
        vm.onIntent(AiLoggerIntent.StartSession(MealSlot.BREAKFAST, testDate, "en"))
        vm.onIntent(AiLoggerIntent.UpdatePromptText("eggs"))
        vm.onIntent(AiLoggerIntent.Analyze)
        advanceUntilIdle()

        assertTrue(vm.state.value.showReanalyzeWithComplex)

        vm.onIntent(AiLoggerIntent.ReanalyzeWithComplex)
        advanceUntilIdle()
        assertEquals(AiModelTier.COMPLEX, vm.state.value.draft?.usedModelTier)
        assertFalse(vm.state.value.showReanalyzeWithComplex)

        vm.onIntent(AiLoggerIntent.UpdateRefinementInput("3 eggs, no oil"))
        vm.onIntent(AiLoggerIntent.SubmitRefinement)
        advanceUntilIdle()
        assertEquals("Refined Meal", vm.state.value.draft?.mealName)
        assertEquals("", vm.state.value.refinementInput)
    }

    @Test
    fun dictationLanguageDefaultsToAppLocaleAndCanBeOverridden() = runTest(testDispatcher) {
        val analyzer = FakeAnalyzer(
            onAnalyze = { req -> OperationResult.Success(sampleResult(req.modelTier, req.modelId)) },
        )
        val vm = createViewModel(FakeKeyRepo("valid"), RecordingPhotoStorage(), analyzer)
        vm.onIntent(AiLoggerIntent.StartSession(MealSlot.LUNCH, testDate, "hu"))
        assertEquals("hu", vm.state.value.effectiveDictationLanguageTag)

        vm.onIntent(AiLoggerIntent.SelectDictationLanguage("en"))
        assertEquals("en", vm.state.value.effectiveDictationLanguageTag)
        assertEquals("hu", vm.state.value.languageTag)
    }

    @Test
    fun searchFirstIngredientPickerFiltersAndAddsLocalFood() = runTest(testDispatcher) {
        val analyzer = FakeAnalyzer(
            onAnalyze = { req -> OperationResult.Success(sampleResult(req.modelTier, req.modelId)) },
        )
        val baseCatalog = object : BaseFoodCatalog {
            private val items = listOf(
                BaseFoodItem(
                    id = "chicken",
                    category = BaseFoodCategory.MEAT_POULTRY_FISH,
                    nameEn = "Chicken breast",
                    nameHu = "Csirkemell",
                    nameSk = "Kuracie prsia",
                    caloriesPer100g = 165.0,
                    proteinPer100g = 31.0,
                    carbsPer100g = 0.0,
                    fatPer100g = 3.6,
                ),
                BaseFoodItem(
                    id = "rice",
                    category = BaseFoodCategory.BAKERY_GRAINS,
                    nameEn = "White rice",
                    nameHu = "Fehér rizs",
                    nameSk = "Biela ryža",
                    caloriesPer100g = 130.0,
                    proteinPer100g = 2.7,
                    carbsPer100g = 28.0,
                    fatPer100g = 0.3,
                ),
            )
            override fun getAll(): List<BaseFoodItem> = items
            override fun getPopularDefaults(limit: Int): List<BaseFoodItem> = items.take(limit)
        }
        val barcodeRepo = object : BarcodeCacheRepository {
            override suspend fun getByBarcode(barcode: String): OperationResult<CachedProduct?, BarcodeCacheError> =
                OperationResult.Success(null)
            override suspend fun getAll(): OperationResult<List<CachedProduct>, BarcodeCacheError> =
                OperationResult.Success(emptyList())
            override suspend fun save(
                product: CachedProduct,
                forceOverwrite: Boolean,
            ): OperationResult<Boolean, BarcodeCacheError> = OperationResult.Success(true)
            override suspend fun deleteByBarcode(barcode: String): OperationResult<Unit, BarcodeCacheError> =
                OperationResult.Success(Unit)
            override suspend fun clearAll(): OperationResult<Unit, BarcodeCacheError> =
                OperationResult.Success(Unit)
        }
        val searchUseCase = SearchLocalFoodsUseCase(
            baseFoodCatalog = baseCatalog,
            mealRepository = FakeMealRepo(),
            templateRepository = FakeTemplateRepo(),
            barcodeCacheRepository = barcodeRepo,
        )
        val prefs = FakePrefsRepo()
        val keyRepo = FakeKeyRepo("valid")
        val photoStorage = RecordingPhotoStorage()
        val vm = AiLoggerViewModel(
            geminiKeyRepository = keyRepo,
            mealPhotoStorage = photoStorage,
            analyzeMealUseCase = AnalyzeMealUseCase(keyRepo, prefs, photoStorage, analyzer),
            refineMealUseCase = RefineMealUseCase(keyRepo, prefs, photoStorage, analyzer),
            saveAiMealUseCase = SaveAiMealUseCase(FakeMealRepo(), SaveMealAsTemplateUseCase(FakeTemplateRepo())),
            searchLocalFoodsUseCase = searchUseCase,
        )

        vm.onIntent(AiLoggerIntent.StartSession(MealSlot.LUNCH, testDate, "hu"))
        vm.onIntent(AiLoggerIntent.UpdatePromptText("gulyás"))
        vm.onIntent(AiLoggerIntent.Analyze)
        advanceUntilIdle()

        vm.onIntent(AiLoggerIntent.OpenAddItem(isHiddenFat = false))
        advanceUntilIdle()
        assertEquals(2, vm.state.value.ingredientSearchResults.size)

        vm.onIntent(AiLoggerIntent.UpdateIngredientSearchQuery("csirke"))
        assertEquals(1, vm.state.value.ingredientSearchResults.size)
        val chicken = vm.state.value.ingredientSearchResults.first()
        assertEquals("Csirkemell", chicken.title)

        vm.onIntent(AiLoggerIntent.AddIngredientFromSearch(chicken, 150.0))
        assertNull(vm.state.value.addingItemMode)
        assertTrue(vm.state.value.draft?.items?.any { it.name == "Csirkemell" && it.grams == 150.0 } == true)
    }

    @Test
    fun leavePreviewRequiresConfirmationWhenDraftExists() = runTest(testDispatcher) {
        val analyzer = FakeAnalyzer(
            onAnalyze = { req -> OperationResult.Success(sampleResult(req.modelTier, req.modelId)) },
        )
        val vm = createViewModel(FakeKeyRepo("valid"), RecordingPhotoStorage(), analyzer)
        vm.onIntent(AiLoggerIntent.StartSession(MealSlot.LUNCH, testDate, "hu"))
        vm.onIntent(AiLoggerIntent.UpdatePromptText("gulyás"))
        vm.onIntent(AiLoggerIntent.Analyze)
        advanceUntilIdle()
        // Drain NavigateToPreview effect
        assertEquals(AiLoggerEffect.NavigateToPreview, vm.effects.first())

        vm.onIntent(AiLoggerIntent.RequestLeavePreview)
        assertTrue(vm.state.value.showDiscardPreviewDialog)

        vm.onIntent(AiLoggerIntent.DismissLeavePreview)
        assertFalse(vm.state.value.showDiscardPreviewDialog)
        assertNotNull(vm.state.value.draft)

        vm.onIntent(AiLoggerIntent.RequestLeavePreview)
        assertTrue(vm.state.value.showDiscardPreviewDialog)
        vm.onIntent(AiLoggerIntent.ConfirmLeavePreview)
        assertFalse(vm.state.value.showDiscardPreviewDialog)
        assertEquals(AiLoggerEffect.PopPreview, vm.effects.first())
    }

    private fun createViewModel(
        keyRepo: GeminiKeyRepository,
        photoStorage: MealPhotoStorage,
        analyzer: GeminiMealAnalyzer,
    ): AiLoggerViewModel {
        val prefs = FakePrefsRepo()
        return AiLoggerViewModel(
            geminiKeyRepository = keyRepo,
            mealPhotoStorage = photoStorage,
            analyzeMealUseCase = AnalyzeMealUseCase(keyRepo, prefs, photoStorage, analyzer),
            refineMealUseCase = RefineMealUseCase(keyRepo, prefs, photoStorage, analyzer),
            saveAiMealUseCase = SaveAiMealUseCase(FakeMealRepo(), SaveMealAsTemplateUseCase(FakeTemplateRepo())),
        )
    }

    private fun sampleResult(tier: AiModelTier, modelId: String) = AiMealAnalysisResult(
        mealName = "Gulyás",
        confidence = AiConfidence.LOW,
        items = listOf(AiParsedItem("Gulyás", 300.0, 280.0, 20.0, 22.0, 12.0, false)),
        hiddenFats = emptyList(),
        assumptions = "Estimated portion.",
        usedModelTier = tier,
        usedModelId = modelId,
    )

    private class FakeKeyRepo(initial: String?) : GeminiKeyRepository {
        private var key: String? = initial
        private val hasKey = MutableStateFlow(!initial.isNullOrBlank())
        override fun observeHasApiKey(): Flow<Boolean> = hasKey
        override fun getApiKey(): String? = key
        override fun saveApiKey(apiKey: String): OperationResult<Unit, SettingsError> {
            key = apiKey
            hasKey.value = apiKey.isNotBlank()
            return OperationResult.Success(Unit)
        }
        override fun clearApiKey(): OperationResult<Unit, SettingsError> {
            key = null
            hasKey.value = false
            return OperationResult.Success(Unit)
        }
        override fun refreshKeyStatus() {
            hasKey.value = !key.isNullOrBlank()
        }
    }

    private class RecordingPhotoStorage : MealPhotoStorage {
        val deleted = mutableListOf<String>()
        override suspend fun deleteIfExists(relativePath: String) {
            deleted.add(relativePath)
        }
        override suspend fun readBytes(relativePath: String): ByteArray? = byteArrayOf(1, 2, 3)
        override fun resolveDisplayModel(relativePath: String): Any? = relativePath
    }

    private class FakeAnalyzer(
        private val onAnalyze: (AiMealAnalysisRequest) -> OperationResult<AiMealAnalysisResult, AiLoggerError>,
        private val onRefine: (AiMealRefinementRequest) -> OperationResult<AiMealAnalysisResult, AiLoggerError> = {
            OperationResult.Error(AiLoggerError.MalformedResponse)
        },
    ) : GeminiMealAnalyzer {
        override suspend fun analyzeMeal(apiKey: String, request: AiMealAnalysisRequest) = onAnalyze(request)
        override suspend fun refineMeal(apiKey: String, request: AiMealRefinementRequest) = onRefine(request)
    }

    private class FakePrefsRepo : AppPreferencesRepository {
        private val flow = MutableStateFlow(AppPreferences(aiModelTier = AiModelTier.FAST))
        override fun observePreferences(): Flow<AppPreferences> = flow
        override suspend fun setLanguageTag(languageTag: String?): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
        override suspend fun setThemeMode(themeMode: ThemeMode): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
        override suspend fun setAiModelTier(aiModelTier: AiModelTier): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
        override suspend fun setOnboardingCompleted(completed: Boolean): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
        override suspend fun setHealthConnectSyncEnabled(enabled: Boolean): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
        override suspend fun setModelOverrides(fastModelId: String?, complexModelId: String?, liteModelId: String?): OperationResult<Unit, AppPreferencesError> =
            OperationResult.Success(Unit)
    }

    private class FakeMealRepo : MealRepository {
        override fun observeMealsForDate(date: LocalDate): Flow<List<LoggedMeal>> = flowOf(emptyList())
        override fun observeRecentMeals(limit: Int): Flow<List<LoggedMeal>> = flowOf(emptyList())
        override suspend fun getRecentMeals(limit: Int): OperationResult<List<LoggedMeal>, MealError> = OperationResult.Success(emptyList())
        override suspend fun getMealByUuid(uuid: String): OperationResult<LoggedMeal?, MealError> = OperationResult.Success(null)
        override suspend fun getMealByHealthConnectRecordId(recordId: String): OperationResult<LoggedMeal?, MealError> =
            OperationResult.Success(null)
        override suspend fun getAllMeals(): OperationResult<List<LoggedMeal>, MealError> = OperationResult.Success(emptyList())
        override suspend fun upsertMeal(meal: LoggedMeal): OperationResult<Unit, MealError> = OperationResult.Success(Unit)
        override suspend fun upsertIfNewer(meal: LoggedMeal): OperationResult<Boolean, MealError> = OperationResult.Success(true)
        override suspend fun deleteMeal(uuid: String): OperationResult<Unit, MealError> = OperationResult.Success(Unit)
        override suspend fun clearAll(): OperationResult<Unit, MealError> = OperationResult.Success(Unit)
    }

    private class FakeTemplateRepo : TemplateRepository {
        override fun observeTemplates(): Flow<List<SavedTemplate>> = flowOf(emptyList())
        override suspend fun getTemplateByUuid(uuid: String): OperationResult<SavedTemplate?, MealError> = OperationResult.Success(null)
        override suspend fun getAllTemplates(): OperationResult<List<SavedTemplate>, MealError> = OperationResult.Success(emptyList())
        override suspend fun upsertTemplate(template: SavedTemplate): OperationResult<Unit, MealError> = OperationResult.Success(Unit)
        override suspend fun markTemplateUsed(uuid: String, usedAtEpochMs: Long): OperationResult<Unit, MealError> =
            OperationResult.Success(Unit)
        override suspend fun deleteTemplate(uuid: String): OperationResult<Unit, MealError> = OperationResult.Success(Unit)
        override suspend fun clearAll(): OperationResult<Unit, MealError> = OperationResult.Success(Unit)
    }
}
