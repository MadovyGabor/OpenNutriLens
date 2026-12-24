package com.mgdevlab.opennutrilens.features.healthconnect

import com.mgdevlab.opennutrilens.core.platform.HcHydrationRecord
import com.mgdevlab.opennutrilens.core.platform.HcNutritionRecord
import com.mgdevlab.opennutrilens.core.platform.HcWeightRecord
import com.mgdevlab.opennutrilens.core.platform.HealthConnectAvailability
import com.mgdevlab.opennutrilens.core.platform.HealthConnectBridge
import com.mgdevlab.opennutrilens.core.platform.HealthConnectBridgeResult
import com.mgdevlab.opennutrilens.core.platform.HealthConnectPermission

/** In-memory test double for [HealthConnectBridge]. */
class FakeHealthConnectBridge(
    var fakeAvailability: HealthConnectAvailability = HealthConnectAvailability.AVAILABLE,
    granted: Set<HealthConnectPermission> = HealthConnectPermission.entries.toSet(),
    override val ownPackageName: String = "com.mgdevlab.opennutrilens",
) : HealthConnectBridge {

    val grantedPermissions: MutableSet<HealthConnectPermission> = granted.toMutableSet()
    val nutritionRecords: MutableList<HcNutritionRecord> = mutableListOf()
    val hydrationRecords: MutableList<HcHydrationRecord> = mutableListOf()
    val weightRecords: MutableList<HcWeightRecord> = mutableListOf()

    val upsertedNutrition: MutableList<HcNutritionRecord> = mutableListOf()
    val deletedNutritionClientIds: MutableList<String> = mutableListOf()
    val upsertedHydration: MutableList<HcHydrationRecord> = mutableListOf()
    val deletedHydrationClientIds: MutableList<String> = mutableListOf()
    val upsertedWeight: MutableList<HcWeightRecord> = mutableListOf()
    val readNutritionRanges: MutableList<Pair<Long, Long>> = mutableListOf()
    val readHydrationRanges: MutableList<Pair<Long, Long>> = mutableListOf()
    val readWeightRanges: MutableList<Pair<Long, Long>> = mutableListOf()

    var openSettingsCalls: Int = 0
    var readNutritionError: HealthConnectBridgeResult<List<HcNutritionRecord>>? = null
    var readHydrationError: HealthConnectBridgeResult<List<HcHydrationRecord>>? = null
    var readWeightError: HealthConnectBridgeResult<List<HcWeightRecord>>? = null

    override fun getAvailability(): HealthConnectAvailability = fakeAvailability

    override suspend fun getGrantedPermissions(): Set<HealthConnectPermission> =
        grantedPermissions.toSet()

    override fun toPlatformPermissionStrings(
        permissions: Set<HealthConnectPermission>,
    ): Set<String> = permissions.map { "perm.${it.name}" }.toSet()

    override fun fromPlatformPermissionStrings(
        permissionStrings: Set<String>,
    ): Set<HealthConnectPermission> =
        permissionStrings.mapNotNull { str ->
            val name = str.removePrefix("perm.")
            HealthConnectPermission.entries.firstOrNull { it.name == name }
        }.toSet()

    override suspend fun hasNutritionPermissions(): Boolean =
        HealthConnectPermission.READ_NUTRITION in grantedPermissions &&
            HealthConnectPermission.WRITE_NUTRITION in grantedPermissions

    override fun requiredPermissionStrings(): Set<String> =
        toPlatformPermissionStrings(
            setOf(
                HealthConnectPermission.READ_NUTRITION,
                HealthConnectPermission.WRITE_NUTRITION,
            ),
        )

    override suspend fun upsertNutritionRecord(
        record: HcNutritionRecord,
    ): HealthConnectBridgeResult<String?> {
        if (fakeAvailability != HealthConnectAvailability.AVAILABLE) {
            return HealthConnectBridgeResult.Unavailable
        }
        upsertedNutrition += record
        nutritionRecords.removeAll {
            record.clientRecordId != null && it.clientRecordId == record.clientRecordId
        }
        val assignedId = record.recordId ?: "hc_rec_${upsertedNutrition.size}"
        nutritionRecords += record.copy(recordId = assignedId)
        return HealthConnectBridgeResult.Success(assignedId)
    }

    override suspend fun deleteNutritionRecordByClientId(
        clientRecordId: String,
    ): HealthConnectBridgeResult<Unit> {
        if (fakeAvailability != HealthConnectAvailability.AVAILABLE) {
            return HealthConnectBridgeResult.Unavailable
        }
        deletedNutritionClientIds += clientRecordId
        nutritionRecords.removeAll { it.clientRecordId == clientRecordId }
        return HealthConnectBridgeResult.Success(Unit)
    }

    override suspend fun readNutritionRecords(
        startEpochMs: Long,
        endEpochMs: Long,
    ): HealthConnectBridgeResult<List<HcNutritionRecord>> {
        readNutritionRanges += startEpochMs to endEpochMs
        readNutritionError?.let { return it }
        if (fakeAvailability != HealthConnectAvailability.AVAILABLE) {
            return HealthConnectBridgeResult.Unavailable
        }
        return HealthConnectBridgeResult.Success(
            nutritionRecords.filter { it.startEpochMs in startEpochMs..endEpochMs },
        )
    }

    override suspend fun upsertHydrationRecord(
        record: HcHydrationRecord,
    ): HealthConnectBridgeResult<String?> {
        if (fakeAvailability != HealthConnectAvailability.AVAILABLE) {
            return HealthConnectBridgeResult.Unavailable
        }
        upsertedHydration += record
        hydrationRecords.removeAll {
            record.clientRecordId != null && it.clientRecordId == record.clientRecordId
        }
        val assignedId = record.recordId ?: "hc_hyd_${upsertedHydration.size}"
        hydrationRecords += record.copy(recordId = assignedId)
        return HealthConnectBridgeResult.Success(assignedId)
    }

    override suspend fun deleteHydrationRecordByClientId(
        clientRecordId: String,
    ): HealthConnectBridgeResult<Unit> {
        if (fakeAvailability != HealthConnectAvailability.AVAILABLE) {
            return HealthConnectBridgeResult.Unavailable
        }
        deletedHydrationClientIds += clientRecordId
        hydrationRecords.removeAll { it.clientRecordId == clientRecordId }
        return HealthConnectBridgeResult.Success(Unit)
    }

    override suspend fun readHydrationRecords(
        startEpochMs: Long,
        endEpochMs: Long,
    ): HealthConnectBridgeResult<List<HcHydrationRecord>> {
        readHydrationRanges += startEpochMs to endEpochMs
        readHydrationError?.let { return it }
        if (fakeAvailability != HealthConnectAvailability.AVAILABLE) {
            return HealthConnectBridgeResult.Unavailable
        }
        return HealthConnectBridgeResult.Success(
            hydrationRecords.filter { it.startEpochMs in startEpochMs..endEpochMs },
        )
    }

    override suspend fun upsertWeightRecord(
        record: HcWeightRecord,
    ): HealthConnectBridgeResult<String?> {
        if (fakeAvailability != HealthConnectAvailability.AVAILABLE) {
            return HealthConnectBridgeResult.Unavailable
        }
        upsertedWeight += record
        val assignedId = record.recordId ?: "hc_wt_${upsertedWeight.size}"
        return HealthConnectBridgeResult.Success(assignedId)
    }

    override suspend fun readWeightRecords(
        startEpochMs: Long,
        endEpochMs: Long,
    ): HealthConnectBridgeResult<List<HcWeightRecord>> {
        readWeightRanges += startEpochMs to endEpochMs
        readWeightError?.let { return it }
        if (fakeAvailability != HealthConnectAvailability.AVAILABLE) {
            return HealthConnectBridgeResult.Unavailable
        }
        return HealthConnectBridgeResult.Success(
            weightRecords.filter { it.timeEpochMs in startEpochMs..endEpochMs },
        )
    }

    override fun openHealthConnectSettings(): Boolean {
        openSettingsCalls++
        return true
    }

    override fun resolveAppLabel(packageName: String): String? =
        if (packageName == "com.sec.android.app.shealth") "Samsung Health" else null
}
