package com.mgdevlab.opennutrilens.features.backup.domain

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/** Builds a UTF-8 BOM RFC 4180 CSV export artifact containing meals, ingredients, and hydration logs. */
class ExportCsvUseCase(
    private val backupRepository: BackupRepository,
    private val csvFormatter: BackupCsvFormatter,
    private val appVersionProvider: () -> String,
    private val clock: () -> Instant = { Clock.System.now() },
    private val timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
) {
    suspend operator fun invoke(): BackupExportArtifact {
        val now = clock()
        val timeZone = timeZoneProvider()
        val payload = backupRepository.readSnapshot(
            appVersion = appVersionProvider(),
            exportedAtEpochMs = now.toEpochMilliseconds(),
        )
        val bytes = csvFormatter.formatToBytes(payload, timeZone)
        val dt = now.toLocalDateTime(timeZone)
        val dateStamp = "${dt.year.toString().padStart(4, '0')}-" +
            "${(dt.month.ordinal + 1).toString().padStart(2, '0')}-" +
            dt.day.toString().padStart(2, '0')

        return BackupExportArtifact(
            fileName = "opennutrilens-export-$dateStamp.csv",
            mimeType = "text/csv",
            bytes = bytes,
            isEncrypted = false,
        )
    }
}
