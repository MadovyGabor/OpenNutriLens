package com.mgdevlab.opennutrilens.core.platform

class IosBarcodeScannerBridge : BarcodeScannerBridge {
    override fun isAvailable(): Boolean = false

    override suspend fun scanBarcode(): Result<String?> = Result.failure(
        UnsupportedOperationException("iOS barcode scanner is planned for v2.0 (feat/multi-provider-ios)."),
    )
}
