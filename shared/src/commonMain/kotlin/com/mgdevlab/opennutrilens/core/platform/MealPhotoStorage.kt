package com.mgdevlab.opennutrilens.core.platform

/**
 * Platform-specific storage helper for meal photos stored under app-private relative paths
 * (e.g., `meal_photos/<uuid>.jpg`).
 */
interface MealPhotoStorage {
    /** Deletes the photo at [relativePath] if it exists; ignores blank or missing files. */
    suspend fun deleteIfExists(relativePath: String)

    /** Reads raw JPEG bytes at [relativePath], or returns `null` if blank/missing/invalid. */
    suspend fun readBytes(relativePath: String): ByteArray?

    /** Returns a platform-specific display model suitable for Coil 3 `AsyncImage`, or `null`. */
    fun resolveDisplayModel(relativePath: String): Any?
}
