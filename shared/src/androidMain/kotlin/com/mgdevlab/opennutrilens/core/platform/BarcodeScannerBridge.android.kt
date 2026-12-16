package com.mgdevlab.opennutrilens.core.platform

import android.content.Context
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class AndroidBarcodeScannerBridge(
    private val context: Context,
) : BarcodeScannerBridge {

    override fun isAvailable(): Boolean {
        val status = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
        return status == ConnectionResult.SUCCESS
    }

    override suspend fun scanBarcode(): Result<String?> = suspendCancellableCoroutine { continuation ->
        val scanner = GmsBarcodeScanning.getClient(context)
        scanner.startScan()
            .addOnSuccessListener { barcode ->
                if (continuation.isActive) {
                    continuation.resume(Result.success(barcode.rawValue))
                }
            }
            .addOnCanceledListener {
                if (continuation.isActive) {
                    continuation.resume(Result.success(null))
                }
            }
            .addOnFailureListener { error ->
                if (continuation.isActive) {
                    continuation.resume(Result.failure(error))
                }
            }
    }
}
