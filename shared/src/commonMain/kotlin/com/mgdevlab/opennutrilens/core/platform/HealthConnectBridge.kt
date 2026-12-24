package com.mgdevlab.opennutrilens.core.platform

/** Availability state of Health Connect on the current device. */
enum class HealthConnectAvailability {
    AVAILABLE,
    NOT_INSTALLED,
    NOT_SUPPORTED,
}

/** Logical Health Connect permissions used by OpenNutriLens. */
enum class HealthConnectPermission {
    READ_NUTRITION,
    WRITE_NUTRITION,
    READ_HYDRATION,
    WRITE_HYDRATION,
    READ_WEIGHT,
    WRITE_WEIGHT,
}

/** Meal category mapped to/from Health Connect `NutritionRecord.mealType`. */
enum class HcMealType {
    BREAKFAST,
    LUNCH,
    DINNER,
    SNACK,
    UNKNOWN,
}

/** Pure-Kotlin transport DTO for a Health Connect `NutritionRecord`. */
data class HcNutritionRecord(
    val recordId: String? = null,
    val clientRecordId: String? = null,
    val startEpochMs: Long,
    val endEpochMs: Long,
    val zoneOffsetSeconds: Int? = null,
    val name: String? = null,
    val mealType: HcMealType = HcMealType.UNKNOWN,
    val caloriesKcal: Double = 0.0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val sourcePackageName: String = "",
    val sourceAppLabel: String? = null,
    val lastModifiedEpochMs: Long = startEpochMs,
)

/** Pure-Kotlin transport DTO for a Health Connect `HydrationRecord`. */
data class HcHydrationRecord(
    val recordId: String? = null,
    val clientRecordId: String? = null,
    val startEpochMs: Long,
    val endEpochMs: Long,
    val zoneOffsetSeconds: Int? = null,
    val volumeMl: Double,
    val sourcePackageName: String = "",
    val sourceAppLabel: String? = null,
    val lastModifiedEpochMs: Long = startEpochMs,
)

/** Pure-Kotlin transport DTO for a Health Connect `WeightRecord`. */
data class HcWeightRecord(
    val recordId: String? = null,
    val clientRecordId: String? = null,
    val timeEpochMs: Long,
    val zoneOffsetSeconds: Int? = null,
    val weightKg: Double,
    val sourcePackageName: String = "",
    val sourceAppLabel: String? = null,
    val lastModifiedEpochMs: Long = timeEpochMs,
)

/** Result wrapper for platform Health Connect bridge operations. */
sealed interface HealthConnectBridgeResult<out T> {
    data class Success<T>(val data: T) : HealthConnectBridgeResult<T>
    data object Unavailable : HealthConnectBridgeResult<Nothing>
    data object PermissionDenied : HealthConnectBridgeResult<Nothing>
    data class Failure(val message: String? = null) : HealthConnectBridgeResult<Nothing>
}

/** Platform bridge for bidirectional Health Connect nutrition, hydration, and weight sync. */
interface HealthConnectBridge {
    val ownPackageName: String
        get() = "com.mgdevlab.opennutrilens"

    fun getAvailability(): HealthConnectAvailability

    suspend fun getGrantedPermissions(): Set<HealthConnectPermission> = emptySet()

    fun toPlatformPermissionStrings(permissions: Set<HealthConnectPermission>): Set<String> =
        emptySet()

    fun fromPlatformPermissionStrings(permissionStrings: Set<String>): Set<HealthConnectPermission> =
        emptySet()

    suspend fun hasNutritionPermissions(): Boolean

    fun requiredPermissionStrings(): Set<String>

    suspend fun upsertNutritionRecord(
        record: HcNutritionRecord,
    ): HealthConnectBridgeResult<String?> = HealthConnectBridgeResult.Unavailable

    suspend fun deleteNutritionRecordByClientId(
        clientRecordId: String,
    ): HealthConnectBridgeResult<Unit> = HealthConnectBridgeResult.Unavailable

    suspend fun readNutritionRecords(
        startEpochMs: Long,
        endEpochMs: Long,
    ): HealthConnectBridgeResult<List<HcNutritionRecord>> = HealthConnectBridgeResult.Unavailable

    suspend fun upsertHydrationRecord(
        record: HcHydrationRecord,
    ): HealthConnectBridgeResult<String?> = HealthConnectBridgeResult.Unavailable

    suspend fun deleteHydrationRecordByClientId(
        clientRecordId: String,
    ): HealthConnectBridgeResult<Unit> = HealthConnectBridgeResult.Unavailable

    suspend fun readHydrationRecords(
        startEpochMs: Long,
        endEpochMs: Long,
    ): HealthConnectBridgeResult<List<HcHydrationRecord>> = HealthConnectBridgeResult.Unavailable

    suspend fun upsertWeightRecord(
        record: HcWeightRecord,
    ): HealthConnectBridgeResult<String?> = HealthConnectBridgeResult.Unavailable

    suspend fun readWeightRecords(
        startEpochMs: Long,
        endEpochMs: Long,
    ): HealthConnectBridgeResult<List<HcWeightRecord>> = HealthConnectBridgeResult.Unavailable

    fun openHealthConnectSettings(): Boolean = false

    fun resolveAppLabel(packageName: String): String? = null
}
