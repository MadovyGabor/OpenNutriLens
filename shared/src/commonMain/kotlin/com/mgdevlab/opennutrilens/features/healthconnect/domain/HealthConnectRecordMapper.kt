package com.mgdevlab.opennutrilens.features.healthconnect.domain

import com.mgdevlab.opennutrilens.core.platform.HcHydrationRecord
import com.mgdevlab.opennutrilens.core.platform.HcMealType
import com.mgdevlab.opennutrilens.core.platform.HcNutritionRecord
import com.mgdevlab.opennutrilens.core.platform.HcWeightRecord
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterLog
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealSlot
import kotlin.time.Instant
import kotlinx.datetime.FixedOffsetTimeZone
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.offsetAt
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/** Pure-Kotlin mapper between OpenNutriLens domain models and Health Connect bridge DTOs. */
class HealthConnectRecordMapper {

    fun toHcMealType(slot: MealSlot): HcMealType = when (slot) {
        MealSlot.BREAKFAST -> HcMealType.BREAKFAST
        MealSlot.LUNCH -> HcMealType.LUNCH
        MealSlot.DINNER -> HcMealType.DINNER
        MealSlot.SNACK -> HcMealType.SNACK
    }

    fun toMealSlot(mealType: HcMealType): MealSlot = when (mealType) {
        HcMealType.BREAKFAST -> MealSlot.BREAKFAST
        HcMealType.LUNCH -> MealSlot.LUNCH
        HcMealType.DINNER -> MealSlot.DINNER
        HcMealType.SNACK, HcMealType.UNKNOWN -> MealSlot.SNACK
    }

    /**
     * Anchors [loggedAtEpochMs] onto [localDate] while preserving its local time-of-day.
     * Ensures retroactive logs on past dates land on the exact calendar day chosen by the user.
     */
    fun resolveAnchoredEpochMs(
        localDate: LocalDate,
        loggedAtEpochMs: Long,
        timeZone: TimeZone,
    ): Long {
        val loggedDateTime = Instant.fromEpochMilliseconds(loggedAtEpochMs)
            .toLocalDateTime(timeZone)
        if (loggedDateTime.date == localDate) {
            return loggedAtEpochMs
        }
        return LocalDateTime(localDate, loggedDateTime.time)
            .toInstant(timeZone)
            .toEpochMilliseconds()
    }

    /** Resolves the calendar date using the record's original UTC offset when present. */
    fun resolveLocalDate(
        epochMs: Long,
        zoneOffsetSeconds: Int?,
        fallbackTimeZone: TimeZone,
    ): LocalDate {
        val tz = zoneOffsetSeconds?.let { FixedOffsetTimeZone(UtcOffset(seconds = it)) }
            ?: fallbackTimeZone
        return Instant.fromEpochMilliseconds(epochMs)
            .toLocalDateTime(tz)
            .date
    }

    fun toHcNutritionRecord(
        meal: LoggedMeal,
        ownPackageName: String,
        timeZone: TimeZone,
    ): HcNutritionRecord {
        val anchoredStart = resolveAnchoredEpochMs(meal.localDate, meal.loggedAtEpochMs, timeZone)
        val offsetSeconds = timeZone.offsetAt(Instant.fromEpochMilliseconds(anchoredStart)).totalSeconds
        return HcNutritionRecord(
            clientRecordId = meal.uuid,
            startEpochMs = anchoredStart,
            endEpochMs = anchoredStart + DEFAULT_INTERVAL_DURATION_MS,
            zoneOffsetSeconds = offsetSeconds,
            name = meal.name,
            mealType = toHcMealType(meal.mealSlot),
            caloriesKcal = meal.totalCaloriesKcal,
            proteinG = meal.totalProteinG,
            carbsG = meal.totalCarbsG,
            fatG = meal.totalFatG,
            sourcePackageName = ownPackageName,
            lastModifiedEpochMs = maxOf(meal.updatedAtEpochMs, 1L),
        )
    }

    fun toHcHydrationRecord(
        log: WaterLog,
        ownPackageName: String,
        timeZone: TimeZone,
    ): HcHydrationRecord {
        val anchoredStart = resolveAnchoredEpochMs(log.localDate, log.loggedAtEpochMs, timeZone)
        val offsetSeconds = timeZone.offsetAt(Instant.fromEpochMilliseconds(anchoredStart)).totalSeconds
        return HcHydrationRecord(
            clientRecordId = log.uuid,
            startEpochMs = anchoredStart,
            endEpochMs = anchoredStart + DEFAULT_INTERVAL_DURATION_MS,
            zoneOffsetSeconds = offsetSeconds,
            volumeMl = log.amountMl.toDouble(),
            sourcePackageName = ownPackageName,
            lastModifiedEpochMs = maxOf(log.updatedAtEpochMs, 1L),
        )
    }

    fun toHcWeightRecord(
        weightKg: Double,
        localDate: LocalDate,
        updatedAtEpochMs: Long,
        ownPackageName: String,
        timeZone: TimeZone,
    ): HcWeightRecord {
        val anchoredTime = resolveAnchoredEpochMs(localDate, updatedAtEpochMs, timeZone)
        val offsetSeconds = timeZone.offsetAt(Instant.fromEpochMilliseconds(anchoredTime)).totalSeconds
        return HcWeightRecord(
            clientRecordId = weightClientRecordId(localDate),
            timeEpochMs = anchoredTime,
            zoneOffsetSeconds = offsetSeconds,
            weightKg = weightKg,
            sourcePackageName = ownPackageName,
            lastModifiedEpochMs = maxOf(updatedAtEpochMs, 1L),
        )
    }

    fun externalMealUuid(recordId: String): String = "hc_nutrition_$recordId"

    fun externalWaterUuid(recordId: String): String = "hc_water_$recordId"

    fun weightClientRecordId(localDate: LocalDate): String = "weight_$localDate"

    fun resolveSourceLabel(sourceAppLabel: String?, sourcePackageName: String): String =
        sourceAppLabel?.trim()?.takeIf { it.isNotEmpty() }
            ?: sourcePackageName.trim().takeIf { it.isNotEmpty() }
            ?: DEFAULT_SOURCE_LABEL

    fun resolveExternalMealName(recordName: String?, sourceLabel: String): String =
        recordName?.trim()?.takeIf { it.isNotEmpty() } ?: sourceLabel

    companion object {
        const val DEFAULT_INTERVAL_DURATION_MS: Long = 1_000L
        const val DEFAULT_SOURCE_LABEL: String = "Health Connect"
    }
}
