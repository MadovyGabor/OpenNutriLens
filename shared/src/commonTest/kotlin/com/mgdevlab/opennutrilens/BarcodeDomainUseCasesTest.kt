package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelConfig
import com.mgdevlab.opennutrilens.core.domain.preferences.AiModelTier
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferences
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesError
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.domain.preferences.ThemeMode
import com.mgdevlab.opennutrilens.core.platform.MealPhotoStorage
import com.mgdevlab.opennutrilens.features.barcode.domain.AnalyzeBarcodeLabelUseCase
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeAiError
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheError
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeCacheRepository
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeLookupOutcome
import com.mgdevlab.opennutrilens.features.barcode.domain.BarcodeSource
import com.mgdevlab.opennutrilens.features.barcode.domain.CachedProduct
import com.mgdevlab.opennutrilens.features.barcode.domain.FrontPhotoExtraction
import com.mgdevlab.opennutrilens.features.barcode.domain.GeminiLabelAnalyzer
import com.mgdevlab.opennutrilens.features.barcode.domain.LookupBarcodeUseCase
import com.mgdevlab.opennutrilens.features.barcode.domain.MergeLabelExtractionsUseCase
import com.mgdevlab.opennutrilens.features.barcode.domain.NutritionLabelExtraction
import com.mgdevlab.opennutrilens.features.barcode.domain.OpenFoodFactsClient
import com.mgdevlab.opennutrilens.features.barcode.domain.OpenFoodFactsError
import com.mgdevlab.opennutrilens.features.barcode.domain.ProductUnit
import com.mgdevlab.opennutrilens.features.settings.domain.GeminiKeyRepository
import com.mgdevlab.opennutrilens.features.settings.domain.SettingsError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest

class BarcodeDomainUseCasesTest {

    private val clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-06-17T12:00:00Z")
    }

    private val sampleProduct = CachedProduct(
        barcode = "5991234567890",
        productName = "Sample Kefir",
        caloriesPer100g = 55.0,
        proteinPer100g = 3.2,
        carbsPer100g = 4.5,
        fatPer100g = 2.8,
        source = BarcodeSource.OPEN_FOOD_FACTS,
        cachedAtEpochMs = 1000L,
        updatedAtEpochMs = 1000L,
    )

    @Test
    fun lookupBarcodeIsCacheFirstAndCachesRemoteHit() = runTest {
        val cache = InMemoryBarcodeCache(mutableMapOf(sampleProduct.barcode to sampleProduct.copy(isUserOverride = true)))
        var remoteCalls = 0
        val remote = object : OpenFoodFactsClient {
            override suspend fun fetchByBarcode(barcode: String, languageTag: String): OperationResult<CachedProduct, OpenFoodFactsError> {
                remoteCalls++
                return OperationResult.Success(sampleProduct.copy(barcode = barcode))
            }
            override suspend fun searchProducts(query: String, languageTag: String, pageSize: Int): OperationResult<List<CachedProduct>, OpenFoodFactsError> =
                OperationResult.Success(emptyList())
        }
        val useCase = LookupBarcodeUseCase(cache, remote, clock)

        val hit = assertIs<BarcodeLookupOutcome.Found>(useCase("5991234567890", "hu"))
        assertTrue(hit.fromLocalCache)
        assertEquals(0, remoteCalls)

        val remoteHit = assertIs<BarcodeLookupOutcome.Found>(useCase("9990001112223", "hu"))
        assertFalse(remoteHit.fromLocalCache)
        assertEquals(1, remoteCalls)
        assertEquals("9990001112223", cache.map["9990001112223"]?.barcode)
    }

    @Test
    fun analyzeBarcodeLabelAlwaysForcesLiteTierEvenWhenComplexSelected() = runTest {
        var usedModelId: String? = null
        val prefs = FakePrefsRepo(
            AppPreferences(
                aiModelTier = AiModelTier.COMPLEX,
                complexModelIdOverride = "gemini-custom-pro",
                liteModelIdOverride = null,
            ),
        )
        val keys = FakeKeyRepo("my-key")
        val photos = FakePhotoStorage(mapOf("front.jpg" to byteArrayOf(1, 2, 3)))
        val analyzer = object : GeminiLabelAnalyzer {
            override suspend fun analyzeFrontPhoto(apiKey: String, photoJpegBase64: String, languageTag: String, modelId: String): OperationResult<FrontPhotoExtraction, BarcodeAiError> {
                usedModelId = modelId
                return OperationResult.Success(FrontPhotoExtraction(productName = "Oats"))
            }
            override suspend fun analyzeNutritionLabel(apiKey: String, photoJpegBase64: String, languageTag: String, modelId: String): OperationResult<NutritionLabelExtraction, BarcodeAiError> =
                OperationResult.Success(NutritionLabelExtraction())
        }

        val useCase = AnalyzeBarcodeLabelUseCase(keys, prefs, photos, analyzer)
        assertIs<OperationResult.Success<*, *>>(useCase.analyzeFrontPhoto("front.jpg", "en"))
        assertEquals(AiModelConfig.LITE_MODEL_ID, usedModelId)

        assertEquals(
            BarcodeAiError.PhotoReadFailed,
            assertIs<OperationResult.Error<*, *>>(useCase.analyzeFrontPhoto("missing.jpg", "en")).error,
        )
        assertEquals(
            BarcodeAiError.MissingApiKey,
            assertIs<OperationResult.Error<*, *>>(
                AnalyzeBarcodeLabelUseCase(FakeKeyRepo(null), prefs, photos, analyzer).analyzeFrontPhoto("front.jpg", "en"),
            ).error,
        )
    }

    @Test
    fun mergeLabelExtractionsHandlesNutritionPriorityAndPartialFailures() {
        val merger = MergeLabelExtractionsUseCase()

        val both = merger.merge(
            front = FrontPhotoExtraction(productName = "Almond Drink", brand = "Alpro", packageWeightG = 1000.0, unit = ProductUnit.G),
            nutrition = NutritionLabelExtraction(caloriesPer100g = 24.0, proteinPer100g = 0.5, unit = ProductUnit.ML, servingWeightG = 250.0),
        )
        assertEquals(ProductUnit.ML, both.unit)
        assertEquals("Almond Drink", both.productName)
        assertEquals(1000.0, both.packageWeightG)
        assertEquals(250.0, both.servingWeightG)
        assertEquals(24.0, both.caloriesPer100g)

        val frontOnly = merger.merge(
            front = FrontPhotoExtraction(productName = "Front Only"),
            nutrition = null,
            existing = sampleProduct,
        )
        assertEquals("Front Only", frontOnly.productName)
        assertEquals(55.0, frontOnly.caloriesPer100g)

        val nutritionOnly = merger.merge(
            front = null,
            nutrition = NutritionLabelExtraction(caloriesPer100g = 120.0),
            existing = sampleProduct,
        )
        assertEquals("Sample Kefir", nutritionOnly.productName)
        assertEquals(120.0, nutritionOnly.caloriesPer100g)
    }

    private class InMemoryBarcodeCache(val map: MutableMap<String, CachedProduct>) : BarcodeCacheRepository {
        override suspend fun getByBarcode(barcode: String): OperationResult<CachedProduct?, BarcodeCacheError> = OperationResult.Success(map[barcode])
        override suspend fun getAll(): OperationResult<List<CachedProduct>, BarcodeCacheError> = OperationResult.Success(map.values.toList())
        override suspend fun save(product: CachedProduct, forceOverwrite: Boolean): OperationResult<Boolean, BarcodeCacheError> {
            map[product.barcode] = product
            return OperationResult.Success(true)
        }
        override suspend fun deleteByBarcode(barcode: String): OperationResult<Unit, BarcodeCacheError> = OperationResult.Success(Unit)
        override suspend fun clearAll(): OperationResult<Unit, BarcodeCacheError> = OperationResult.Success(Unit)
    }

    private class FakePrefsRepo(initial: AppPreferences) : AppPreferencesRepository {
        private val flow = MutableStateFlow(initial)
        override fun observePreferences(): Flow<AppPreferences> = flow
        override suspend fun setLanguageTag(languageTag: String?): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
        override suspend fun setThemeMode(themeMode: ThemeMode): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
        override suspend fun setAiModelTier(aiModelTier: AiModelTier): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
        override suspend fun setOnboardingCompleted(completed: Boolean): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
        override suspend fun setHealthConnectSyncEnabled(enabled: Boolean): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
        override suspend fun setModelOverrides(fastModelId: String?, complexModelId: String?, liteModelId: String?): OperationResult<Unit, AppPreferencesError> = OperationResult.Success(Unit)
    }

    private class FakeKeyRepo(private val key: String?) : GeminiKeyRepository {
        override fun observeHasApiKey(): Flow<Boolean> = MutableStateFlow(!key.isNullOrBlank())
        override fun getApiKey(): String? = key
        override fun saveApiKey(apiKey: String): OperationResult<Unit, SettingsError> = OperationResult.Success(Unit)
        override fun clearApiKey(): OperationResult<Unit, SettingsError> = OperationResult.Success(Unit)
        override fun refreshKeyStatus() = Unit
    }

    private class FakePhotoStorage(private val files: Map<String, ByteArray>) : MealPhotoStorage {
        override suspend fun deleteIfExists(relativePath: String) = Unit
        override suspend fun readBytes(relativePath: String): ByteArray? = files[relativePath]
        override fun resolveDisplayModel(relativePath: String): Any? = relativePath
    }
}
