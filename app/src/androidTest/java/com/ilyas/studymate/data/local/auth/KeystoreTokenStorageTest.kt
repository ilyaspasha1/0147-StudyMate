package com.ilyas.studymate.data.local.auth

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ilyas.studymate.core.security.AndroidKeystoreSecretKeyProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KeystoreTokenStorageTest {
    private val testKeyAlias = "studymate_test_auth_token_key_v1"
    private lateinit var context: Context
    private lateinit var keyProvider: AndroidKeystoreSecretKeyProvider
    private lateinit var storage: KeystoreTokenStorage

    @Before
    fun setUp() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        context.getSharedPreferences(KeystoreTokenStorage.PREFS_FILE_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        keyProvider = AndroidKeystoreSecretKeyProvider(keyAlias = testKeyAlias)
        keyProvider.resetKey()
        storage = KeystoreTokenStorage(context = context, keyProvider = keyProvider)
    }

    @After
    fun tearDown() {
        context.getSharedPreferences(KeystoreTokenStorage.PREFS_FILE_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        keyProvider.resetKey()
    }

    @Test
    fun encryptsTokensAndActiveUserIdWithoutStoringPlaintext() {
        val tokens = AuthTokens(
            accessToken = "access.jwt.sample-value",
            refreshToken = "refresh.jwt.sample-value",
        )
        storage.saveTokens(tokens)
        storage.saveActiveUserServerId(12345L)

        assertEquals(tokens, storage.getTokens())
        assertEquals(tokens.accessToken, storage.getAccessToken())
        assertEquals(tokens.refreshToken, storage.getRefreshToken())
        assertEquals(12345L, storage.getActiveUserServerId())

        val rawPrefs = context.getSharedPreferences(
            KeystoreTokenStorage.PREFS_FILE_NAME,
            Context.MODE_PRIVATE,
        ).all
        assertTrue(rawPrefs.isNotEmpty())
        rawPrefs.values.forEach { rawValue ->
            val serialized = rawValue.toString()
            assertFalse(serialized.contains(tokens.accessToken))
            assertFalse(serialized.contains(tokens.refreshToken))
            assertFalse(serialized.contains("12345"))
        }
    }

    @Test
    fun selfHealsCorruptedCiphertextAndSupportsSubsequentWrites() {
        context.getSharedPreferences(KeystoreTokenStorage.PREFS_FILE_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("access_token", "not-valid-encrypted-data!!!")
            .putString("refresh_token", "also-corrupted!!!")
            .commit()

        assertNull(storage.getTokens())

        val fresh = AuthTokens(
            accessToken = "fresh.access.token",
            refreshToken = "fresh.refresh.token",
        )
        storage.saveTokens(fresh)
        assertEquals(fresh, storage.getTokens())
    }

    @Test
    fun clearTokensRemovesStoredSessionValues() {
        storage.saveTokens(AuthTokens("acc.1", "ref.1"))
        storage.saveActiveUserServerId(77L)
        assertNotNull(storage.getTokens())

        storage.clearTokens()

        assertNull(storage.getTokens())
        assertNull(storage.getAccessToken())
        assertNull(storage.getRefreshToken())
        assertNull(storage.getActiveUserServerId())
    }
}
