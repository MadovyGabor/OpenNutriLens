package com.mgdevlab.opennutrilens.core.platform

enum class HealthConnectAvailability {
    AVAILABLE,
    NOT_INSTALLED,
    NOT_SUPPORTED,
}

/** Platform bridge for Health Connect nutrition sync availability and permissions. */
interface HealthConnectBridge {
    fun getAvailability(): HealthConnectAvailability
    suspend fun hasNutritionPermissions(): Boolean
    fun requiredPermissionStrings(): Set<String>
}
