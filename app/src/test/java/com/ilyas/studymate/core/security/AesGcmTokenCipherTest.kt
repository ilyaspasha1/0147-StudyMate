package com.ilyas.studymate.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.security.GeneralSecurityException
import java.util.Base64
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class AesGcmTokenCipherTest {
    private fun generateTestKey(): SecretKey =
        KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()

    @Test
    fun encryptsAndDecryptsJwtTokenLosslessly() {
        val key = generateTestKey()
        val jwt = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiI0MiIsInJvbGUiOiJTVFVERU5UIn0.signature"
        val encrypted = AesGcmTokenCipher.encrypt(jwt, key)
        assertFalse(encrypted.contains(jwt))
        assertEquals(jwt, AesGcmTokenCipher.decrypt(encrypted, key))
    }

    @Test
    fun producesDistinctCiphertextsForIdenticalPlaintext() {
        val key = generateTestKey()
        val value = "same-refresh-token-value"
        val first = AesGcmTokenCipher.encrypt(value, key)
        val second = AesGcmTokenCipher.encrypt(value, key)
        assertNotEquals(first, second)
        assertEquals(value, AesGcmTokenCipher.decrypt(first, key))
        assertEquals(value, AesGcmTokenCipher.decrypt(second, key))
    }

    @Test(expected = GeneralSecurityException::class)
    fun failsAuthenticationWhenCiphertextIsTampered() {
        val key = generateTestKey()
        val encrypted = AesGcmTokenCipher.encrypt("secret-token", key)
        val bytes = Base64.getDecoder().decode(encrypted)
        bytes[bytes.lastIndex] = (bytes[bytes.lastIndex].toInt() xor 0xFF).toByte()
        val tampered = Base64.getEncoder().encodeToString(bytes)
        AesGcmTokenCipher.decrypt(tampered, key)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnsupportedFormatVersion() {
        val key = generateTestKey()
        val encrypted = AesGcmTokenCipher.encrypt("secret-token", key)
        val bytes = Base64.getDecoder().decode(encrypted)
        bytes[0] = 99
        val invalidVersion = Base64.getEncoder().encodeToString(bytes)
        AesGcmTokenCipher.decrypt(invalidVersion, key)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsTruncatedPayload() {
        val key = generateTestKey()
        val shortPayload = Base64.getEncoder().encodeToString(byteArrayOf(1, 12, 0, 1))
        AesGcmTokenCipher.decrypt(shortPayload, key)
    }
}
