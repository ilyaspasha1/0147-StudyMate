package com.ilyas.studymate.data.local.auth

import android.content.Context
import android.content.SharedPreferences
import com.ilyas.studymate.core.security.AesGcmTokenCipher
import com.ilyas.studymate.core.security.AndroidKeystoreSecretKeyProvider
import com.ilyas.studymate.core.security.SecretKeyProvider
import java.security.GeneralSecurityException

/**
 * Android Keystore-backed token storage using AES-256-GCM ciphertexts persisted in private
 * SharedPreferences (excluded from backup and device transfer).
 * Never stores plaintext tokens or falls back to unencrypted storage.
 */
class KeystoreTokenStorage(
    context: Context,
    private val keyProvider: SecretKeyProvider = AndroidKeystoreSecretKeyProvider(),
) : TokenStorage {
    private val appContext: Context = context.applicationContext

    private fun getPrefs(): SharedPreferences =
        appContext.getSharedPreferences(PREFS_FILE_NAME, Context.MODE_PRIVATE)

    @Synchronized
    override fun saveTokens(tokens: AuthTokens) {
        val prefs = getPrefs()
        val (encryptedAccess, encryptedRefresh) = encryptWithRecovery(prefs) { key ->
            AesGcmTokenCipher.encrypt(tokens.accessToken, key) to
                AesGcmTokenCipher.encrypt(tokens.refreshToken, key)
        }
        val committed = prefs.edit()
            .putString(KEY_ACCESS_TOKEN, encryptedAccess)
            .putString(KEY_REFRESH_TOKEN, encryptedRefresh)
            .commit()
        check(committed) { "Failed to persist encrypted authentication tokens." }
    }

    @Synchronized
    override fun getTokens(): AuthTokens? {
        val access = readDecrypted(KEY_ACCESS_TOKEN)?.takeIf { it.isNotBlank() } ?: return null
        val refresh = readDecrypted(KEY_REFRESH_TOKEN)?.takeIf { it.isNotBlank() } ?: return null
        return AuthTokens(accessToken = access, refreshToken = refresh)
    }

    @Synchronized
    override fun getAccessToken(): String? =
        readDecrypted(KEY_ACCESS_TOKEN)?.takeIf { it.isNotBlank() }

    @Synchronized
    override fun getRefreshToken(): String? =
        readDecrypted(KEY_REFRESH_TOKEN)?.takeIf { it.isNotBlank() }

    @Synchronized
    override fun saveActiveUserServerId(serverId: Long) {
        val prefs = getPrefs()
        val encryptedId = encryptWithRecovery(prefs) { key ->
            AesGcmTokenCipher.encrypt(serverId.toString(), key)
        }
        val committed = prefs.edit()
            .putString(KEY_ACTIVE_USER_SERVER_ID, encryptedId)
            .commit()
        check(committed) { "Failed to persist active user reference." }
    }

    @Synchronized
    override fun getActiveUserServerId(): Long? =
        readDecrypted(KEY_ACTIVE_USER_SERVER_ID)?.toLongOrNull()?.takeIf { it > 0L }

    @Synchronized
    override fun clearTokens() {
        val committed = getPrefs()
            .edit()
            .clear()
            .commit()
        check(committed) { "Failed to clear encrypted authentication tokens." }
    }

    private fun <T> encryptWithRecovery(
        prefs: SharedPreferences,
        block: (javax.crypto.SecretKey) -> T,
    ): T = try {
        block(keyProvider.getOrCreateKey())
    } catch (_: GeneralSecurityException) {
        // Invalidated Keystore key: clear unreadable prefs, rotate the key once, and retry.
        prefs.edit().clear().commit()
        keyProvider.resetKey()
        block(keyProvider.getOrCreateKey())
    }

    private fun readDecrypted(key: String): String? {
        val prefs = getPrefs()
        val encoded = prefs.getString(key, null)?.takeIf { it.isNotBlank() } ?: return null
        return try {
            AesGcmTokenCipher.decrypt(encoded, keyProvider.getOrCreateKey())
        } catch (e: Exception) {
            if ((e is GeneralSecurityException) || (e is IllegalArgumentException)) {
                prefs.edit().clear().commit()
                keyProvider.resetKey()
                null
            } else {
                throw e
            }
        }
    }

    companion object {
        const val PREFS_FILE_NAME = "studymate_secure_auth_prefs"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_ACTIVE_USER_SERVER_ID = "active_user_server_id"
    }
}
