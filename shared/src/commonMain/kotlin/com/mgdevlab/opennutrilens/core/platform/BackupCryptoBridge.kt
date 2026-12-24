package com.mgdevlab.opennutrilens.core.platform

/** Detected container format of raw imported backup bytes. */
enum class BackupArchiveKind {
    PLAIN_JSON,
    ZIP_PLAIN,
    ZIP_ENCRYPTED,
    INVALID,
}

/** Typed failure reasons returned by [BackupCryptoBridge]. */
sealed interface BackupCryptoError {
    data object WrongPassword : BackupCryptoError
    data object CorruptedArchive : BackupCryptoError
    data object MissingBackupEntry : BackupCryptoError
    data object FileTooLarge : BackupCryptoError
    data object EncryptionFailed : BackupCryptoError
    data object UnsupportedPlatform : BackupCryptoError
}

/** Result wrapper for [BackupCryptoBridge] operations. */
sealed interface BackupCryptoResult<out T> {
    data class Success<T>(val value: T) : BackupCryptoResult<T>
    data class Failure(val error: BackupCryptoError) : BackupCryptoResult<Nothing>
}

/**
 * Platform bridge for CSPRNG recovery key generation, archive format detection,
 * and standard WinZip AE-2 (AES-256) encrypted ZIP packaging.
 */
interface BackupCryptoBridge {
    /** Generates a CSPRNG recovery key formatted as `ONL-XXXX-XXXX-XXXX-XXXX-XXXX` (no 0/O/1/I/l). */
    fun generateRecoveryKey(): String

    /** Auto-detects plain JSON vs plain ZIP vs AES-encrypted ZIP from raw bytes. */
    suspend fun inspectBytes(bytes: ByteArray): BackupArchiveKind

    /** Creates a standard WinZip AE-2 AES-256 encrypted ZIP containing `backup.json`. */
    suspend fun createEncryptedZip(jsonContent: String, password: String): BackupCryptoResult<ByteArray>

    /** Extracts `backup.json` from a plain or encrypted ZIP (enforcing 50 MB size cap & no path traversal). */
    suspend fun extractBackupJsonFromZip(zipBytes: ByteArray, password: String?): BackupCryptoResult<String>

    companion object {
        const val BACKUP_JSON_ENTRY_NAME: String = "backup.json"
        const val MAX_UNCOMPRESSED_JSON_BYTES: Long = 50L * 1024 * 1024
    }
}
