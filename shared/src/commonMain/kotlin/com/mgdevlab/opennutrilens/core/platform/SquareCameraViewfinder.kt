package com.mgdevlab.opennutrilens.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Controller exposed by [SquareCameraViewfinder] so Compose UI can style shutter & flash controls. */
interface SquareCameraController {
    val isReady: Boolean
    val isCapturing: Boolean
    val hasFlash: Boolean
    val isFlashOn: Boolean
    fun capture()
    fun toggleFlash()
}

/**
 * Embedded `1:1` square camera preview with platform permission handling and fallback UI.
 * Captured images are center-cropped to `1:1`, downscaled to max `1024x1024`, JPEG quality `80`,
 * and persisted in app-private storage (`meal_photos/<uuid>.jpg`).
 */
@Composable
expect fun SquareCameraViewfinder(
    onPhotoCaptured: (relativePath: String) -> Unit,
    onError: (PhotoCaptureError) -> Unit,
    onGalleryClick: () -> Unit,
    onControllerChanged: (SquareCameraController) -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
)
