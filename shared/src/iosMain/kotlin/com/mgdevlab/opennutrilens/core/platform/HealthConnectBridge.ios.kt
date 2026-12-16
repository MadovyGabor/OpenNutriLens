package com.mgdevlab.opennutrilens.core.platform

class IosHealthConnectBridge : HealthConnectBridge {
    override fun getAvailability(): HealthConnectAvailability = HealthConnectAvailability.NOT_SUPPORTED

    override suspend fun hasNutritionPermissions(): Boolean = false

    override fun requiredPermissionStrings(): Set<String> = emptySet()
}
