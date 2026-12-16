package com.mgdevlab.opennutrilens.core.platform

/** Platform bridge for barcode scanning (GmsBarcodeScanner on Android). */
interface BarcodeScannerBridge {
    fun isAvailable(): Boolean
    suspend fun scanBarcode(): Result<String?>
}
