package com.mgdevlab.opennutrilens.core.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ClipEntry

/** Platform helper to create a plain-text [ClipEntry] for clipboard copy in `commonMain`. */
expect fun createPlainTextClipEntry(label: String, text: String): ClipEntry?

/** Compose-scoped launcher for SAF document create/open/tree pickers, Sharesheet, and notification opt-in. */
interface BackupDocumentLauncher {
    val isSupported: Boolean
    fun launchCreateDocument(fileName: String, mimeType: String)
    fun launchOpenDocument()
    fun launchSelectFolder()
    fun shareBytes(fileName: String, mimeType: String, bytes: ByteArray): Boolean
    fun requestNotificationPermissionIfNeeded()
}

@Composable
expect fun rememberBackupDocumentLauncher(
    onCreateDocumentResult: (uriString: String?) -> Unit,
    onOpenDocumentResult: (uriString: String?) -> Unit,
    onFolderSelected: (uriString: String?, displayName: String?) -> Unit,
): BackupDocumentLauncher
