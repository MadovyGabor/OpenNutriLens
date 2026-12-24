package com.mgdevlab.opennutrilens.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberPhotoInputLauncher(
    onPhotoReady: (relativePath: String) -> Unit,
    onError: (PhotoCaptureError) -> Unit,
): PhotoInputLauncher = remember {
    object : PhotoInputLauncher {
        override val isCameraAvailable: Boolean = false
        override val isGalleryAvailable: Boolean = false
        override fun launchCamera() = onError(PhotoCaptureError.CAMERA_UNAVAILABLE)
        override fun launchGallery() = onError(PhotoCaptureError.CAPTURE_FAILED)
    }
}
