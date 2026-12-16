package com.mgdevlab.opennutrilens.core.platform

/** Platform bridge for portable JSON/CSV backup export and import. */
interface BackupFileBridge {
    suspend fun exportContent(
        fileName: String,
        mimeType: String,
        content: String,
    ): Result<Unit>

    suspend fun importContent(mimeTypes: List<String>): Result<String?>
}
