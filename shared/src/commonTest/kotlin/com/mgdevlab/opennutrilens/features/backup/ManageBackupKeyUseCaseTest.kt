package com.mgdevlab.opennutrilens.features.backup

import com.mgdevlab.opennutrilens.features.backup.domain.ManageBackupKeyUseCase
import com.mgdevlab.opennutrilens.features.backup.domain.PasswordValidationError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ManageBackupKeyUseCaseTest {

    @Test
    fun ensureGeneratedKeyPersistsAndRegenerateReplaces() {
        val keyStore = FakeSecureKeyStore()
        val useCase = ManageBackupKeyUseCase(keyStore, FakeBackupCryptoBridge())

        val first = useCase.ensureGeneratedKey()
        val second = useCase.ensureGeneratedKey()
        assertEquals(first, second)
        assertTrue(useCase.hasSavedKey())

        val regenerated = useCase.regenerateKey()
        assertNotEquals(first, regenerated)
        assertEquals(regenerated, useCase.getSavedKey())
    }

    @Test
    fun validatesCustomPasswordLengthAndBlankness() {
        val keyStore = FakeSecureKeyStore()
        val useCase = ManageBackupKeyUseCase(keyStore, FakeBackupCryptoBridge())

        assertEquals(PasswordValidationError.BLANK, useCase.validateCustomPassword("   "))
        assertEquals(PasswordValidationError.MIN_LENGTH_8, useCase.validateCustomPassword("short"))
        assertNull(useCase.saveCustomPassword("StrongPass123"))
        assertEquals("StrongPass123", useCase.getSavedKey())
    }
}
