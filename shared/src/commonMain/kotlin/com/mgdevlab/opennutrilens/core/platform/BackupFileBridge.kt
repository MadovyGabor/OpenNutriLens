package com.mgdevlab.opennutrilens.core.platform

/** Result wrapper for headless SAF backup file I/O operations. */
sealed interface BackupIoResult<out T> {
    data class Success<T>(val value: T) : BackupIoResult<T>
    data class Failure(val reason: BackupIoError) : BackupIoResult<Nothing>
}

/** Platform-agnostic error reasons for backup file read/write operations. */
enum class BackupIoError {
    PERMISSION_REVOKED,
    FOLDER_NOT_FOUND,
    FILE_TOO_LARGE,
    READ_FAILED,
    WRITE_FAILED,
    UNSUPPORTED_PLATFORM,
}

/** Platform bridge for portable JSON/ZIP/CSV backup export, import, and SAF folder rotation. */
interface BackupFileBridge {
    fun isSupported(): Boolean

    suspend fun writeBytesToUri(uriString: String, bytes: ByteArray): BackupIoResult<Unit>

    suspend fun readBytesFromUri(
        uriString: String,
        maxBytes: Long = MAX_IMPORT_FILE_BYTES,
    ): BackupIoResult<ByteArray>

    suspend fun writeAutoBackupToFolder(
        treeUriString: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        rotationPrefix: String,
        maxRetainedFiles: Int = AUTO_BACKUP_RETENTION_COUNT,
    ): BackupIoResult<Unit>

    fun hasPersistedFolderAccess(treeUriString: String): Boolean

    fun releaseFolderPermission(treeUriString: String)

    companion object {
        const val MAX_IMPORT_FILE_BYTES: Long = 50L * 1024 * 1024
        const val AUTO_BACKUP_FILE_PREFIX: String = "opennutrilens-auto-backup-"
        const val AUTO_BACKUP_RETENTION_COUNT: Int = 3
    }
}
