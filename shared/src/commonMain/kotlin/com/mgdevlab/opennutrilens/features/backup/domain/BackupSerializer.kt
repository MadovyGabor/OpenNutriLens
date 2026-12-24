package com.mgdevlab.opennutrilens.features.backup.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

sealed interface BackupDecodeResult {
    data class Success(val payload: BackupPayloadV1) : BackupDecodeResult
    data class Failure(val error: BackupImportError) : BackupDecodeResult
}

/** Deterministic JSON serializer/deserializer with strict `schemaVersion` validation. */
class BackupSerializer(
    private val json: Json = defaultJson,
) {
    fun encode(payload: BackupPayloadV1): String = json.encodeToString(payload)

    fun decode(rawJson: String): BackupDecodeResult {
        val cleaned = rawJson.removePrefix(UTF8_BOM_STRING).trim()
        if (cleaned.isEmpty() || !cleaned.startsWith("{")) {
            return BackupDecodeResult.Failure(BackupImportError.InvalidFormat)
        }
        val payload = try {
            json.decodeFromString<BackupPayloadV1>(cleaned)
        } catch (_: Exception) {
            return BackupDecodeResult.Failure(BackupImportError.InvalidFormat)
        }
        if (payload.schemaVersion < 1) {
            return BackupDecodeResult.Failure(BackupImportError.InvalidFormat)
        }
        if (payload.schemaVersion > BACKUP_CURRENT_SCHEMA_VERSION) {
            return BackupDecodeResult.Failure(
                BackupImportError.UnsupportedSchemaVersion(payload.schemaVersion),
            )
        }
        return BackupDecodeResult.Success(payload)
    }

    companion object {
        private const val UTF8_BOM_STRING = "\uFEFF"

        val defaultJson: Json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            prettyPrint = true
        }
    }
}
