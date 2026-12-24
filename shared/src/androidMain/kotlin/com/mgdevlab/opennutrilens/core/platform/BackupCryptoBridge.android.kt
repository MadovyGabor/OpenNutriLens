package com.mgdevlab.opennutrilens.core.platform

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.exception.ZipException
import net.lingala.zip4j.model.FileHeader
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.AesKeyStrength
import net.lingala.zip4j.model.enums.AesVersion
import net.lingala.zip4j.model.enums.CompressionMethod
import net.lingala.zip4j.model.enums.EncryptionMethod
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.SecureRandom
import java.util.UUID

/**
 * Android/JVM implementation of [BackupCryptoBridge] using [SecureRandom] and `zip4j`
 * for standard WinZip AE-2 (AES-256) encrypted ZIP archives.
 */
class AndroidBackupCryptoBridge(
    private val cacheDir: File,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : BackupCryptoBridge {

    private val secureRandom = SecureRandom()

    override fun generateRecoveryKey(): String {
        val chars = CharArray(KEY_CHAR_COUNT) {
            KEY_ALPHABET[secureRandom.nextInt(KEY_ALPHABET.length)]
        }
        return buildString(KEY_CHAR_COUNT + 9) {
            append(KEY_PREFIX)
            chars.forEachIndexed { index, ch ->
                if (index > 0 && index % 4 == 0) append('-')
                append(ch)
            }
        }
    }

    override suspend fun inspectBytes(bytes: ByteArray): BackupArchiveKind = withContext(ioDispatcher) {
        if (bytes.isEmpty()) return@withContext BackupArchiveKind.INVALID
        if (hasZipMagic(bytes)) {
            return@withContext withTempFile("inspect", ".zip", bytes) { tempZip ->
                try {
                    val zip = ZipFile(tempZip)
                    val entry = findBackupJsonHeader(zip.fileHeaders)
                        ?: return@withTempFile BackupArchiveKind.INVALID
                    if (entry.isEncrypted) BackupArchiveKind.ZIP_ENCRYPTED else BackupArchiveKind.ZIP_PLAIN
                } catch (_: Exception) {
                    BackupArchiveKind.INVALID
                }
            }
        }
        if (looksLikeJsonObject(bytes)) {
            BackupArchiveKind.PLAIN_JSON
        } else {
            BackupArchiveKind.INVALID
        }
    }

    override suspend fun createEncryptedZip(
        jsonContent: String,
        password: String,
    ): BackupCryptoResult<ByteArray> = withContext(ioDispatcher) {
        if (password.isBlank()) {
            return@withContext BackupCryptoResult.Failure(BackupCryptoError.EncryptionFailed)
        }
        val tmpDir = File(cacheDir, TMP_SUBDIR).apply { mkdirs() }
        val tempZip = File(tmpDir, "enc-${UUID.randomUUID()}.zip")
        try {
            val zipParameters = ZipParameters().apply {
                fileNameInZip = BackupCryptoBridge.BACKUP_JSON_ENTRY_NAME
                compressionMethod = CompressionMethod.DEFLATE
                isEncryptFiles = true
                encryptionMethod = EncryptionMethod.AES
                aesKeyStrength = AesKeyStrength.KEY_STRENGTH_256
                aesVersion = AesVersion.TWO
            }
            val jsonBytes = jsonContent.toByteArray(Charsets.UTF_8)
            ZipFile(tempZip, password.toCharArray()).use { zip ->
                ByteArrayInputStream(jsonBytes).use { input ->
                    zip.addStream(input, zipParameters)
                }
            }
            BackupCryptoResult.Success(tempZip.readBytes())
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            BackupCryptoResult.Failure(BackupCryptoError.EncryptionFailed)
        } finally {
            runCatching { tempZip.delete() }
        }
    }

    override suspend fun extractBackupJsonFromZip(
        zipBytes: ByteArray,
        password: String?,
    ): BackupCryptoResult<String> = withContext(ioDispatcher) {
        if (!hasZipMagic(zipBytes)) {
            return@withContext BackupCryptoResult.Failure(BackupCryptoError.CorruptedArchive)
        }
        withTempFile("extract", ".zip", zipBytes) { tempZip ->
            try {
                val zip = if (password != null) {
                    ZipFile(tempZip, password.toCharArray())
                } else {
                    ZipFile(tempZip)
                }
                zip.use { openZip ->
                    val header = findBackupJsonHeader(openZip.fileHeaders)
                        ?: return@withTempFile BackupCryptoResult.Failure(
                            BackupCryptoError.MissingBackupEntry,
                        )
                    if (isUnsafeEntryName(header.fileName)) {
                        return@withTempFile BackupCryptoResult.Failure(
                            BackupCryptoError.CorruptedArchive,
                        )
                    }
                    if (header.uncompressedSize > BackupCryptoBridge.MAX_UNCOMPRESSED_JSON_BYTES) {
                        return@withTempFile BackupCryptoResult.Failure(
                            BackupCryptoError.FileTooLarge,
                        )
                    }
                    if (header.isEncrypted && password.isNullOrEmpty()) {
                        return@withTempFile BackupCryptoResult.Failure(
                            BackupCryptoError.WrongPassword,
                        )
                    }
                    openZip.getInputStream(header).use { input ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        val out = ByteArrayOutputStream()
                        var total = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            total += read
                            if (total > BackupCryptoBridge.MAX_UNCOMPRESSED_JSON_BYTES) {
                                return@withTempFile BackupCryptoResult.Failure(
                                    BackupCryptoError.FileTooLarge,
                                )
                            }
                            out.write(buffer, 0, read)
                        }
                        BackupCryptoResult.Success(out.toByteArray().toString(Charsets.UTF_8))
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (zipException: ZipException) {
                val msg = zipException.message.orEmpty()
                if (
                    zipException.type == ZipException.Type.WRONG_PASSWORD ||
                    msg.contains("wrong password", ignoreCase = true) ||
                    msg.contains("mac", ignoreCase = true)
                ) {
                    BackupCryptoResult.Failure(BackupCryptoError.WrongPassword)
                } else {
                    BackupCryptoResult.Failure(BackupCryptoError.CorruptedArchive)
                }
            } catch (_: Exception) {
                BackupCryptoResult.Failure(BackupCryptoError.CorruptedArchive)
            }
        }
    }

    private fun findBackupJsonHeader(headers: List<FileHeader>): FileHeader? {
        val exact = headers.firstOrNull { header ->
            !header.isDirectory && header.fileName == BackupCryptoBridge.BACKUP_JSON_ENTRY_NAME
        }
        if (exact != null) return exact

        val rootJsonEntries = headers.filter { header ->
            !header.isDirectory &&
                !isUnsafeEntryName(header.fileName) &&
                header.fileName.endsWith(".json", ignoreCase = true)
        }
        return rootJsonEntries.singleOrNull()
    }

    private fun isUnsafeEntryName(name: String): Boolean =
        name.contains("..") || name.contains('/') || name.contains('\\')

    private fun hasZipMagic(bytes: ByteArray): Boolean =
        bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() &&
            bytes[1] == 0x4B.toByte() &&
            bytes[2] == 0x03.toByte() &&
            bytes[3] == 0x04.toByte()

    private fun looksLikeJsonObject(bytes: ByteArray): Boolean {
        var index = 0
        if (
            bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() &&
            bytes[1] == 0xBB.toByte() &&
            bytes[2] == 0xBF.toByte()
        ) {
            index = 3
        }
        while (index < bytes.size) {
            val b = bytes[index].toInt() and 0xFF
            if (b == ' '.code || b == '\t'.code || b == '\r'.code || b == '\n'.code) {
                index++
                continue
            }
            return b == '{'.code
        }
        return false
    }

    private inline fun <T> withTempFile(
        prefix: String,
        suffix: String,
        bytes: ByteArray,
        block: (File) -> T,
    ): T {
        val tmpDir = File(cacheDir, TMP_SUBDIR).apply { mkdirs() }
        val file = File(tmpDir, "$prefix-${UUID.randomUUID()}$suffix")
        return try {
            file.writeBytes(bytes)
            block(file)
        } finally {
            runCatching { file.delete() }
        }
    }

    private companion object {
        const val TMP_SUBDIR = "backup_tmp"
        const val KEY_PREFIX = "ONL-"
        const val KEY_CHAR_COUNT = 20
        // 32 characters (excludes 0, O, 1, I, L) = 5 bits/char = 100 bits of entropy.
        const val KEY_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    }
}
