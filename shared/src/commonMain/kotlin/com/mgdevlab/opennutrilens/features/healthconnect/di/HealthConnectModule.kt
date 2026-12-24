package com.mgdevlab.opennutrilens.features.healthconnect.di

import com.mgdevlab.opennutrilens.features.healthconnect.data.HealthConnectSyncCoordinator
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectRecordMapper
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncGateway
import com.mgdevlab.opennutrilens.features.healthconnect.domain.ReconcileExternalHydrationUseCase
import com.mgdevlab.opennutrilens.features.healthconnect.domain.ReconcileExternalNutritionUseCase
import com.mgdevlab.opennutrilens.features.healthconnect.domain.ReconcileExternalWeightUseCase
import com.mgdevlab.opennutrilens.features.healthconnect.domain.RemoveImportedHealthConnectDataUseCase
import org.koin.core.module.Module
import org.koin.dsl.module

val healthConnectModule: Module = module {
    single { HealthConnectRecordMapper() }
    factory {
        ReconcileExternalNutritionUseCase(
            mealRepository = get(),
            recordMapper = get(),
        )
    }
    factory {
        ReconcileExternalHydrationUseCase(
            waterRepository = get(),
            recordMapper = get(),
        )
    }
    factory {
        ReconcileExternalWeightUseCase(
            profileRepository = get(),
            tdeeCalculator = get(),
            onboardingValidator = get(),
        )
    }
    factory {
        RemoveImportedHealthConnectDataUseCase(
            mealRepository = get(),
            waterRepository = get(),
        )
    }
    single<HealthConnectSyncGateway> {
        HealthConnectSyncCoordinator(
            healthConnectBridge = get(),
            appPreferencesRepository = get(),
            mealRepository = get(),
            waterRepository = get(),
            reconcileExternalNutritionUseCase = get(),
            reconcileExternalHydrationUseCase = get(),
            reconcileExternalWeightUseCase = get(),
            recordMapper = get(),
        )
    }
}
