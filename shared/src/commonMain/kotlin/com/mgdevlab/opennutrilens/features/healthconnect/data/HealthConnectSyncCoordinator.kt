package com.mgdevlab.opennutrilens.features.healthconnect.data

import com.mgdevlab.opennutrilens.core.domain.error.OperationResult
import com.mgdevlab.opennutrilens.core.domain.preferences.AppPreferencesRepository
import com.mgdevlab.opennutrilens.core.platform.HealthConnectAvailability
import com.mgdevlab.opennutrilens.core.platform.HealthConnectBridge
import com.mgdevlab.opennutrilens.core.platform.HealthConnectBridgeResult
import com.mgdevlab.opennutrilens.core.platform.HealthConnectPermission
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectPermissionState
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectRecordMapper
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncConfig
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncError
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncGateway
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncState
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectSyncStatusSnapshot
import com.mgdevlab.opennutrilens.features.healthconnect.domain.HealthConnectWeightUpdateEvent
import com.mgdevlab.opennutrilens.features.healthconnect.domain.ReconcileExternalHydrationUseCase
import com.mgdevlab.opennutrilens.features.healthconnect.domain.ReconcileExternalNutritionUseCase
import com.mgdevlab.opennutrilens.features.healthconnect.domain.ReconcileExternalWeightUseCase
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterLog
import com.mgdevlab.opennutrilens.features.hydration.domain.WaterRepository
import com.mgdevlab.opennutrilens.features.meals.domain.LoggedMeal
import com.mgdevlab.opennutrilens.features.meals.domain.MealRepository
import kotlin.time.Clock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

/**
 * Coordinates battery-friendly, Mutex-serialized bidirectional Health Connect synchronization.
 * Local SQLDelight remains the primary source of truth; Health Connect operations are best-effort.
 */
class HealthConnectSyncCoordinator(
    private val healthConnectBridge: HealthConnectBridge,
    private val appPreferencesRepository: AppPreferencesRepository,
    private val mealRepository: MealRepository,
    private val waterRepository: WaterRepository,
    private val reconcileExternalNutritionUseCase: ReconcileExternalNutritionUseCase,
    private val reconcileExternalHydrationUseCase: ReconcileExternalHydrationUseCase,
    private val reconcileExternalWeightUseCase: ReconcileExternalWeightUseCase,
    private val recordMapper: HealthConnectRecordMapper,
    private val clock: Clock = Clock.System,
    private val timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : HealthConnectSyncGateway {

    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val syncMutex = Mutex()
    private val lastDateSyncEpochMs = mutableMapOf<LocalDate, Long>()
    private var lastForegroundSyncEpochMs: Long? = null

    private val _status = MutableStateFlow(HealthConnectSyncStatusSnapshot())
    override val status: StateFlow<HealthConnectSyncStatusSnapshot> = _status.asStateFlow()

    private val _weightUpdateEvents = MutableSharedFlow<HealthConnectWeightUpdateEvent>(
        extraBufferCapacity = 4,
    )
    override val weightUpdateEvents: SharedFlow<HealthConnectWeightUpdateEvent> =
        _weightUpdateEvents.asSharedFlow()

    override suspend fun refreshStatus(): HealthConnectSyncStatusSnapshot {
        val availability = healthConnectBridge.getAvailability()
        val granted = if (availability == HealthConnectAvailability.AVAILABLE) {
            healthConnectBridge.getGrantedPermissions()
        } else {
            emptySet()
        }
        val prefs = appPreferencesRepository.observePreferences().firstOrNull()
        val current = _status.value
        val updated = current.copy(
            availability = availability,
            permissionState = HealthConnectPermissionState(granted),
            lastSyncedEpochMs = prefs?.hcLastSyncedEpochMs ?: current.lastSyncedEpochMs,
            lastError = if (availability != HealthConnectAvailability.AVAILABLE) {
                HealthConnectSyncError.NOT_AVAILABLE
            } else {
                current.lastError?.takeUnless { it == HealthConnectSyncError.NOT_AVAILABLE }
            },
        )
        _status.value = updated
        return updated
    }

    override suspend fun onMealSaved(meal: LoggedMeal) {
        if (meal.isReadOnly) return
        val config = currentConfig()
        if (!config.masterEnabled || !config.nutritionWrite) return
        if (healthConnectBridge.getAvailability() != HealthConnectAvailability.AVAILABLE) return
        val granted = healthConnectBridge.getGrantedPermissions()
        if (HealthConnectPermission.WRITE_NUTRITION !in granted) return

        val tz = timeZoneProvider()
        val dto = recordMapper.toHcNutritionRecord(meal, healthConnectBridge.ownPackageName, tz)
        healthConnectBridge.upsertNutritionRecord(dto)
    }

    override suspend fun onMealDeleted(mealUuid: String) {
        if (mealUuid.isBlank()) return
        val config = currentConfig()
        if (!config.masterEnabled || !config.nutritionWrite) return
        if (healthConnectBridge.getAvailability() != HealthConnectAvailability.AVAILABLE) return
        val granted = healthConnectBridge.getGrantedPermissions()
        if (HealthConnectPermission.WRITE_NUTRITION !in granted) return

        healthConnectBridge.deleteNutritionRecordByClientId(mealUuid)
    }

    override suspend fun onWaterSaved(log: WaterLog) {
        if (log.isReadOnly) return
        val config = currentConfig()
        if (!config.masterEnabled || !config.hydrationWrite) return
        if (healthConnectBridge.getAvailability() != HealthConnectAvailability.AVAILABLE) return
        val granted = healthConnectBridge.getGrantedPermissions()
        if (HealthConnectPermission.WRITE_HYDRATION !in granted) return

        val tz = timeZoneProvider()
        val dto = recordMapper.toHcHydrationRecord(log, healthConnectBridge.ownPackageName, tz)
        healthConnectBridge.upsertHydrationRecord(dto)
    }

    override suspend fun onWaterDeleted(logUuid: String) {
        if (logUuid.isBlank()) return
        val config = currentConfig()
        if (!config.masterEnabled || !config.hydrationWrite) return
        if (healthConnectBridge.getAvailability() != HealthConnectAvailability.AVAILABLE) return
        val granted = healthConnectBridge.getGrantedPermissions()
        if (HealthConnectPermission.WRITE_HYDRATION !in granted) return

        healthConnectBridge.deleteHydrationRecordByClientId(logUuid)
    }

    override suspend fun onWeightUpdated(
        weightKg: Double,
        localDate: LocalDate,
        updatedAtEpochMs: Long,
    ) {
        val config = currentConfig()
        if (!config.masterEnabled || !config.weightWrite) return
        if (healthConnectBridge.getAvailability() != HealthConnectAvailability.AVAILABLE) return
        val granted = healthConnectBridge.getGrantedPermissions()
        if (HealthConnectPermission.WRITE_WEIGHT !in granted) return

        val tz = timeZoneProvider()
        val dto = recordMapper.toHcWeightRecord(
            weightKg = weightKg,
            localDate = localDate,
            updatedAtEpochMs = updatedAtEpochMs,
            ownPackageName = healthConnectBridge.ownPackageName,
            timeZone = tz,
        )
        healthConnectBridge.upsertWeightRecord(dto)
    }

    override fun triggerForegroundSync() {
        val nowMs = clock.now().toEpochMilliseconds()
        val previous = lastForegroundSyncEpochMs
        if (previous != null && nowMs - previous < FOREGROUND_COOLDOWN_MS) return
        lastForegroundSyncEpochMs = nowMs

        scope.launch {
            val today = clock.now().toLocalDateTime(timeZoneProvider()).date
            pullRange(
                startDate = today.minus(FOREGROUND_LOOKBACK_DAYS - 1, DateTimeUnit.DAY),
                endDate = today,
                includeWeight = true,
            )
        }
    }

    override fun triggerDateSync(date: LocalDate) {
        val nowMs = clock.now().toEpochMilliseconds()
        val previous = lastDateSyncEpochMs[date]
        if (previous != null && nowMs - previous < DATE_SWITCH_COOLDOWN_MS) return
        lastDateSyncEpochMs[date] = nowMs

        scope.launch {
            pullRange(
                startDate = date,
                endDate = date,
                includeWeight = false,
            )
        }
    }

    override suspend fun syncNow(): HealthConnectSyncStatusSnapshot {
        val today = clock.now().toLocalDateTime(timeZoneProvider()).date
        return pullRange(
            startDate = today.minus(MANUAL_LOOKBACK_DAYS - 1, DateTimeUnit.DAY),
            endDate = today,
            includeWeight = true,
        )
    }

    override suspend fun syncTodayOutboundAndPullRecent(): HealthConnectSyncStatusSnapshot {
        val tz = timeZoneProvider()
        val today = clock.now().toLocalDateTime(tz).date
        val config = currentConfig()
        val availability = healthConnectBridge.getAvailability()

        if (config.masterEnabled && availability == HealthConnectAvailability.AVAILABLE) {
            val granted = healthConnectBridge.getGrantedPermissions()
            if (config.nutritionWrite && HealthConnectPermission.WRITE_NUTRITION in granted) {
                val editableMeals = (mealRepository.getEditableMealsForDate(today)
                    as? OperationResult.Success)?.data.orEmpty()
                editableMeals.forEach { meal ->
                    val dto = recordMapper.toHcNutritionRecord(
                        meal = meal,
                        ownPackageName = healthConnectBridge.ownPackageName,
                        timeZone = tz,
                    )
                    healthConnectBridge.upsertNutritionRecord(dto)
                }
            }
            if (config.hydrationWrite && HealthConnectPermission.WRITE_HYDRATION in granted) {
                val editableWater = (waterRepository.getEditableWaterLogsForDate(today)
                    as? OperationResult.Success)?.data.orEmpty()
                editableWater.forEach { log ->
                    val dto = recordMapper.toHcHydrationRecord(
                        log = log,
                        ownPackageName = healthConnectBridge.ownPackageName,
                        timeZone = tz,
                    )
                    healthConnectBridge.upsertHydrationRecord(dto)
                }
            }
        }

        return pullRange(
            startDate = today.minus(FOREGROUND_LOOKBACK_DAYS - 1, DateTimeUnit.DAY),
            endDate = today,
            includeWeight = true,
        )
    }

    private suspend fun pullRange(
        startDate: LocalDate,
        endDate: LocalDate,
        includeWeight: Boolean,
    ): HealthConnectSyncStatusSnapshot = syncMutex.withLock {
        val config = currentConfig()
        val availability = healthConnectBridge.getAvailability()
        if (availability != HealthConnectAvailability.AVAILABLE) {
            val unavailable = _status.value.copy(
                availability = availability,
                permissionState = HealthConnectPermissionState(),
                syncState = HealthConnectSyncState.ERROR,
                lastError = HealthConnectSyncError.NOT_AVAILABLE,
            )
            _status.value = unavailable
            return@withLock unavailable
        }

        val granted = healthConnectBridge.getGrantedPermissions()
        val permissionState = HealthConnectPermissionState(granted)

        if (!config.masterEnabled) {
            val idle = _status.value.copy(
                availability = availability,
                permissionState = permissionState,
                syncState = HealthConnectSyncState.IDLE,
                lastError = null,
            )
            _status.value = idle
            return@withLock idle
        }

        _status.value = _status.value.copy(
            availability = availability,
            permissionState = permissionState,
            syncState = HealthConnectSyncState.SYNCING,
            lastError = null,
        )

        val tz = timeZoneProvider()
        val startEpochMs = startDate.atStartOfDayIn(tz).toEpochMilliseconds()
        val endEpochMs = endDate.plus(1, DateTimeUnit.DAY).atStartOfDayIn(tz).toEpochMilliseconds()
        val today = clock.now().toLocalDateTime(tz).date

        var anyReadAttempted = false
        var anyError: HealthConnectSyncError? = null

        if (config.nutritionRead && HealthConnectPermission.READ_NUTRITION in granted) {
            anyReadAttempted = true
            when (val res = healthConnectBridge.readNutritionRecords(startEpochMs, endEpochMs)) {
                is HealthConnectBridgeResult.Success -> {
                    val rec = reconcileExternalNutritionUseCase(
                        startDate = startDate,
                        endDate = endDate,
                        records = res.data,
                        ownPackageName = healthConnectBridge.ownPackageName,
                        timeZone = tz,
                    )
                    if (rec is OperationResult.Error) {
                        anyError = rec.error
                    }
                }
                is HealthConnectBridgeResult.PermissionDenied -> {
                    anyError = HealthConnectSyncError.PERMISSIONS_MISSING
                }
                is HealthConnectBridgeResult.Unavailable -> {
                    anyError = HealthConnectSyncError.NOT_AVAILABLE
                }
                is HealthConnectBridgeResult.Failure -> {
                    anyError = HealthConnectSyncError.READ_FAILED
                }
            }
        }

        if (config.hydrationRead && HealthConnectPermission.READ_HYDRATION in granted) {
            anyReadAttempted = true
            when (val res = healthConnectBridge.readHydrationRecords(startEpochMs, endEpochMs)) {
                is HealthConnectBridgeResult.Success -> {
                    val rec = reconcileExternalHydrationUseCase(
                        startDate = startDate,
                        endDate = endDate,
                        records = res.data,
                        ownPackageName = healthConnectBridge.ownPackageName,
                        timeZone = tz,
                    )
                    if (rec is OperationResult.Error) {
                        anyError = rec.error
                    }
                }
                is HealthConnectBridgeResult.PermissionDenied -> {
                    anyError = HealthConnectSyncError.PERMISSIONS_MISSING
                }
                is HealthConnectBridgeResult.Unavailable -> {
                    anyError = HealthConnectSyncError.NOT_AVAILABLE
                }
                is HealthConnectBridgeResult.Failure -> {
                    anyError = HealthConnectSyncError.READ_FAILED
                }
            }
        }

        if (includeWeight && config.weightRead && HealthConnectPermission.READ_WEIGHT in granted) {
            anyReadAttempted = true
            when (val res = healthConnectBridge.readWeightRecords(startEpochMs, endEpochMs)) {
                is HealthConnectBridgeResult.Success -> {
                    val event = reconcileExternalWeightUseCase(
                        records = res.data,
                        ownPackageName = healthConnectBridge.ownPackageName,
                        autoRecalculateGoals = config.autoRecalcGoalsOnWeight,
                        today = today,
                    )
                    if (event != null) {
                        _weightUpdateEvents.tryEmit(event)
                    }
                }
                is HealthConnectBridgeResult.PermissionDenied -> {
                    anyError = HealthConnectSyncError.PERMISSIONS_MISSING
                }
                is HealthConnectBridgeResult.Unavailable -> {
                    anyError = HealthConnectSyncError.NOT_AVAILABLE
                }
                is HealthConnectBridgeResult.Failure -> {
                    anyError = HealthConnectSyncError.READ_FAILED
                }
            }
        }

        val nowMs = clock.now().toEpochMilliseconds()
        val finalState = when {
            anyError != null -> _status.value.copy(
                availability = availability,
                permissionState = permissionState,
                syncState = HealthConnectSyncState.ERROR,
                lastError = anyError,
            )
            !anyReadAttempted -> _status.value.copy(
                availability = availability,
                permissionState = permissionState,
                syncState = HealthConnectSyncState.IDLE,
                lastError = if (granted.isEmpty()) HealthConnectSyncError.PERMISSIONS_MISSING else null,
            )
            else -> {
                appPreferencesRepository.setHealthConnectLastSyncedEpochMs(nowMs)
                _status.value.copy(
                    availability = availability,
                    permissionState = permissionState,
                    syncState = HealthConnectSyncState.SYNCED,
                    lastSyncedEpochMs = nowMs,
                    lastError = null,
                )
            }
        }
        _status.value = finalState
        finalState
    }

    private suspend fun currentConfig(): HealthConnectSyncConfig {
        val prefs = appPreferencesRepository.observePreferences().firstOrNull()
        return prefs?.let(HealthConnectSyncConfig::fromPreferences) ?: HealthConnectSyncConfig()
    }

    companion object {
        const val FOREGROUND_COOLDOWN_MS: Long = 30_000L
        const val DATE_SWITCH_COOLDOWN_MS: Long = 10_000L
        const val FOREGROUND_LOOKBACK_DAYS: Int = 7
        const val MANUAL_LOOKBACK_DAYS: Int = 30
    }
}
