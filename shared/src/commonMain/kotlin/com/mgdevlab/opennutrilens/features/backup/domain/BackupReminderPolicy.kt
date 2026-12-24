package com.mgdevlab.opennutrilens.features.backup.domain

import com.mgdevlab.opennutrilens.core.domain.preferences.AutoBackupFrequency
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

data class BackupReminderEligibilityInput(
    val autoBackupFrequency: AutoBackupFrequency,
    val reminderIntervalDays: Int,
    val earliestActivityDate: LocalDate?,
    val today: LocalDate,
    val totalLoggedMeals: Long,
    val lastManualBackupEpochMs: Long?,
    val snoozedUntilEpochMs: Long?,
    val nowEpochMs: Long,
)

/**
 * Pure-Kotlin eligibility engine for the non-annoying Dashboard backup reminder card.
 */
object BackupReminderPolicy {
    const val MIN_HISTORY_DAYS: Int = 7
    const val MIN_LOGGED_MEALS: Long = 10L
    const val MILLIS_PER_DAY: Long = 86_400_000L

    fun shouldShowReminder(input: BackupReminderEligibilityInput): Boolean {
        if (input.autoBackupFrequency != AutoBackupFrequency.OFF) return false
        if (input.reminderIntervalDays <= 0) return false

        val hasEnoughHistory =
            (input.earliestActivityDate != null && input.earliestActivityDate.daysUntil(input.today) >= MIN_HISTORY_DAYS) ||
                input.totalLoggedMeals >= MIN_LOGGED_MEALS
        if (!hasEnoughHistory) return false

        val snoozedUntil = input.snoozedUntilEpochMs
        if (snoozedUntil != null && input.nowEpochMs < snoozedUntil) return false

        val lastManual = input.lastManualBackupEpochMs
        if (lastManual != null) {
            val requiredGapMs = input.reminderIntervalDays.toLong() * MILLIS_PER_DAY
            if ((input.nowEpochMs - lastManual) < requiredGapMs) return false
        }

        return true
    }
}
