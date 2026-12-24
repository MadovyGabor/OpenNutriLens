package com.mgdevlab.opennutrilens.features.backup

import com.mgdevlab.opennutrilens.core.domain.preferences.AutoBackupFrequency
import com.mgdevlab.opennutrilens.features.backup.domain.BackupReminderEligibilityInput
import com.mgdevlab.opennutrilens.features.backup.domain.BackupReminderPolicy
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackupReminderPolicyTest {

    private val today = LocalDate(2026, 2, 10)
    private val nowMs = 100L * BackupReminderPolicy.MILLIS_PER_DAY

    private fun baseInput() = BackupReminderEligibilityInput(
        autoBackupFrequency = AutoBackupFrequency.OFF,
        reminderIntervalDays = 30,
        earliestActivityDate = LocalDate(2026, 2, 1),
        today = today,
        totalLoggedMeals = 12L,
        lastManualBackupEpochMs = null,
        snoozedUntilEpochMs = null,
        nowEpochMs = nowMs,
    )

    @Test
    fun hidesWhenAutoBackupEnabledOrIntervalDisabled() {
        assertFalse(BackupReminderPolicy.shouldShowReminder(baseInput().copy(autoBackupFrequency = AutoBackupFrequency.DAILY)))
        assertFalse(BackupReminderPolicy.shouldShowReminder(baseInput().copy(autoBackupFrequency = AutoBackupFrequency.WEEKLY)))
        assertFalse(BackupReminderPolicy.shouldShowReminder(baseInput().copy(reminderIntervalDays = 0)))
    }

    @Test
    fun respectsMinimumHistoryGate() {
        val brandNew = baseInput().copy(earliestActivityDate = LocalDate(2026, 2, 8), totalLoggedMeals = 5L)
        assertFalse(BackupReminderPolicy.shouldShowReminder(brandNew))

        val enoughMealsDayOne = baseInput().copy(earliestActivityDate = today, totalLoggedMeals = 10L)
        assertTrue(BackupReminderPolicy.shouldShowReminder(enoughMealsDayOne))

        val enoughDaysFewMeals = baseInput().copy(earliestActivityDate = LocalDate(2026, 2, 3), totalLoggedMeals = 2L)
        assertTrue(BackupReminderPolicy.shouldShowReminder(enoughDaysFewMeals))
    }

    @Test
    fun respectsSnoozeAndManualInterval() {
        assertFalse(BackupReminderPolicy.shouldShowReminder(baseInput().copy(snoozedUntilEpochMs = nowMs + 1)))
        assertTrue(BackupReminderPolicy.shouldShowReminder(baseInput().copy(snoozedUntilEpochMs = nowMs)))

        val recentBackup = nowMs - (29L * BackupReminderPolicy.MILLIS_PER_DAY)
        assertFalse(BackupReminderPolicy.shouldShowReminder(baseInput().copy(lastManualBackupEpochMs = recentBackup)))

        val dueBackup = nowMs - (30L * BackupReminderPolicy.MILLIS_PER_DAY)
        assertTrue(BackupReminderPolicy.shouldShowReminder(baseInput().copy(lastManualBackupEpochMs = dueBackup)))
    }
}
