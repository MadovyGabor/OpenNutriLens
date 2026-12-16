package com.mgdevlab.opennutrilens.core.platform

import android.content.Context

class AndroidBackupFileBridge(
    @Suppress("unused") private val context: Context,
) : BackupFileBridge {

    override suspend fun exportContent(
        fileName: String,
        mimeType: String,
        content: String,
    ): Result<Unit> = Result.failure(
        UnsupportedOperationException("Backup export launcher is wired in feat/health-sync."),
    )

    override suspend fun importContent(mimeTypes: List<String>): Result<String?> = Result.failure(
        UnsupportedOperationException("Backup import launcher is wired in feat/health-sync."),
    )
}
