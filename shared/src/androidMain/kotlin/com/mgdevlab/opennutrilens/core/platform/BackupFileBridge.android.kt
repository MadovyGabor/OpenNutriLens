package com.mgdevlab.opennutrilens.core.platform

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.FileNotFoundException

class AndroidBackupFileBridge(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : BackupFileBridge {

    override fun isSupported(): Boolean = true

    override suspend fun writeBytesToUri(uriString: String, bytes: ByteArray): BackupIoResult<Unit> =
        withContext(ioDispatcher) {
            try {
                val uri = uriString.toUri()
                val stream = context.contentResolver.openOutputStream(uri, "wt")
                    ?: return@withContext BackupIoResult.Failure(BackupIoError.WRITE_FAILED)
                stream.use { output ->
                    output.write(bytes)
                    output.flush()
                }
                BackupIoResult.Success(Unit)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: SecurityException) {
                BackupIoResult.Failure(BackupIoError.PERMISSION_REVOKED)
            } catch (_: FileNotFoundException) {
                BackupIoResult.Failure(BackupIoError.FOLDER_NOT_FOUND)
            } catch (_: Exception) {
                BackupIoResult.Failure(BackupIoError.WRITE_FAILED)
            }
        }

    override suspend fun readBytesFromUri(
        uriString: String,
        maxBytes: Long,
    ): BackupIoResult<ByteArray> = withContext(ioDispatcher) {
        try {
            val uri = uriString.toUri()
            val stream = context.contentResolver.openInputStream(uri)
                ?: return@withContext BackupIoResult.Failure(BackupIoError.READ_FAILED)
            stream.use { input ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                val out = ByteArrayOutputStream()
                var total = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) {
                        return@withContext BackupIoResult.Failure(BackupIoError.FILE_TOO_LARGE)
                    }
                    out.write(buffer, 0, read)
                }
                BackupIoResult.Success(out.toByteArray())
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: SecurityException) {
            BackupIoResult.Failure(BackupIoError.PERMISSION_REVOKED)
        } catch (_: FileNotFoundException) {
            BackupIoResult.Failure(BackupIoError.FOLDER_NOT_FOUND)
        } catch (_: Exception) {
            BackupIoResult.Failure(BackupIoError.READ_FAILED)
        }
    }

    override suspend fun writeAutoBackupToFolder(
        treeUriString: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        rotationPrefix: String,
        maxRetainedFiles: Int,
    ): BackupIoResult<Unit> = withContext(ioDispatcher) {
        if (!hasPersistedFolderAccess(treeUriString)) {
            return@withContext BackupIoResult.Failure(BackupIoError.PERMISSION_REVOKED)
        }
        try {
            val treeUri = treeUriString.toUri()
            val treeDoc = DocumentFile.fromTreeUri(context, treeUri)
                ?: return@withContext BackupIoResult.Failure(BackupIoError.FOLDER_NOT_FOUND)
            if (!treeDoc.exists()) {
                return@withContext BackupIoResult.Failure(BackupIoError.FOLDER_NOT_FOUND)
            }
            if (!treeDoc.canWrite()) {
                return@withContext BackupIoResult.Failure(BackupIoError.PERMISSION_REVOKED)
            }

            // Write-first, rotate-second so existing backups stay safe if writing fails.
            val newDoc = treeDoc.createFile(mimeType, fileName)
                ?: return@withContext BackupIoResult.Failure(BackupIoError.WRITE_FAILED)
            try {
                val output = context.contentResolver.openOutputStream(newDoc.uri, "wt")
                    ?: throw IllegalStateException("Unable to open output stream for backup file.")
                output.use { stream ->
                    stream.write(bytes)
                    stream.flush()
                }
            } catch (writeError: Exception) {
                runCatching { newDoc.delete() }
                if (writeError is CancellationException) throw writeError
                if (writeError is SecurityException) {
                    return@withContext BackupIoResult.Failure(BackupIoError.PERMISSION_REVOKED)
                }
                return@withContext BackupIoResult.Failure(BackupIoError.WRITE_FAILED)
            }

            // Prune oldest auto-backup files beyond maxRetainedFiles (timestamped names sort chronologically).
            if (maxRetainedFiles > 0) {
                val matching = treeDoc.listFiles()
                    .filter { doc ->
                        val name = doc.name
                        doc.isFile &&
                            name != null &&
                            name.startsWith(rotationPrefix) &&
                            (name.endsWith(".json") || name.endsWith(".zip"))
                    }
                    .sortedByDescending { it.name.orEmpty() }

                matching.drop(maxRetainedFiles).forEach { stale ->
                    runCatching { stale.delete() }
                }
            }

            BackupIoResult.Success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: SecurityException) {
            BackupIoResult.Failure(BackupIoError.PERMISSION_REVOKED)
        } catch (_: FileNotFoundException) {
            BackupIoResult.Failure(BackupIoError.FOLDER_NOT_FOUND)
        } catch (_: Exception) {
            BackupIoResult.Failure(BackupIoError.WRITE_FAILED)
        }
    }

    override fun hasPersistedFolderAccess(treeUriString: String): Boolean {
        val target = treeUriString.toUri()
        return context.contentResolver.persistedUriPermissions.any { permission ->
            permission.uri == target && permission.isReadPermission && permission.isWritePermission
        }
    }

    override fun releaseFolderPermission(treeUriString: String) {
        val target = treeUriString.toUri()
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            context.contentResolver.releasePersistableUriPermission(target, flags)
        }
    }
}
