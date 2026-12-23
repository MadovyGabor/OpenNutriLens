package com.mgdevlab.opennutrilens.features.profile.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.mgdevlab.opennutrilens.core.database.Daily_goals
import com.mgdevlab.opennutrilens.core.database.OpenNutriLensDatabase
import com.mgdevlab.opennutrilens.core.database.User_profile
import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.features.profile.domain.ActivityLevel
import com.mgdevlab.opennutrilens.features.profile.domain.BiologicalSex
import com.mgdevlab.opennutrilens.features.profile.domain.DailyGoals
import com.mgdevlab.opennutrilens.features.profile.domain.NutritionGoalType
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileError
import com.mgdevlab.opennutrilens.features.profile.domain.ProfileRepository
import com.mgdevlab.opennutrilens.features.profile.domain.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

/**
 * SQLDelight-backed [ProfileRepository] storing `user_profile` and date-effective `daily_goals`.
 */
class LocalProfileRepository(
    private val database: OpenNutriLensDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ProfileRepository {

    private val profileQueries = database.userProfileQueries
    private val goalQueries = database.dailyGoalsQueries

    override fun observeProfile(): Flow<UserProfile?> =
        profileQueries.selectProfile()
            .asFlow()
            .mapToOneOrNull(ioDispatcher)
            .map { it?.toDomain() }
            .distinctUntilChanged()

    override suspend fun saveProfile(profile: UserProfile): OperationResult<Unit, ProfileError> {
        if (profile.ageYears <= 0 || profile.heightCm <= 0.0 || profile.weightKg <= 0.0) {
            return OperationResult.Error(ProfileError.INVALID_INPUT)
        }
        return runWrite {
            profileQueries.upsertProfile(
                sex = profile.sex.name,
                age_years = profile.ageYears.toLong(),
                height_cm = profile.heightCm,
                weight_kg = profile.weightKg,
                activity_level = profile.activityLevel.name,
                goal_type = profile.goalType.name,
                updated_at_epoch_ms = profile.updatedAtEpochMs,
                first_name = profile.firstName?.trim()?.ifEmpty { null },
                is_taking_creatine = if (profile.isTakingCreatine) 1L else 0L,
            )
        }
    }

    override fun observeDailyGoal(date: LocalDate): Flow<DailyGoals?> =
        goalQueries.selectGoalForDate(date.toString())
            .asFlow()
            .mapToOneOrNull(ioDispatcher)
            .map { it?.toDomain() }
            .distinctUntilChanged()

    override fun observeAllDailyGoals(): Flow<List<DailyGoals>> =
        goalQueries.selectAllGoals()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map { it.toDomain() } }
            .distinctUntilChanged()

    override suspend fun getDailyGoal(date: LocalDate): OperationResult<DailyGoals?, ProfileError> =
        runRead {
            goalQueries.selectGoalForDate(date.toString()).executeAsOneOrNull()?.toDomain()
        }

    override suspend fun getAllDailyGoals(): OperationResult<List<DailyGoals>, ProfileError> =
        runRead {
            goalQueries.selectAllGoals().executeAsList().map { it.toDomain() }
        }

    override suspend fun saveDailyGoals(goals: DailyGoals): OperationResult<Unit, ProfileError> {
        val waterGoal = goals.waterGoalMl
        if (
            goals.caloriesKcal <= 0 ||
            goals.proteinG < 0 ||
            goals.carbsG < 0 ||
            goals.fatG < 0 ||
            (waterGoal != null && waterGoal <= 0)
        ) {
            return OperationResult.Error(ProfileError.INVALID_INPUT)
        }
        return runWrite {
            goalQueries.upsertGoal(
                effective_from_date = goals.effectiveFromDate.toString(),
                calories_kcal = goals.caloriesKcal.toLong(),
                protein_g = goals.proteinG.toLong(),
                carbs_g = goals.carbsG.toLong(),
                fat_g = goals.fatG.toLong(),
                water_goal_ml = goals.waterGoalMl?.toLong(),
                is_custom_override = if (goals.isCustomOverride) 1L else 0L,
                updated_at_epoch_ms = goals.updatedAtEpochMs,
            )
        }
    }

    override suspend fun clearAll(): OperationResult<Unit, ProfileError> = runWrite {
        database.transaction {
            profileQueries.deleteProfile()
            goalQueries.deleteAll()
        }
    }

    private suspend fun <T> runRead(block: () -> T): OperationResult<T, ProfileError> =
        withContext(ioDispatcher) {
            try {
                OperationResult.Success(block())
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                OperationResult.Error(ProfileError.READ_FAILED)
            }
        }

    private suspend fun runWrite(block: () -> Unit): OperationResult<Unit, ProfileError> =
        withContext(ioDispatcher) {
            try {
                block()
                OperationResult.Success(Unit)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                OperationResult.Error(ProfileError.WRITE_FAILED)
            }
        }

    private fun User_profile.toDomain(): UserProfile = UserProfile(
        sex = enumValueOrDefault(sex, BiologicalSex.OTHER),
        ageYears = age_years.toInt(),
        heightCm = height_cm,
        weightKg = weight_kg,
        activityLevel = enumValueOrDefault(activity_level, ActivityLevel.MODERATELY_ACTIVE),
        goalType = enumValueOrDefault(goal_type, NutritionGoalType.MAINTAIN),
        updatedAtEpochMs = updated_at_epoch_ms,
        firstName = first_name,
        isTakingCreatine = is_taking_creatine != 0L,
    )

    private fun Daily_goals.toDomain(): DailyGoals = DailyGoals(
        effectiveFromDate = LocalDate.parse(effective_from_date),
        caloriesKcal = calories_kcal.toInt(),
        proteinG = protein_g.toInt(),
        carbsG = carbs_g.toInt(),
        fatG = fat_g.toInt(),
        waterGoalMl = water_goal_ml?.toInt(),
        isCustomOverride = is_custom_override != 0L,
        updatedAtEpochMs = updated_at_epoch_ms,
    )

    private inline fun <reified T : Enum<T>> enumValueOrDefault(value: String, default: T): T =
        enumValues<T>().firstOrNull { it.name == value } ?: default
}
