package com.mgdevlab.opennutrilens.core.platform

class IosBackupFileBridge : BackupFileBridge {
    override suspend fun exportContent(
        fileName: String,
        mimeType: String,
        content: String,
    ): Result<Unit> = Result.failure(
        UnsupportedOperationException("iOS backup export is planned for v2.0."),
    )

    override suspend fun importContent(mimeTypes: List<String>): Result<String?> = Result.failure(
        UnsupportedOperationException("iOS backup import is planned for v2.0."),
    )
}
