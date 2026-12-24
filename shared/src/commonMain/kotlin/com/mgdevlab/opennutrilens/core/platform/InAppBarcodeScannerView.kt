package com.mgdevlab.opennutrilens.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Controller exposed by [InAppBarcodeScannerView] so Compose UI can drive torch state. */
interface InAppBarcodeScannerController {
    val isReady: Boolean
    val hasFlash: Boolean
    val isFlashOn: Boolean
    fun toggleFlash()
}

/**
 * Full-bleed in-app live barcode scanner backed by CameraX + ML Kit on Android.
 * Detects `EAN_13`, `EAN_8`, `UPC_A`, and `UPC_E` codes and emits a single-shot callback.
 */
@Composable
expect fun InAppBarcodeScannerView(
    onBarcodeDetected: (String) -> Unit,
    onScannerError: () -> Unit,
    onManualEntryClick: () -> Unit,
    onControllerChanged: (InAppBarcodeScannerController) -> Unit,
    modifier: Modifier = Modifier,
    isScanningEnabled: Boolean = true,
)
