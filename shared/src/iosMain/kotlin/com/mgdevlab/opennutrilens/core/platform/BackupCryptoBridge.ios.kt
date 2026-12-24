package com.mgdevlab.opennutrilens.core.platform

class IosBackupCryptoBridge : BackupCryptoBridge {
    override fun generateRecoveryKey(): String {
        // v2.0: implement using SecRandomCopyBytes + Compression/CryptoKit
        error("iOS backup encryption is planned for v2.0.")
    }

    override suspend fun inspectBytes(bytes: ByteArray): BackupArchiveKind = BackupArchiveKind.INVALID

    override suspend fun createEncryptedZip(
        jsonContent: String,
        password: String,
    ): BackupCryptoResult<ByteArray> =
        BackupCryptoResult.Failure(BackupCryptoError.UnsupportedPlatform)

    override suspend fun extractBackupJsonFromZip(
        zipBytes: ByteArray,
        password: String?,
    ): BackupCryptoResult<String> =
        BackupCryptoResult.Failure(BackupCryptoError.UnsupportedPlatform)
}
