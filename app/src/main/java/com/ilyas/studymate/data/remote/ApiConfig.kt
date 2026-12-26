package com.ilyas.studymate.data.remote

import com.ilyas.studymate.BuildConfig

/**
 * Centralized API configuration sourced from BuildConfig rather than hardcoded in UI layers.
 */
data class ApiConfig(
    val baseUrl: String = BuildConfig.API_BASE_URL,
    val connectTimeoutSeconds: Long = DEFAULT_CONNECT_TIMEOUT_SECONDS,
    val readTimeoutSeconds: Long = DEFAULT_READ_TIMEOUT_SECONDS,
    val writeTimeoutSeconds: Long = DEFAULT_WRITE_TIMEOUT_SECONDS,
    val enableDebugLogging: Boolean = BuildConfig.DEBUG
) {
    val normalizedBaseUrl: String = normalizeBaseUrl(baseUrl)

    companion object {
        const val DEFAULT_CONNECT_TIMEOUT_SECONDS = 15L
        const val DEFAULT_READ_TIMEOUT_SECONDS = 20L
        const val DEFAULT_WRITE_TIMEOUT_SECONDS = 20L

        fun normalizeBaseUrl(rawUrl: String): String {
            val trimmed = rawUrl.trim()
            require(trimmed.isNotEmpty()) { "API base URL must not be blank." }
            return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
        }
    }
}
