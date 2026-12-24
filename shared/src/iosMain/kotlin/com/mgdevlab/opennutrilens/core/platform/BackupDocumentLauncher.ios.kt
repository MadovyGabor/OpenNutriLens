package com.mgdevlab.opennutrilens.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ClipEntry

actual fun createPlainTextClipEntry(label: String, text: String): ClipEntry? = null

@Composable
actual fun rememberBackupDocumentLauncher(
    onCreateDocumentResult: (uriString: String?) -> Unit,
    onOpenDocumentResult: (uriString: String?) -> Unit,
    onFolderSelected: (uriString: String?, displayName: String?) -> Unit,
): BackupDocumentLauncher = remember {
    object : BackupDocumentLauncher {
        override val isSupported: Boolean = false
        override fun launchCreateDocument(fileName: String, mimeType: String) = Unit
        override fun launchOpenDocument() = Unit
        override fun launchSelectFolder() = Unit
        override fun shareBytes(fileName: String, mimeType: String, bytes: ByteArray): Boolean = false
        override fun requestNotificationPermissionIfNeeded() = Unit
    }
}
