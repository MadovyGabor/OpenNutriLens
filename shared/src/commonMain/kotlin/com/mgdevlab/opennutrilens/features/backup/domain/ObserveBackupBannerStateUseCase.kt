package com.mgdevlab.opennutrilens.features.backup.domain

import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/** Combines preferences and local activity counts to drive Dashboard error and reminder banners. */
class ObserveBackupBannerStateUseCase(
    private val appPreferencesRepository: AppPreferencesRepository,
    private val backupRepository: BackupRepository,
    private val clockEpochMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val todayProvider: () -> LocalDate = {
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    },
) {
    operator fun invoke(): Flow<DashboardBackupBannerState> = combine(
        appPreferencesRepository.observePreferences(),
        backupRepository.observeReminderActivityStats(),
    ) { prefs, stats ->
        val nowMs = clockEpochMs()
        val errorEpochMs = prefs.backupLastAutoErrorEpochMs
        val dismissedMs = prefs.backupErrorDismissedEpochMs
        val activeError = if (
            prefs.backupLastAutoErrorCode != null &&
            (dismissedMs == null || (errorEpochMs ?: 0L) > dismissedMs)
        ) {
            prefs.backupLastAutoErrorCode
        } else {
            null
        }

        val showReminder = BackupReminderPolicy.shouldShowReminder(
            BackupReminderEligibilityInput(
                autoBackupFrequency = prefs.backupAutoFrequency,
                reminderIntervalDays = prefs.backupReminderIntervalDays,
                earliestActivityDate = stats.earliestActivityDate,
                today = todayProvider(),
                totalLoggedMeals = stats.totalLoggedMeals,
                lastManualBackupEpochMs = prefs.backupLastManualEpochMs,
                snoozedUntilEpochMs = prefs.backupReminderSnoozedUntilEpochMs,
                nowEpochMs = nowMs,
            ),
        )

        DashboardBackupBannerState(
            autoBackupError = activeError,
            autoBackupErrorEpochMs = if (activeError != null) errorEpochMs else null,
            showBackupReminder = showReminder,
        )
    }
}
