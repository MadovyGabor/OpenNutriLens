package com.mgdevlab.opennutrilens.core.platform

import android.Manifest
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import java.io.File

actual fun createPlainTextClipEntry(label: String, text: String): ClipEntry? =
    ClipEntry(ClipData.newPlainText(label, text))

private class CreateTypedDocumentContract : ActivityResultContract<Pair<String, String>, Uri?>() {
    override fun createIntent(context: Context, input: Pair<String, String>): Intent {
        val (fileName, mimeType) = input
        return Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = mimeType
            putExtra(Intent.EXTRA_TITLE, fileName)
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
        if (resultCode == android.app.Activity.RESULT_OK) intent?.data else null
}

@Composable
actual fun rememberBackupDocumentLauncher(
    onCreateDocumentResult: (uriString: String?) -> Unit,
    onOpenDocumentResult: (uriString: String?) -> Unit,
    onFolderSelected: (uriString: String?, displayName: String?) -> Unit,
): BackupDocumentLauncher {
    val context = LocalContext.current
    val currentOnCreate = rememberUpdatedState(onCreateDocumentResult)
    val currentOnOpen = rememberUpdatedState(onOpenDocumentResult)
    val currentOnFolder = rememberUpdatedState(onFolderSelected)

    val createLauncher = rememberLauncherForActivityResult(
        contract = CreateTypedDocumentContract(),
    ) { uri ->
        currentOnCreate.value(uri?.toString())
    }

    val openLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        currentOnOpen.value(uri?.toString())
    }

    val folderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri == null) {
            currentOnFolder.value(null, null)
            return@rememberLauncherForActivityResult
        }
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, flags)
        }
        val displayName = runCatching {
            DocumentFile.fromTreeUri(context, uri)?.name
        }.getOrNull() ?: uri.lastPathSegment
        currentOnFolder.value(uri.toString(), displayName)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        // Permission is strictly optional; auto-backup works either way.
    }

    return remember(context, createLauncher, openLauncher, folderLauncher, notificationPermissionLauncher) {
        object : BackupDocumentLauncher {
            override val isSupported: Boolean = true

            override fun launchCreateDocument(fileName: String, mimeType: String) {
                createLauncher.launch(fileName to mimeType)
            }

            override fun launchOpenDocument() {
                openLauncher.launch(
                    arrayOf(
                        "application/json",
                        "application/zip",
                        "application/x-zip-compressed",
                        "application/octet-stream",
                        "*/*",
                    ),
                )
            }

            override fun launchSelectFolder() {
                folderLauncher.launch(null)
            }

            override fun shareBytes(fileName: String, mimeType: String, bytes: ByteArray): Boolean {
                return try {
                    val shareDir = File(context.cacheDir, "backup_share").apply { mkdirs() }
                    shareDir.listFiles()?.forEach { old -> runCatching { old.delete() } }
                    val shareFile = File(shareDir, fileName)
                    shareFile.writeBytes(bytes)
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        shareFile,
                    )
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = mimeType
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(shareIntent, fileName).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(chooser)
                    true
                } catch (_: Exception) {
                    false
                }
            }

            override fun requestNotificationPermissionIfNeeded() {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }
        }
    }
}
