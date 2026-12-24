package com.mgdevlab.opennutrilens

import com.mgdevlab.opennutrilens.core.platform.AndroidBackupCryptoBridge
import com.mgdevlab.opennutrilens.core.platform.BackupArchiveKind
import com.mgdevlab.opennutrilens.core.platform.BackupCryptoError
import com.mgdevlab.opennutrilens.core.platform.BackupCryptoResult
import kotlinx.coroutines.test.runTest
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class BackupCryptoHostTest {

    private fun createBridge(): Pair<AndroidBackupCryptoBridge, File> {
        val dir = Files.createTempDirectory("onl-crypto-test").toFile()
        return AndroidBackupCryptoBridge(dir) to dir
    }

    @Test
    fun recoveryKeyFormatMatchesSpecificationWithNoAmbiguousChars() {
        val (bridge, dir) = createBridge()
        try {
            val regex = Regex("^ONL-[A-HJ-NP-Z2-9]{4}(-[A-HJ-NP-Z2-9]{4}){4}$")
            val keys = (1..200).map { bridge.generateRecoveryKey() }
            keys.forEach { key ->
                assertTrue(regex.matches(key), "Invalid recovery key format: $key")
            }
            assertEquals(200, keys.toSet().size)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun aes256ZipRoundTripAndWrongPasswordHandling() = runTest {
        val (bridge, dir) = createBridge()
        try {
            val json = """{"schemaVersion":1,"meal":"Csirkemell paprikás & Bryndzové halušky"}"""
            val encrypted = bridge.createEncryptedZip(json, "StrongPass123!")
            assertIs<BackupCryptoResult.Success<ByteArray>>(encrypted)

            assertEquals(BackupArchiveKind.ZIP_ENCRYPTED, bridge.inspectBytes(encrypted.value))

            val ok = bridge.extractBackupJsonFromZip(encrypted.value, "StrongPass123!")
            assertIs<BackupCryptoResult.Success<String>>(ok)
            assertEquals(json, ok.value)

            val wrong = bridge.extractBackupJsonFromZip(encrypted.value, "WrongPassword")
            assertIs<BackupCryptoResult.Failure>(wrong)
            assertEquals(BackupCryptoError.WrongPassword, wrong.error)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun detectsPlainJsonWithBomPlainZipAndRejectsInvalidBytes() = runTest {
        val (bridge, dir) = createBridge()
        try {
            val bomJson = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) +
                """{"schemaVersion":1}""".toByteArray(Charsets.UTF_8)
            assertEquals(BackupArchiveKind.PLAIN_JSON, bridge.inspectBytes(bomJson))
            assertEquals(BackupArchiveKind.INVALID, bridge.inspectBytes("garbage".toByteArray()))

            val plainZipFile = File(dir, "plain.zip")
            ZipFile(plainZipFile).use { zip ->
                zip.addStream(
                    ByteArrayInputStream("""{"schemaVersion":1}""".toByteArray(Charsets.UTF_8)),
                    ZipParameters().apply { fileNameInZip = "backup.json" },
                )
            }
            val plainZipBytes = plainZipFile.readBytes()
            assertEquals(BackupArchiveKind.ZIP_PLAIN, bridge.inspectBytes(plainZipBytes))
            val extracted = bridge.extractBackupJsonFromZip(plainZipBytes, password = null)
            assertIs<BackupCryptoResult.Success<String>>(extracted)
            assertEquals("""{"schemaVersion":1}""", extracted.value)
        } finally {
            dir.deleteRecursively()
        }
    }
}
