package com.mgdevlab.opennutrilens.core.platform

class IosBackupFileBridge : BackupFileBridge {
    override fun isSupported(): Boolean = false

    override suspend fun writeBytesToUri(uriString: String, bytes: ByteArray): BackupIoResult<Unit> =
        BackupIoResult.Failure(BackupIoError.UNSUPPORTED_PLATFORM)

    override suspend fun readBytesFromUri(
        uriString: String,
        maxBytes: Long,
    ): BackupIoResult<ByteArray> =
        BackupIoResult.Failure(BackupIoError.UNSUPPORTED_PLATFORM)

    override suspend fun writeAutoBackupToFolder(
        treeUriString: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        rotationPrefix: String,
        maxRetainedFiles: Int,
    ): BackupIoResult<Unit> =
        BackupIoResult.Failure(BackupIoError.UNSUPPORTED_PLATFORM)

    override fun hasPersistedFolderAccess(treeUriString: String): Boolean = false

    override fun releaseFolderPermission(treeUriString: String) = Unit
}
