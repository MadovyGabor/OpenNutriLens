package com.mgdevlab.opennutrilens.core.platform

import androidx.compose.runtime.Composable

/** Error categories emitted when capturing, picking, or compressing a meal photo fails. */
enum class PhotoCaptureError {
    CAMERA_UNAVAILABLE,
    CAPTURE_FAILED,
    PROCESSING_FAILED,
}

/** Platform bridge for launching the system camera or photo gallery picker. */
interface PhotoInputLauncher {
    val isCameraAvailable: Boolean
    val isGalleryAvailable: Boolean
    fun launchCamera()
    fun launchGallery()
}

/**
 * Remembers a platform-native [PhotoInputLauncher] that compresses the chosen image (max 1024px
 * wide, JPEG quality 80), persists it to app-private storage, and invokes [onPhotoReady] with the
 * relative path (e.g. `meal_photos/<uuid>.jpg`).
 */
@Composable
expect fun rememberPhotoInputLauncher(
    onPhotoReady: (relativePath: String) -> Unit,
    onError: (PhotoCaptureError) -> Unit,
): PhotoInputLauncher
