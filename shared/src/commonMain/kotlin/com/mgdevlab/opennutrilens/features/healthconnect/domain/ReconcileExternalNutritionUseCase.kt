package com.mgdevlab.opennutrilens.features.healthconnect.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.platform.HcNutritionRecord
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import com.mgdevlab.opennutrilens.features.meals.domain.MealSource
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/**
 * Reconciles external-app Health Connect `NutritionRecord`s against local read-only rows
 * in `[startDate, endDate]`. Own-package and editable local meals are never duplicated or mutated.
 */
class ReconcileExternalNutritionUseCase(
    private val mealRepository: MealRepository,
    private val recordMapper: HealthConnectRecordMapper,
) {
    suspend operator fun invoke(
        startDate: LocalDate,
        endDate: LocalDate,
        records: List<HcNutritionRecord>,
        ownPackageName: String,
        timeZone: TimeZone,
    ): OperationResult<Unit, HealthConnectSyncError> {
        val existingResult = mealRepository.getExternalHealthConnectMealsInRange(startDate, endDate)
        val existingByRecordId = when (existingResult) {
            is OperationResult.Success -> existingResult.data
                .mapNotNull { meal -> meal.healthConnectRecordId?.let { it to meal } }
                .toMap()
            is OperationResult.Error -> return OperationResult.Error(HealthConnectSyncError.READ_FAILED)
        }

        val validExternal = records.mapNotNull { record ->
            if (record.sourcePackageName == ownPackageName) return@mapNotNull null
            val recordId = record.recordId?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val localDate = recordMapper.resolveLocalDate(
                epochMs = record.startEpochMs,
                zoneOffsetSeconds = record.zoneOffsetSeconds,
                fallbackTimeZone = timeZone,
            )
            if (localDate < startDate || localDate > endDate) return@mapNotNull null
            val hasContent = record.caloriesKcal > 0.0 ||
                record.proteinG > 0.0 ||
                record.carbsG > 0.0 ||
                record.fatG > 0.0 ||
                !record.name.isNullOrBlank()
            if (!hasContent) return@mapNotNull null
            Triple(recordId, localDate, record)
        }

        val incomingIds = validExternal.map { it.first }.toSet()

        for ((recordId, localDate, record) in validExternal) {
            val existing = existingByRecordId[recordId]
            val sourceLabel = recordMapper.resolveSourceLabel(
                sourceAppLabel = record.sourceAppLabel,
                sourcePackageName = record.sourcePackageName,
            )
            val resolvedName = recordMapper.resolveExternalMealName(record.name, sourceLabel)
            val mapped = LoggedMeal(
                uuid = existing?.uuid ?: recordMapper.externalMealUuid(recordId),
                localDate = localDate,
                mealSlot = recordMapper.toMealSlot(record.mealType),
                name = resolvedName,
                source = MealSource.HEALTH_CONNECT,
                totalGrams = 0.0,
                totalCaloriesKcal = record.caloriesKcal.coerceAtLeast(0.0),
                totalProteinG = record.proteinG.coerceAtLeast(0.0),
                totalCarbsG = record.carbsG.coerceAtLeast(0.0),
                totalFatG = record.fatG.coerceAtLeast(0.0),
                aiConfidence = null,
                photoUri = null,
                healthConnectRecordId = recordId,
                externalSourceApp = sourceLabel,
                isReadOnly = true,
                loggedAtEpochMs = record.startEpochMs,
                updatedAtEpochMs = maxOf(record.lastModifiedEpochMs, record.startEpochMs),
                items = emptyList(),
            )
            if (existing == null || hasChanged(existing, mapped)) {
                mealRepository.upsertMeal(mapped)
            }
        }

        for ((recordId, staleMeal) in existingByRecordId) {
            if (recordId !in incomingIds) {
                mealRepository.deleteMeal(staleMeal.uuid)
            }
        }

        return OperationResult.Success(Unit)
    }

    private fun hasChanged(existing: LoggedMeal, incoming: LoggedMeal): Boolean =
        existing.localDate != incoming.localDate ||
            existing.mealSlot != incoming.mealSlot ||
            existing.name != incoming.name ||
            existing.totalCaloriesKcal != incoming.totalCaloriesKcal ||
            existing.totalProteinG != incoming.totalProteinG ||
            existing.totalCarbsG != incoming.totalCarbsG ||
            existing.totalFatG != incoming.totalFatG ||
            existing.externalSourceApp != incoming.externalSourceApp ||
            existing.loggedAtEpochMs != incoming.loggedAtEpochMs ||
            existing.updatedAtEpochMs != incoming.updatedAtEpochMs
}
