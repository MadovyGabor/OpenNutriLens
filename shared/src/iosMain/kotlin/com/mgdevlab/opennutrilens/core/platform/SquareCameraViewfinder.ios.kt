package com.mgdevlab.opennutrilens.core.platform

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
actual fun SquareCameraViewfinder(
    onPhotoCaptured: (relativePath: String) -> Unit,
    onError: (PhotoCaptureError) -> Unit,
    onGalleryClick: () -> Unit,
    onControllerChanged: (SquareCameraController) -> Unit,
    modifier: Modifier,
    isEnabled: Boolean,
) {
    val controller = remember {
        object : SquareCameraController {
            override val isReady: Boolean = false
            override val isCapturing: Boolean = false
            override val hasFlash: Boolean = false
            override val isFlashOn: Boolean = false
            override fun capture() = onError(PhotoCaptureError.CAMERA_UNAVAILABLE)
            override fun toggleFlash() = Unit
        }
    }

    LaunchedEffect(controller) {
        onControllerChanged(controller)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.CameraAlt,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(40.dp),
        )
    }
}
