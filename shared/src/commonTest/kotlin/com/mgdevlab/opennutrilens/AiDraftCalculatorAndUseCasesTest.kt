package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferences
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesError
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.domain.preferences.ThemeMode
import com.mgdevlab.opennutrilens.core.platform.MealPhotoStorage
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiDraftCalculator
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiLoggerError
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiMealAnalysisRequest
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiMealAnalysisResult
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiMealRefinementRequest
import com.mgdevlab.opennutrilens.features.ailogger.domain.AiParsedItem
import com.mgdevlab.opennutrilens.features.ailogger.domain.AnalyzeMealUseCase
import com.mgdevlab.opennutrilens.features.ailogger.domain.GeminiMealAnalyzer
import com.mgdevlab.opennutrilens.features.ailogger.domain.SaveAiMealUseCase
import com.mgdevlab.opennutrilens.features.meallogger.domain.SaveMealAsTemplateUseCase
import com.mgdevlab.opennutrilens.features.meals.domain.AiConfidence
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealError
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import com.mgdevlab.opennutrilens.features.meals.domain.MealSource
import com.mgdevlab.opennutrilens.features.meals.domain.SavedTemplate
import com.mgdevlab.opennutrilens.features.meals.domain.TemplateRepository
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyRepository
import com.mgdevlab.opennutrilens.features.settings.domain.SettingsError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class AiDraftCalculatorAndUseCasesTest {

    @Test
    fun proportionalScalingIsDriftFreeAndRespectsManualOverride() {
        val analysis = AiMealAnalysisResult(
            mealName = "Chicken & Rice",
            confidence = AiConfidence.HIGH,
            items = listOf(
                AiParsedItem("Chicken", 150.0, 240.0, 45.0, 0.0, 5.0, isHiddenFat = false),
            ),
            hiddenFats = emptyList(),
            assumptions = null,
            usedModelTier = AiModelTier.FAST,
            usedModelId = "gemini-flash-latest",
        )
        var counter = 0
        val draft = AiDraftCalculator.fromAnalysisResult(analysis) { "id_${++counter}" }
        val item = draft.items.first()

        val doubled = AiDraftCalculator.scaleItemGrams(item, 300.0)
        assertEquals(300.0, doubled.grams)
        assertEquals(480.0, doubled.caloriesKcal)
        assertEquals(90.0, doubled.proteinG)

        val zeroed = AiDraftCalculator.scaleItemGrams(doubled, 0.0)
        assertEquals(0.0, zeroed.caloriesKcal)

        // Back to 75g -> exact half of baseline 150g (no drift)
        val halved = AiDraftCalculator.scaleItemGrams(zeroed, 75.0)
        assertEquals(120.0, halved.caloriesKcal)
        assertEquals(22.5, halved.proteinG)

        // Manual override keeps overridden macros when grams change
        val overridden = AiDraftCalculator.overrideItemMacros(halved, 999.0, 50.0, 40.0, 30.0)
        assertTrue(overridden.isMacroOverridden)
        val scaledAfterOverride = AiDraftCalculator.scaleItemGrams(overridden, 200.0)
        assertEquals(200.0, scaledAfterOverride.grams)
        assertEquals(999.0, scaledAfterOverride.caloriesKcal)

        // Reset restores proportional scaling from baseline
        val reset = AiDraftCalculator.resetItemMacroOverride(scaledAfterOverride)
        assertFalse(reset.isMacroOverridden)
        assertEquals(320.0, reset.caloriesKcal)
    }

    @Test
    fun complexButtonVisibilityMatchesTierRule() {
        assertTrue(AiDraftCalculator.shouldShowReanalyzeWithComplex(AiModelTier.LITE))
        assertTrue(AiDraftCalculator.shouldShowReanalyzeWithComplex(AiModelTier.FAST))
        assertFalse(AiDraftCalculator.shouldShowReanalyzeWithComplex(AiModelTier.COMPLEX))
    }

    @Test
    fun analyzeMealUseCaseResolvesModelOverridesAndOverrideTier() = runTest {
        var lastRequest: AiMealAnalysisRequest? = null
        val prefs = FakePrefsRepo(
            AppPreferences(
                aiModelTier = AiModelTier.FAST,
                fastModelIdOverride = "custom-flash",
                complexModelIdOverride = "custom-pro",
            ),
        )
        val analyzer = object : GeminiMealAnalyzer {
            override suspend fun analyzeMeal(
                apiKey: String,
                request: AiMealAnalysisRequest,
            ): OperationResult<AiMealAnalysisResult, AiLoggerError> {
                lastRequest = request
                return OperationResult.Success(
                    AiMealAnalysisResult("Meal", AiConfidence.HIGH, emptyList(), emptyList(), null, request.modelTier, request.modelId),
                )
            }

            override suspend fun refineMeal(
                apiKey: String,
                request: AiMealRefinementRequest,
            ): OperationResult<AiMealAnalysisResult, AiLoggerError> = error("unused")
        }
        val useCase = AnalyzeMealUseCase(
            geminiKeyRepository = FakeKeyRepo("valid-key"),
            appPreferencesRepository = prefs,
            mealPhotoStorage = FakePhotoStorage(bytes = byteArrayOf(1, 2, 3)),
            geminiMealAnalyzer = analyzer,
        )

        useCase(promptText = "rice", photoRelativePath = "meal_photos/a.jpg", languageTag = "en")
        val firstRequest = assertNotNull(lastRequest)
        assertEquals(AiModelTier.FAST, firstRequest.modelTier)
        assertEquals("custom-flash", firstRequest.modelId)
        assertTrue(!firstRequest.photoJpegBase64.isNullOrBlank())

        useCase(
            promptText = "rice",
            photoRelativePath = null,
            languageTag = "en",
            overrideTier = AiModelTier.COMPLEX,
        )
        val secondRequest = assertNotNull(lastRequest)
        assertEquals(AiModelTier.COMPLEX, secondRequest.modelTier)
        assertEquals("custom-pro", secondRequest.modelId)
    }

    @Test
    fun saveAiMealUseCaseSetsSourceHiddenFatAndOptionalTemplate() = runTest {
        val mealRepo = FakeMealRepo()
        val templateRepo = FakeTemplateRepo()
        val saveUseCase = SaveAiMealUseCase(
            mealRepository = mealRepo,
            saveMealAsTemplateUseCase = SaveMealAsTemplateUseCase(templateRepo),
        )
        val draft = AiDraftCalculator.fromAnalysisResult(
            AiMealAnalysisResult(
                mealName = "Eggs",
                confidence = AiConfidence.MEDIUM,
                items = listOf(AiParsedItem("Egg", 100.0, 143.0, 12.0, 1.0, 10.0, false)),
                hiddenFats = listOf(AiParsedItem("Butter", 10.0, 72.0, 0.0, 0.0, 8.0, true)),
                assumptions = null,
                usedModelTier = AiModelTier.FAST,
                usedModelId = "gemini-flash-latest",
            ),
        ) { "id_${kotlin.random.Random.nextInt()}" }

        val date = LocalDate(2026, 12, 23)
        val photoResult = saveUseCase(draft, MealSlot.BREAKFAST, date, "meal_photos/egg.jpg", saveAsTemplate = true)
        val savedPhoto = assertIs<OperationResult.Success<com.mgdevlab.opennutrilens.features.ailogger.domain.SaveAiMealResult, MealError>>(photoResult).data
        assertEquals(MealSource.AI_PHOTO, savedPhoto.meal.source)
        assertEquals(AiConfidence.MEDIUM, savedPhoto.meal.aiConfidence)
        assertEquals("meal_photos/egg.jpg", savedPhoto.meal.photoUri)
        assertEquals(215.0, savedPhoto.meal.totalCaloriesKcal)
        assertTrue(savedPhoto.meal.items.any { it.isHiddenFat })
        assertTrue(savedPhoto.savedTemplate)
        assertEquals(1, templateRepo.saved.size)

        val voiceResult = saveUseCase(draft, MealSlot.LUNCH, date, null, saveAsTemplate = false)
        val savedVoice = assertIs<OperationResult.Success<com.mgdevlab.opennutrilens.features.ailogger.domain.SaveAiMealResult, MealError>>(voiceResult).data
        assertEquals(MealSource.AI_VOICE, savedVoice.meal.source)
        assertFalse(savedVoice.savedTemplate)
    }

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

    private class FakePrefsRepo(prefs: AppPreferences) : AppPreferencesRepository {
        private val flow = MutableStateFlow(prefs)
        override fun observePreferences(): Flow<AppPreferences> = flow
        override suspend fun setLanguageTag(languageTag: String?): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
        override suspend fun setThemeMode(themeMode: ThemeMode): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
        override suspend fun setAiModelTier(aiModelTier: AiModelTier): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
        override suspend fun setOnboardingCompleted(completed: Boolean): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
        override suspend fun setHealthConnectSyncEnabled(enabled: Boolean): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
        override suspend fun setModelOverrides(fastModelId: String?, complexModelId: String?, liteModelId: String?): OperationResult<Unit, AppPreferencesError> =
            OperationResult.Success(Unit)
    }

    private class FakePhotoStorage(private val bytes: ByteArray? = null) : MealPhotoStorage {
        override suspend fun deleteIfExists(relativePath: String) = Unit
        override suspend fun readBytes(relativePath: String): ByteArray? = bytes
        override fun resolveDisplayModel(relativePath: String): Any? = null
    }

    private class FakeMealRepo : MealRepository {
        val saved = mutableListOf<LoggedMeal>()
        override fun observeMealsForDate(date: LocalDate): Flow<List<LoggedMeal>> = flowOf(emptyList())
        override fun observeRecentMeals(limit: Int): Flow<List<LoggedMeal>> = flowOf(emptyList())
        override suspend fun getRecentMeals(limit: Int): OperationResult<List<LoggedMeal>, MealError> = OperationResult.Success(emptyList())
        override suspend fun getMealByUuid(uuid: String): OperationResult<LoggedMeal?, MealError> = OperationResult.Success(null)
        override suspend fun getMealByHealthConnectRecordId(recordId: String): OperationResult<LoggedMeal?, MealError> =
            OperationResult.Success(null)
        override suspend fun getAllMeals(): OperationResult<List<LoggedMeal>, MealError> = OperationResult.Success(saved.toList())
        override suspend fun upsertMeal(meal: LoggedMeal): OperationResult<Unit, MealError> {
            saved.add(meal)
            return OperationResult.Success(Unit)
        }
        override suspend fun upsertIfNewer(meal: LoggedMeal): OperationResult<Boolean, MealError> {
            saved.add(meal)
            return OperationResult.Success(true)
        }
        override suspend fun deleteMeal(uuid: String): OperationResult<Unit, MealError> = OperationResult.Success(Unit)
        override suspend fun clearAll(): OperationResult<Unit, MealError> {
            saved.clear()
            return OperationResult.Success(Unit)
        }
    }

    private class FakeTemplateRepo : TemplateRepository {
        val saved = mutableListOf<SavedTemplate>()
        override fun observeTemplates(): Flow<List<SavedTemplate>> = flowOf(emptyList())
        override suspend fun getTemplateByUuid(uuid: String): OperationResult<SavedTemplate?, MealError> = OperationResult.Success(null)
        override suspend fun getAllTemplates(): OperationResult<List<SavedTemplate>, MealError> = OperationResult.Success(saved.toList())
        override suspend fun upsertTemplate(template: SavedTemplate): OperationResult<Unit, MealError> {
            saved.add(template)
            return OperationResult.Success(Unit)
        }
        override suspend fun markTemplateUsed(uuid: String, usedAtEpochMs: Long): OperationResult<Unit, MealError> =
            OperationResult.Success(Unit)
        override suspend fun deleteTemplate(uuid: String): OperationResult<Unit, MealError> = OperationResult.Success(Unit)
        override suspend fun clearAll(): OperationResult<Unit, MealError> {
            saved.clear()
            return OperationResult.Success(Unit)
        }
    }
}
