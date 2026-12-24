package com.mgdevlab.opennutrilens.core.platform

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.MealType
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Mass
import androidx.health.connect.client.units.Volume
import kotlinx.coroutines.CancellationException
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.concurrent.ConcurrentHashMap

class AndroidHealthConnectBridge(
    private val context: Context,
) : HealthConnectBridge {

    private val appLabelCache = ConcurrentHashMap<String, String>()

    override val ownPackageName: String = context.packageName

    private val permissionToString: Map<HealthConnectPermission, String> = mapOf(
        HealthConnectPermission.READ_NUTRITION to
            HealthPermission.getReadPermission(NutritionRecord::class),
        HealthConnectPermission.WRITE_NUTRITION to
            HealthPermission.getWritePermission(NutritionRecord::class),
        HealthConnectPermission.READ_HYDRATION to
            HealthPermission.getReadPermission(HydrationRecord::class),
        HealthConnectPermission.WRITE_HYDRATION to
            HealthPermission.getWritePermission(HydrationRecord::class),
        HealthConnectPermission.READ_WEIGHT to
            HealthPermission.getReadPermission(WeightRecord::class),
        HealthConnectPermission.WRITE_WEIGHT to
            HealthPermission.getWritePermission(WeightRecord::class),
    )

    private val stringToPermission: Map<String, HealthConnectPermission> =
        permissionToString.entries.associate { (key, value) -> value to key }

    private val nutritionPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(NutritionRecord::class),
        HealthPermission.getWritePermission(NutritionRecord::class),
    )

    override fun getAvailability(): HealthConnectAvailability =
        when (HealthConnectClient.getSdkStatus(context)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                HealthConnectAvailability.NOT_INSTALLED
            else -> HealthConnectAvailability.NOT_SUPPORTED
        }

    override suspend fun getGrantedPermissions(): Set<HealthConnectPermission> {
        val client = getClientOrNull() ?: return emptySet()
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            fromPlatformPermissionStrings(granted)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            emptySet()
        }
    }

    override fun toPlatformPermissionStrings(
        permissions: Set<HealthConnectPermission>,
    ): Set<String> = permissions.mapNotNull { permissionToString[it] }.toSet()

    override fun fromPlatformPermissionStrings(
        permissionStrings: Set<String>,
    ): Set<HealthConnectPermission> = permissionStrings.mapNotNull { stringToPermission[it] }.toSet()

    override suspend fun hasNutritionPermissions(): Boolean {
        val client = getClientOrNull() ?: return false
        return try {
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(nutritionPermissions)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            false
        }
    }

    override fun requiredPermissionStrings(): Set<String> = nutritionPermissions

    override suspend fun upsertNutritionRecord(
        record: HcNutritionRecord,
    ): HealthConnectBridgeResult<String?> = execute { client ->
        val startInstant = Instant.ofEpochMilli(record.startEpochMs)
        val endInstant = Instant.ofEpochMilli(maxOf(record.endEpochMs, record.startEpochMs + 1_000L))
        val zoneOffset = resolveZoneOffset(startInstant, record.zoneOffsetSeconds)
        val sdkRecord = NutritionRecord(
            startTime = startInstant,
            startZoneOffset = zoneOffset,
            endTime = endInstant,
            endZoneOffset = zoneOffset,
            metadata = record.clientRecordId?.let { cid ->
                Metadata.manualEntry(
                    clientRecordId = cid,
                    clientRecordVersion = record.lastModifiedEpochMs.coerceAtLeast(1L),
                )
            } ?: Metadata.manualEntry(),
            name = record.name,
            mealType = record.mealType.toSdkMealType(),
            energy = Energy.kilocalories(record.caloriesKcal.coerceIn(0.0, 100_000.0)),
            protein = Mass.grams(record.proteinG.coerceIn(0.0, 10_000.0)),
            totalCarbohydrate = Mass.grams(record.carbsG.coerceIn(0.0, 10_000.0)),
            totalFat = Mass.grams(record.fatG.coerceIn(0.0, 10_000.0)),
        )
        client.insertRecords(listOf(sdkRecord)).recordIdsList.firstOrNull()
    }

    override suspend fun deleteNutritionRecordByClientId(
        clientRecordId: String,
    ): HealthConnectBridgeResult<Unit> = execute { client ->
        client.deleteRecords(
            recordType = NutritionRecord::class,
            recordIdsList = emptyList(),
            clientRecordIdsList = listOf(clientRecordId),
        )
    }

    override suspend fun readNutritionRecords(
        startEpochMs: Long,
        endEpochMs: Long,
    ): HealthConnectBridgeResult<List<HcNutritionRecord>> = execute { client ->
        val results = mutableListOf<HcNutritionRecord>()
        val timeRange = TimeRangeFilter.between(
            Instant.ofEpochMilli(startEpochMs),
            Instant.ofEpochMilli(maxOf(endEpochMs, startEpochMs + 1_000L)),
        )
        var pageToken: String? = null
        do {
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = NutritionRecord::class,
                    timeRangeFilter = timeRange,
                    pageToken = pageToken,
                ),
            )
            response.records.forEach { rec ->
                val packageName = rec.metadata.dataOrigin.packageName
                results += HcNutritionRecord(
                    recordId = rec.metadata.id,
                    clientRecordId = rec.metadata.clientRecordId,
                    startEpochMs = rec.startTime.toEpochMilli(),
                    endEpochMs = rec.endTime.toEpochMilli(),
                    zoneOffsetSeconds = rec.startZoneOffset?.totalSeconds,
                    name = rec.name,
                    mealType = rec.mealType.toHcMealType(),
                    caloriesKcal = rec.energy?.inKilocalories ?: 0.0,
                    proteinG = rec.protein?.inGrams ?: 0.0,
                    carbsG = rec.totalCarbohydrate?.inGrams ?: 0.0,
                    fatG = rec.totalFat?.inGrams ?: 0.0,
                    sourcePackageName = packageName,
                    sourceAppLabel = resolveAppLabel(packageName),
                    lastModifiedEpochMs = rec.metadata.lastModifiedTime.toEpochMilli(),
                )
            }
            pageToken = response.pageToken
        } while (pageToken != null)
        results
    }

    override suspend fun upsertHydrationRecord(
        record: HcHydrationRecord,
    ): HealthConnectBridgeResult<String?> = execute { client ->
        val startInstant = Instant.ofEpochMilli(record.startEpochMs)
        val endInstant = Instant.ofEpochMilli(maxOf(record.endEpochMs, record.startEpochMs + 1_000L))
        val zoneOffset = resolveZoneOffset(startInstant, record.zoneOffsetSeconds)
        val sdkRecord = HydrationRecord(
            startTime = startInstant,
            startZoneOffset = zoneOffset,
            endTime = endInstant,
            endZoneOffset = zoneOffset,
            metadata = record.clientRecordId?.let { cid ->
                Metadata.manualEntry(
                    clientRecordId = cid,
                    clientRecordVersion = record.lastModifiedEpochMs.coerceAtLeast(1L),
                )
            } ?: Metadata.manualEntry(),
            volume = Volume.milliliters(record.volumeMl.coerceIn(1.0, 100_000.0)),
        )
        client.insertRecords(listOf(sdkRecord)).recordIdsList.firstOrNull()
    }

    override suspend fun deleteHydrationRecordByClientId(
        clientRecordId: String,
    ): HealthConnectBridgeResult<Unit> = execute { client ->
        client.deleteRecords(
            recordType = HydrationRecord::class,
            recordIdsList = emptyList(),
            clientRecordIdsList = listOf(clientRecordId),
        )
    }

    override suspend fun readHydrationRecords(
        startEpochMs: Long,
        endEpochMs: Long,
    ): HealthConnectBridgeResult<List<HcHydrationRecord>> = execute { client ->
        val results = mutableListOf<HcHydrationRecord>()
        val timeRange = TimeRangeFilter.between(
            Instant.ofEpochMilli(startEpochMs),
            Instant.ofEpochMilli(maxOf(endEpochMs, startEpochMs + 1_000L)),
        )
        var pageToken: String? = null
        do {
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = HydrationRecord::class,
                    timeRangeFilter = timeRange,
                    pageToken = pageToken,
                ),
            )
            response.records.forEach { rec ->
                val packageName = rec.metadata.dataOrigin.packageName
                results += HcHydrationRecord(
                    recordId = rec.metadata.id,
                    clientRecordId = rec.metadata.clientRecordId,
                    startEpochMs = rec.startTime.toEpochMilli(),
                    endEpochMs = rec.endTime.toEpochMilli(),
                    zoneOffsetSeconds = rec.startZoneOffset?.totalSeconds,
                    volumeMl = rec.volume.inMilliliters,
                    sourcePackageName = packageName,
                    sourceAppLabel = resolveAppLabel(packageName),
                    lastModifiedEpochMs = rec.metadata.lastModifiedTime.toEpochMilli(),
                )
            }
            pageToken = response.pageToken
        } while (pageToken != null)
        results
    }

    override suspend fun upsertWeightRecord(
        record: HcWeightRecord,
    ): HealthConnectBridgeResult<String?> = execute { client ->
        val timeInstant = Instant.ofEpochMilli(record.timeEpochMs)
        val zoneOffset = resolveZoneOffset(timeInstant, record.zoneOffsetSeconds)
        val sdkRecord = WeightRecord(
            time = timeInstant,
            zoneOffset = zoneOffset,
            metadata = record.clientRecordId?.let { cid ->
                Metadata.manualEntry(
                    clientRecordId = cid,
                    clientRecordVersion = record.lastModifiedEpochMs.coerceAtLeast(1L),
                )
            } ?: Metadata.manualEntry(),
            weight = Mass.kilograms(record.weightKg.coerceIn(1.0, 1000.0)),
        )
        client.insertRecords(listOf(sdkRecord)).recordIdsList.firstOrNull()
    }

    override suspend fun readWeightRecords(
        startEpochMs: Long,
        endEpochMs: Long,
    ): HealthConnectBridgeResult<List<HcWeightRecord>> = execute { client ->
        val results = mutableListOf<HcWeightRecord>()
        val timeRange = TimeRangeFilter.between(
            Instant.ofEpochMilli(startEpochMs),
            Instant.ofEpochMilli(maxOf(endEpochMs, startEpochMs + 1_000L)),
        )
        var pageToken: String? = null
        do {
            val response = client.readRecords(
                ReadRecordsRequest(
                    recordType = WeightRecord::class,
                    timeRangeFilter = timeRange,
                    pageToken = pageToken,
                ),
            )
            response.records.forEach { rec ->
                val packageName = rec.metadata.dataOrigin.packageName
                results += HcWeightRecord(
                    recordId = rec.metadata.id,
                    clientRecordId = rec.metadata.clientRecordId,
                    timeEpochMs = rec.time.toEpochMilli(),
                    zoneOffsetSeconds = rec.zoneOffset?.totalSeconds,
                    weightKg = rec.weight.inKilograms,
                    sourcePackageName = packageName,
                    sourceAppLabel = resolveAppLabel(packageName),
                    lastModifiedEpochMs = rec.metadata.lastModifiedTime.toEpochMilli(),
                )
            }
            pageToken = response.pageToken
        } while (pageToken != null)
        results
    }

    override fun openHealthConnectSettings(): Boolean {
        val candidates = if (getAvailability() == HealthConnectAvailability.NOT_INSTALLED) {
            listOf(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("market://details?id=com.google.android.apps.healthdata&url=healthconnect%3A%2F%2Fonboarding"),
                ),
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.apps.healthdata"),
                ),
            )
        } else {
            listOf(
                Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS),
                Intent("android.health.connect.action.HEALTH_HOME_SETTINGS"),
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null),
                ),
            )
        }

        for (intent in candidates) {
            val launched = runCatching {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) return true
        }
        return false
    }

    override fun resolveAppLabel(packageName: String): String? {
        if (packageName.isBlank()) return null
        appLabelCache[packageName]?.let { return it }

        val resolvedFromPm = runCatching {
            val appInfo = context.packageManager.getApplicationInfo(packageName, 0)
            context.packageManager.getApplicationLabel(appInfo).toString().trim()
                .takeIf { it.isNotEmpty() }
        }.getOrNull()

        val label = resolvedFromPm ?: KNOWN_APP_LABELS[packageName]
        if (label != null) {
            appLabelCache[packageName] = label
        }
        return label
    }

    private fun getClientOrNull(): HealthConnectClient? {
        if (getAvailability() != HealthConnectAvailability.AVAILABLE) return null
        return runCatching { HealthConnectClient.getOrCreate(context) }.getOrNull()
    }

    private suspend fun <T> execute(
        block: suspend (HealthConnectClient) -> T,
    ): HealthConnectBridgeResult<T> {
        val client = getClientOrNull() ?: return HealthConnectBridgeResult.Unavailable
        return try {
            HealthConnectBridgeResult.Success(block(client))
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: SecurityException) {
            HealthConnectBridgeResult.PermissionDenied
        } catch (exception: Exception) {
            HealthConnectBridgeResult.Failure(exception.message)
        }
    }

    private fun resolveZoneOffset(instant: Instant, zoneOffsetSeconds: Int?): ZoneOffset =
        zoneOffsetSeconds?.let(ZoneOffset::ofTotalSeconds)
            ?: ZoneId.systemDefault().rules.getOffset(instant)

    private fun HcMealType.toSdkMealType(): Int = when (this) {
        HcMealType.BREAKFAST -> MealType.MEAL_TYPE_BREAKFAST
        HcMealType.LUNCH -> MealType.MEAL_TYPE_LUNCH
        HcMealType.DINNER -> MealType.MEAL_TYPE_DINNER
        HcMealType.SNACK -> MealType.MEAL_TYPE_SNACK
        HcMealType.UNKNOWN -> MealType.MEAL_TYPE_UNKNOWN
    }

    private fun Int.toHcMealType(): HcMealType = when (this) {
        MealType.MEAL_TYPE_BREAKFAST -> HcMealType.BREAKFAST
        MealType.MEAL_TYPE_LUNCH -> HcMealType.LUNCH
        MealType.MEAL_TYPE_DINNER -> HcMealType.DINNER
        MealType.MEAL_TYPE_SNACK -> HcMealType.SNACK
        else -> HcMealType.UNKNOWN
    }

    private companion object {
        val KNOWN_APP_LABELS: Map<String, String> = mapOf(
            "com.sec.android.app.shealth" to "Samsung Health",
            "com.myfitnesspal.android" to "MyFitnessPal",
            "com.fitbit.FitbitMobile" to "Fitbit",
            "com.google.android.apps.fitness" to "Google Fit",
            "com.garmin.android.apps.connectmobile" to "Garmin Connect",
            "com.yazio.android" to "YAZIO",
            "com.fatsecret.android" to "FatSecret",
            "com.cronometer.android.gold" to "Cronometer",
            "com.withings.wiscale2" to "Withings",
            "com.xiaomi.hm.health" to "Zepp Life",
            "com.huami.watch.hmwatchmanager" to "Zepp",
            "com.huawei.health" to "Huawei Health",
            "com.sillens.shapeupclub" to "Lifesum",
            "com.fitnow.loseit" to "Lose It!",
            "com.sbs.diet" to "MacroFactor",
            "com.strava" to "Strava",
        )
    }
}
