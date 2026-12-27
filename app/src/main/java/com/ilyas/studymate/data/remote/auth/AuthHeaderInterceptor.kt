package com.ilyas.studymate.data.remote.auth

import com.ilyas.studymate.data.local.auth.TokenStorage
import okhttp3.Interceptor
import okhttp3.Response

internal object AuthEndpointPolicy {
    private val publicSuffixes = listOf(
        "/auth/login",
        "/auth/register",
        "/auth/refresh",
        "/health"
    )

    private val skipRefreshSuffixes = listOf(
        "/auth/login",
        "/auth/register",
        "/auth/refresh",
        "/auth/logout",
        "/health"
    )

    fun isPublicEndpoint(encodedPath: String): Boolean {
        val normalized = encodedPath.trimEnd('/')
        return publicSuffixes.any { normalized.endsWith(it) }
    }

    fun shouldSkipTokenRefresh(encodedPath: String): Boolean {
        val normalized = encodedPath.trimEnd('/')
        return skipRefreshSuffixes.any { normalized.endsWith(it) }
    }
}

/**
 * Attaches Authorization Bearer access tokens to protected StudyMate API requests.
 */
class AuthHeaderInterceptor(
    private val tokenStorage: TokenStorage
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val path = original.url.encodedPath
        if (AuthEndpointPolicy.isPublicEndpoint(path) || original.header("Authorization") != null) {
            return chain.proceed(original)
        }
        val accessToken = tokenStorage.getAccessToken()
        if (accessToken.isNullOrBlank()) {
            return chain.proceed(original)
        }
        val authorizedRequest = original.newBuilder()
            .header("Authorization", "Bearer $accessToken")
            .build()
        return chain.proceed(authorizedRequest)
    }
}
