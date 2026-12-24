package com.mgdevlab.opennutrilens.features.wear.domain

import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferences
import com.mgdevlab.opennutrilens.features.dashboard.domain.DashboardSnapshot
import com.mgdevlab.opennutrilens.features.hydration.domain.DrinkContainer
import kotlin.math.roundToInt
import kotlinx.datetime.LocalDate

/**
 * Projects phone domain state into a canonical [WearSnapshotPayload] for Wear OS sync.
 */
class BuildWearSnapshotUseCase {
    operator fun invoke(
        today: LocalDate,
        dashboard: DashboardSnapshot,
        containers: List<DrinkContainer>,
        preferences: AppPreferences,
        updatedAtEpochMs: Long,
        syncSeq: Long,
        resolveContainerName: (DrinkContainer) -> String = { container ->
            val preset = container.presetKey
            if (container.usesLocalizedDefaultName && preset != null) {
                DrinkContainer.resolveFallbackLabel(preset, preferences.languageTag)
            } else {
                container.name
            }
        },
    ): WearSnapshotPayload {
        val effectiveContainers = containers.ifEmpty { DrinkContainer.DEFAULT_DRINK_CONTAINERS }
        val resolvedSelected = DrinkContainer.resolveSelected(
            containers = effectiveContainers,
            selectedId = preferences.lastSelectedContainerId,
        )
        return WearSnapshotPayload(
            version = 1,
            localDate = today.toString(),
            waterMl = dashboard.summary.hydration.consumedMl.coerceAtLeast(0),
            waterGoalMl = dashboard.summary.hydration.goalMl.coerceAtLeast(1),
            kcalConsumed = dashboard.summary.calories.consumed.roundToInt().coerceAtLeast(0),
            kcalGoal = dashboard.summary.calories.target.roundToInt().coerceAtLeast(1),
            proteinG = dashboard.summary.protein.consumed.roundToInt().coerceAtLeast(0),
            proteinGoalG = dashboard.summary.protein.target.roundToInt().coerceAtLeast(1),
            carbsG = dashboard.summary.carbs.consumed.roundToInt().coerceAtLeast(0),
            carbsGoalG = dashboard.summary.carbs.target.roundToInt().coerceAtLeast(1),
            fatG = dashboard.summary.fat.consumed.roundToInt().coerceAtLeast(0),
            fatGoalG = dashboard.summary.fat.target.roundToInt().coerceAtLeast(1),
            containers = effectiveContainers
                .sortedWith(compareBy({ it.sortOrder }, { it.id }))
                .map { container ->
                    WearDrinkContainerPayload(
                        id = container.id,
                        name = resolveContainerName(container),
                        amountMl = container.amountMl,
                        sortOrder = container.sortOrder,
                    )
                },
            lastSelectedContainerId = resolvedSelected.id,
            watchThemeMode = preferences.wearThemeMode.name,
            updatedAtEpochMs = updatedAtEpochMs,
            syncSeq = syncSeq,
        )
    }
}
