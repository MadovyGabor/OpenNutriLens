package com.mgdevlab.opennutrilens.features.barcode.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import kotlin.time.Clock

/**
 * Cache-first barcode lookup: checks local `cached_barcodes` first (zero network calls on hit),
 * falls back to Open Food Facts v2, and auto-caches remote hits without overwriting user overrides.
 */
class LookupBarcodeUseCase(
    private val barcodeCacheRepository: BarcodeCacheRepository,
    private val openFoodFactsClient: OpenFoodFactsClient,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(
        rawBarcode: String,
        languageTag: String,
    ): BarcodeLookupOutcome {
        val barcode = rawBarcode.trim()
        if (barcode.isEmpty()) {
            return BarcodeLookupOutcome.NotFound(barcode)
        }

        val cached = when (val cacheResult = barcodeCacheRepository.getByBarcode(barcode)) {
            is OperationResult.Success -> cacheResult.data
            is OperationResult.Error -> null
        }
        if (cached != null) {
            return BarcodeLookupOutcome.Found(
                product = cached,
                fromLocalCache = true,
            )
        }

        return when (val remoteResult = openFoodFactsClient.fetchByBarcode(barcode, languageTag)) {
            is OperationResult.Success -> {
                val now = clock.now().toEpochMilliseconds()
                val stamped = remoteResult.data.copy(
                    barcode = barcode,
                    source = BarcodeSource.OPEN_FOOD_FACTS,
                    isUserOverride = false,
                    cachedAtEpochMs = now,
                    updatedAtEpochMs = now,
                )
                // Ignore local cache write errors so the lookup still succeeds for the user.
                barcodeCacheRepository.save(stamped, forceOverwrite = false)
                BarcodeLookupOutcome.Found(
                    product = stamped,
                    fromLocalCache = false,
                )
            }
            is OperationResult.Error -> {
                when (val error = remoteResult.error) {
                    OpenFoodFactsError.NotFound,
                    OpenFoodFactsError.IncompleteNutrition,
                    -> BarcodeLookupOutcome.NotFound(barcode)
                    else -> BarcodeLookupOutcome.NetworkError(barcode, error)
                }
            }
        }
    }
}
