package com.ilyas.studymate.data.local.auth

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.io.IOException
import java.security.GeneralSecurityException

/**
 * Android Keystore-backed token storage using [EncryptedSharedPreferences].
 * Never stores plaintext passwords or falls back to ordinary SharedPreferences.
 */
class KeystoreTokenStorage(
    context: Context
) : TokenStorage {
    private val appContext: Context = context.applicationContext

    @Volatile
    private var cachedPrefs: SharedPreferences? = null

    private fun getOrCreateEncryptedPrefs(): SharedPreferences {
        cachedPrefs?.let { return it }
        return synchronized(this) {
            cachedPrefs?.let { return it }
            val created = try {
                createEncryptedPrefs()
            } catch (e: Exception) {
                if (e is GeneralSecurityException || e is IOException) {
                    // Delete unreadable encrypted prefs (e.g., invalidated Keystore key) and retry once.
                    appContext.deleteSharedPreferences(PREFS_FILE_NAME)
                    createEncryptedPrefs()
                } else {
                    throw e
                }
            }
            cachedPrefs = created
            created
        }
    }

    private fun createEncryptedPrefs(): SharedPreferences {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return EncryptedSharedPreferences.create(
            appContext,
            PREFS_FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    @Synchronized
    override fun saveTokens(tokens: AuthTokens) {
        val prefs = getOrCreateEncryptedPrefs()
        val committed = prefs.edit()
            .putString(KEY_ACCESS_TOKEN, tokens.accessToken)
            .putString(KEY_REFRESH_TOKEN, tokens.refreshToken)
            .commit()
        check(committed) { "Failed to persist encrypted authentication tokens." }
    }

    @Synchronized
    override fun getTokens(): AuthTokens? {
        val prefs = getOrCreateEncryptedPrefs()
        val access = prefs.getString(KEY_ACCESS_TOKEN, null)?.takeIf { it.isNotBlank() }
        val refresh = prefs.getString(KEY_REFRESH_TOKEN, null)?.takeIf { it.isNotBlank() }
        return if (access != null && refresh != null) {
            AuthTokens(accessToken = access, refreshToken = refresh)
        } else {
            null
        }
    }

    @Synchronized
    override fun getAccessToken(): String? =
        getOrCreateEncryptedPrefs().getString(KEY_ACCESS_TOKEN, null)?.takeIf { it.isNotBlank() }

    @Synchronized
    override fun getRefreshToken(): String? =
        getOrCreateEncryptedPrefs().getString(KEY_REFRESH_TOKEN, null)?.takeIf { it.isNotBlank() }

    @Synchronized
    override fun saveActiveUserServerId(serverId: Long) {
        val committed = getOrCreateEncryptedPrefs()
            .edit()
            .putLong(KEY_ACTIVE_USER_SERVER_ID, serverId)
            .commit()
        check(committed) { "Failed to persist active user reference." }
    }

    @Synchronized
    override fun getActiveUserServerId(): Long? {
        val prefs = getOrCreateEncryptedPrefs()
        return if (prefs.contains(KEY_ACTIVE_USER_SERVER_ID)) {
            prefs.getLong(KEY_ACTIVE_USER_SERVER_ID, -1L).takeIf { it > 0L }
        } else {
            null
        }
    }

    @Synchronized
    override fun clearTokens() {
        val committed = getOrCreateEncryptedPrefs()
            .edit()
            .clear()
            .commit()
        check(committed) { "Failed to clear encrypted authentication tokens." }
    }

    companion object {
        const val PREFS_FILE_NAME = "studymate_secure_auth_prefs"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_ACTIVE_USER_SERVER_ID = "active_user_server_id"
    }
}
