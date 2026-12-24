package com.mgdevlab.opennutrilens.features.backup.domain

import com.mgdevlab.opennutrilens.core.platform.BackupCryptoBridge
import com.mgdevlab.opennutrilens.core.platform.BackupCryptoError
import com.mgdevlab.opennutrilens.core.platform.BackupCryptoResult
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

sealed interface ExportBackupResult {
    data class Success(val artifact: BackupExportArtifact) : ExportBackupResult
    data class Failure(val error: BackupCryptoError) : ExportBackupResult
}

/** Builds a plain JSON or AES-256 encrypted ZIP backup artifact from the current database snapshot. */
class ExportBackupUseCase(
    private val backupRepository: BackupRepository,
    private val serializer: BackupSerializer,
    private val cryptoBridge: BackupCryptoBridge,
    private val appVersionProvider: () -> String,
    private val clock: () -> Instant = { Clock.System.now() },
    private val timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
) {
    suspend operator fun invoke(
        encrypted: Boolean,
        password: String? = null,
        filePrefix: String = MANUAL_FILE_PREFIX,
        includeTimeInFileName: Boolean = false,
    ): ExportBackupResult {
        val now = clock()
        val nowEpochMs = now.toEpochMilliseconds()
        val payload = backupRepository.readSnapshot(
            appVersion = appVersionProvider(),
            exportedAtEpochMs = nowEpochMs,
        )
        val jsonContent = serializer.encode(payload)
        val dateStamp = formatStamp(now, timeZoneProvider(), includeTimeInFileName)

        return if (encrypted) {
            if (password.isNullOrBlank()) {
                return ExportBackupResult.Failure(BackupCryptoError.EncryptionFailed)
            }
            when (val zipResult = cryptoBridge.createEncryptedZip(jsonContent, password)) {
                is BackupCryptoResult.Success -> ExportBackupResult.Success(
                    BackupExportArtifact(
                        fileName = "$filePrefix$dateStamp.zip",
                        mimeType = MIME_ZIP,
                        bytes = zipResult.value,
                        isEncrypted = true,
                    ),
                )
                is BackupCryptoResult.Failure -> ExportBackupResult.Failure(zipResult.error)
            }
        } else {
            ExportBackupResult.Success(
                BackupExportArtifact(
                    fileName = "$filePrefix$dateStamp.json",
                    mimeType = MIME_JSON,
                    bytes = jsonContent.encodeToByteArray(),
                    isEncrypted = false,
                ),
            )
        }
    }

    private fun formatStamp(instant: Instant, timeZone: TimeZone, includeTime: Boolean): String {
        val dt = instant.toLocalDateTime(timeZone)
        val date = "${dt.year.toString().padStart(4, '0')}-" +
            "${(dt.month.ordinal + 1).toString().padStart(2, '0')}-" +
            dt.day.toString().padStart(2, '0')
        if (!includeTime) return date
        val time = "${dt.hour.toString().padStart(2, '0')}" +
            "${dt.minute.toString().padStart(2, '0')}" +
            dt.second.toString().padStart(2, '0')
        return "${date}_$time"
    }

    companion object {
        const val MANUAL_FILE_PREFIX = "opennutrilens-backup-"
        const val MIME_JSON = "application/json"
        const val MIME_ZIP = "application/zip"
    }
}
