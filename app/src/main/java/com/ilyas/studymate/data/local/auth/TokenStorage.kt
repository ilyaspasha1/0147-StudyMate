package com.ilyas.studymate.data.local.auth

/**
 * Holds the active JWT access and refresh token pair.
 * Overrides [toString] so tokens are never accidentally exposed in logs or crash dumps.
 */
data class AuthTokens(
    val accessToken: String,
    val refreshToken: String
) {
    override fun toString(): String = "AuthTokens(accessToken=***, refreshToken=***)"
}

/**
 * Abstraction for secure session token persistence.
 */
interface TokenStorage {
    fun saveTokens(tokens: AuthTokens)
    fun getTokens(): AuthTokens?
    fun getAccessToken(): String?
    fun getRefreshToken(): String?
    fun saveActiveUserServerId(serverId: Long)
    fun getActiveUserServerId(): Long?
    fun clearTokens()
}
