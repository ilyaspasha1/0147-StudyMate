package com.ilyas.studymate.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.KeyStoreException
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Abstraction for retrieving and resetting the symmetric key used to protect session secrets.
 */
interface SecretKeyProvider {
    fun getOrCreateKey(): SecretKey
    fun resetKey()
}

/**
 * Pure AES-256-GCM authenticated cipher helper for encrypting small session values (JWTs, IDs).
 * Output format (Base64): [version:1 byte][ivLength:1 byte][iv:12 bytes][ciphertext+tag].
 */
object AesGcmTokenCipher {
    const val TRANSFORMATION = "AES/GCM/NoPadding"
    const val GCM_TAG_BITS = 128
    const val IV_LENGTH_BYTES = 12
    const val FORMAT_VERSION: Byte = 1

    private const val HEADER_BYTES = 2
    private const val GCM_TAG_BYTES = GCM_TAG_BITS / 8

    fun encrypt(plaintext: String, secretKey: SecretKey): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        // Let the provider (including AndroidKeyStore) generate a unique random IV.
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        require(iv != null && iv.size == IV_LENGTH_BYTES) {
            "Unexpected GCM IV length: ${iv?.size ?: 0}"
        }
        val ciphertext = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
        val packed = ByteArray(HEADER_BYTES + iv.size + ciphertext.size)
        packed[0] = FORMAT_VERSION
        packed[1] = iv.size.toByte()
        System.arraycopy(iv, 0, packed, HEADER_BYTES, iv.size)
        System.arraycopy(ciphertext, 0, packed, HEADER_BYTES + iv.size, ciphertext.size)
        return Base64.getEncoder().encodeToString(packed)
    }

    fun decrypt(encodedPayload: String, secretKey: SecretKey): String {
        val packed = Base64.getDecoder().decode(encodedPayload)
        require(packed.size >= HEADER_BYTES + IV_LENGTH_BYTES + GCM_TAG_BYTES) {
            "Encrypted payload is truncated."
        }
        require(packed[0] == FORMAT_VERSION) {
            "Unsupported encrypted payload version: ${packed[0]}"
        }
        val ivLength = packed[1].toInt() and 0xFF
        require(ivLength == IV_LENGTH_BYTES) {
            "Unsupported GCM IV length: $ivLength"
        }
        val iv = packed.copyOfRange(HEADER_BYTES, HEADER_BYTES + IV_LENGTH_BYTES)
        val ciphertext = packed.copyOfRange(HEADER_BYTES + IV_LENGTH_BYTES, packed.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8)
    }
}

/**
 * Hardware/OS-backed Android Keystore secret key provider using AES-256-GCM.
 */
class AndroidKeystoreSecretKeyProvider(
    private val keyAlias: String = DEFAULT_KEY_ALIAS,
) : SecretKeyProvider {
    override fun getOrCreateKey(): SecretKey {
        val keyStore = loadKeyStore()
        val existingKey = keyStore.getKey(keyAlias, null) as? SecretKey
        if (existingKey != null) {
            return existingKey
        }
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    override fun resetKey() {
        try {
            val keyStore = loadKeyStore()
            if (keyStore.containsAlias(keyAlias)) {
                keyStore.deleteEntry(keyAlias)
            }
        } catch (_: KeyStoreException) {
            // Treat missing or already-removed entries as reset.
        }
    }

    private fun loadKeyStore(): KeyStore =
        KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val DEFAULT_KEY_ALIAS = "studymate_auth_token_aes256_gcm_v1"
    }
}
