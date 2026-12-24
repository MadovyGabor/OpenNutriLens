package com.mgdevlab.opennutrilens.features.healthconnect.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterRepository
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository

/**
 * Counts or deletes locally persisted external read-only Health Connect records
 * without touching any user-created editable records.
 */
class RemoveImportedHealthConnectDataUseCase(
    private val mealRepository: MealRepository,
    private val waterRepository: WaterRepository,
) {
    suspend fun countImported(scope: ExternalRecordRemovalScope): Int {
        val mealCount = when (scope) {
            ExternalRecordRemovalScope.ALL_EXTERNAL,
            ExternalRecordRemovalScope.NUTRITION_ONLY,
            -> (mealRepository.countExternalHealthConnectMeals() as? OperationResult.Success)?.data ?: 0
            ExternalRecordRemovalScope.HYDRATION_ONLY -> 0
        }
        val waterCount = when (scope) {
            ExternalRecordRemovalScope.ALL_EXTERNAL,
            ExternalRecordRemovalScope.HYDRATION_ONLY,
            -> (waterRepository.countExternalHealthConnectWaterLogs() as? OperationResult.Success)?.data ?: 0
            ExternalRecordRemovalScope.NUTRITION_ONLY -> 0
        }
        return mealCount + waterCount
    }

    suspend operator fun invoke(
        scope: ExternalRecordRemovalScope,
    ): OperationResult<Int, HealthConnectSyncError> {
        var totalDeleted = 0
        if (scope == ExternalRecordRemovalScope.ALL_EXTERNAL ||
            scope == ExternalRecordRemovalScope.NUTRITION_ONLY
        ) {
            when (val res = mealRepository.deleteAllExternalHealthConnectMeals()) {
                is OperationResult.Success -> totalDeleted += res.data
                is OperationResult.Error -> return OperationResult.Error(HealthConnectSyncError.WRITE_FAILED)
            }
        }
        if (scope == ExternalRecordRemovalScope.ALL_EXTERNAL ||
            scope == ExternalRecordRemovalScope.HYDRATION_ONLY
        ) {
            when (val res = waterRepository.deleteAllExternalHealthConnectWaterLogs()) {
                is OperationResult.Success -> totalDeleted += res.data
                is OperationResult.Error -> return OperationResult.Error(HealthConnectSyncError.WRITE_FAILED)
            }
        }
        return OperationResult.Success(totalDeleted)
    }
}
