package com.mgdevlab.opennutrilens.features.profile.domain

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/**
 * Repository contract for user body metrics and date-effective daily nutrition goals.
 */
interface ProfileRepository {
    /** Emits the persisted [UserProfile], or `null` if not yet configured. */
    fun observeProfile(): Flow<UserProfile?>

    /** Persists or updates the single [UserProfile]. */
    suspend fun saveProfile(profile: UserProfile): OperationResult<Unit, ProfileError>

    /** Emits the active [DailyGoals] for [date] (latest goal with `effectiveFromDate <= date`, or earliest fallback). */
    fun observeDailyGoal(date: LocalDate): Flow<DailyGoals?>

    /** Emits all persisted [DailyGoals] ordered newest-first by `effectiveFromDate`. */
    fun observeAllDailyGoals(): Flow<List<DailyGoals>>

    /** Returns the active [DailyGoals] for [date], or `null` if no goals exist. */
    suspend fun getDailyGoal(date: LocalDate): OperationResult<DailyGoals?, ProfileError>

    /** Returns all persisted [DailyGoals] ordered newest-first by `effectiveFromDate`. */
    suspend fun getAllDailyGoals(): OperationResult<List<DailyGoals>, ProfileError>

    /** Persists or updates a date-effective [DailyGoals] entry. */
    suspend fun saveDailyGoals(goals: DailyGoals): OperationResult<Unit, ProfileError>

    /** Deletes both [UserProfile] and all [DailyGoals] rows. */
    suspend fun clearAll(): OperationResult<Unit, ProfileError>
}
