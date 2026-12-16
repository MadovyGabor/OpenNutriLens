package com.mgdevlab.opennutrilens.core.platform

/**
 * Platform-specific storage helper for meal photos stored under app-private relative paths
 * (e.g., `meal_photos/<uuid>.jpg`).
 */
interface MealPhotoStorage {
    /** Deletes the photo at [relativePath] if it exists; ignores blank or missing files. */
    suspend fun deleteIfExists(relativePath: String)
}
