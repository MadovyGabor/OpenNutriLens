package com.mgdevlab.opennutrilens.features.backup.domain

import com.mgdevlab.opennutrilens.core.platform.BackupArchiveKind
import com.mgdevlab.opennutrilens.core.platform.BackupCryptoBridge
import com.mgdevlab.opennutrilens.core.platform.BackupCryptoError
import com.mgdevlab.opennutrilens.core.platform.BackupCryptoResult
import com.mgdevlab.opennutrilens.core.platform.BackupFileBridge
import com.mgdevlab.opennutrilens.core.platform.BackupIoError
import com.mgdevlab.opennutrilens.core.platform.BackupIoResult
import com.mgdevlab.opennutrilens.core.platform.SecureKeyStore

sealed interface PrepareBackupImportResult {
    data class ReadyForPreview(val preview: BackupImportPreview) : PrepareBackupImportResult
    data class NeedsPassword(
        val rawBytes: ByteArray,
        val attemptedSavedKeyFailed: Boolean,
    ) : PrepareBackupImportResult {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is NeedsPassword) return false
            return attemptedSavedKeyFailed == other.attemptedSavedKeyFailed &&
                rawBytes.contentEquals(other.rawBytes)
        }

        override fun hashCode(): Int = 31 * rawBytes.contentHashCode() + attemptedSavedKeyFailed.hashCode()
    }
    data class Failure(val error: BackupImportError) : PrepareBackupImportResult
}

/**
 * Reads backup bytes from SAF (or accepts already-loaded bytes after a password prompt),
 * auto-detects JSON / plain ZIP / AES-256 encrypted ZIP, validates schemaVersion, and builds preview data.
 */
class PrepareBackupImportUseCase(
    private val backupFileBridge: BackupFileBridge,
    private val cryptoBridge: BackupCryptoBridge,
    private val serializer: BackupSerializer,
    private val backupRepository: BackupRepository,
    private val secureKeyStore: SecureKeyStore,
) {
    suspend fun fromUri(uriString: String): PrepareBackupImportResult =
        when (val readResult = backupFileBridge.readBytesFromUri(uriString)) {
            is BackupIoResult.Success -> fromBytes(readResult.value, passwordOverride = null)
            is BackupIoResult.Failure -> PrepareBackupImportResult.Failure(
                when (readResult.reason) {
                    BackupIoError.FILE_TOO_LARGE -> BackupImportError.FileTooLarge
                    BackupIoError.UNSUPPORTED_PLATFORM -> BackupImportError.UnsupportedPlatform
                    else -> BackupImportError.ReadFailed
                },
            )
        }

    suspend fun fromBytes(
        rawBytes: ByteArray,
        passwordOverride: String? = null,
    ): PrepareBackupImportResult {
        return when (cryptoBridge.inspectBytes(rawBytes)) {
            BackupArchiveKind.PLAIN_JSON -> {
                val jsonText = rawBytes.decodeToString()
                decodeToPreview(jsonText, isEncrypted = false)
            }

            BackupArchiveKind.ZIP_PLAIN -> {
                when (val extract = cryptoBridge.extractBackupJsonFromZip(rawBytes, password = null)) {
                    is BackupCryptoResult.Success -> decodeToPreview(extract.value, isEncrypted = false)
                    is BackupCryptoResult.Failure -> PrepareBackupImportResult.Failure(extract.error.toImportError())
                }
            }

            BackupArchiveKind.ZIP_ENCRYPTED -> {
                if (passwordOverride != null) {
                    return when (val extract = cryptoBridge.extractBackupJsonFromZip(rawBytes, passwordOverride)) {
                        is BackupCryptoResult.Success -> decodeToPreview(extract.value, isEncrypted = true)
                        is BackupCryptoResult.Failure -> PrepareBackupImportResult.Failure(extract.error.toImportError())
                    }
                }
                val savedKey = secureKeyStore.getString(SecureKeyStore.BACKUP_ENCRYPTION_KEY)
                    ?.takeIf { it.isNotBlank() }
                if (savedKey != null) {
                    return when (val extract = cryptoBridge.extractBackupJsonFromZip(rawBytes, savedKey)) {
                        is BackupCryptoResult.Success -> decodeToPreview(extract.value, isEncrypted = true)
                        is BackupCryptoResult.Failure -> {
                            if (extract.error == BackupCryptoError.WrongPassword) {
                                PrepareBackupImportResult.NeedsPassword(
                                    rawBytes = rawBytes,
                                    attemptedSavedKeyFailed = true,
                                )
                            } else {
                                PrepareBackupImportResult.Failure(extract.error.toImportError())
                            }
                        }
                    }
                }
                PrepareBackupImportResult.NeedsPassword(
                    rawBytes = rawBytes,
                    attemptedSavedKeyFailed = false,
                )
            }

            BackupArchiveKind.INVALID -> PrepareBackupImportResult.Failure(BackupImportError.InvalidFormat)
        }
    }

    private suspend fun decodeToPreview(
        jsonText: String,
        isEncrypted: Boolean,
    ): PrepareBackupImportResult = when (val decoded = serializer.decode(jsonText)) {
        is BackupDecodeResult.Success -> {
            val localCounts = backupRepository.getLocalDataCounts()
            PrepareBackupImportResult.ReadyForPreview(
                BackupImportPreview(
                    payload = decoded.payload,
                    localCounts = localCounts,
                    isEncrypted = isEncrypted,
                ),
            )
        }
        is BackupDecodeResult.Failure -> PrepareBackupImportResult.Failure(decoded.error)
    }

    private fun BackupCryptoError.toImportError(): BackupImportError = when (this) {
        BackupCryptoError.WrongPassword -> BackupImportError.WrongPassword
        BackupCryptoError.CorruptedArchive -> BackupImportError.CorruptedArchive
        BackupCryptoError.MissingBackupEntry -> BackupImportError.MissingBackupEntry
        BackupCryptoError.FileTooLarge -> BackupImportError.FileTooLarge
        BackupCryptoError.EncryptionFailed -> BackupImportError.CorruptedArchive
        BackupCryptoError.UnsupportedPlatform -> BackupImportError.UnsupportedPlatform
    }
}
