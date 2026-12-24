package com.mgdevlab.opennutrilens.features.healthconnect.domain

import com.mgdevlab.opennutrilens.features.hydration.domain.WaterLog
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.datetime.LocalDate

/**
 * Pure-Kotlin gateway used by feature use cases, ViewModels, and platform lifecycle hooks
 * to trigger best-effort Health Connect writes and battery-friendly pulls.
 */
interface HealthConnectSyncGateway {
    val status: StateFlow<HealthConnectSyncStatusSnapshot>
    val weightUpdateEvents: SharedFlow<HealthConnectWeightUpdateEvent>

    /** Refreshes availability, granted permissions, and persisted last-sync metadata. */
    suspend fun refreshStatus(): HealthConnectSyncStatusSnapshot

    /** Event-driven outbound upsert for a newly saved or edited editable meal. */
    suspend fun onMealSaved(meal: LoggedMeal)

    /** Event-driven outbound delete for a deleted editable meal. */
    suspend fun onMealDeleted(mealUuid: String)

    /** Event-driven outbound upsert for a newly saved or updated editable water log. */
    suspend fun onWaterSaved(log: WaterLog)

    /** Event-driven outbound delete for a deleted editable water log. */
    suspend fun onWaterDeleted(logUuid: String)

    /** Event-driven outbound upsert for a user-initiated weight change. */
    suspend fun onWeightUpdated(
        weightKg: Double,
        localDate: LocalDate,
        updatedAtEpochMs: Long,
    )

    /** Foreground resume pull (last 7 days, 30s cooldown, includes weight). */
    fun triggerForegroundSync()

    /** Dashboard date-switch pull (single date, 10s per-date cooldown, nutrition & hydration only). */
    fun triggerDateSync(date: LocalDate)

    /** Manual user-initiated pull (last 30 days, bypasses cooldowns, includes weight). */
    suspend fun syncNow(): HealthConnectSyncStatusSnapshot

    /**
     * Initial opt-in sync: pushes ONLY today's editable meals & water (no historical backfill),
     * then pulls the last 7 days including weight.
     */
    suspend fun syncTodayOutboundAndPullRecent(): HealthConnectSyncStatusSnapshot
}
