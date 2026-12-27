package com.ilyas.studymate.data.remote.auth

import com.ilyas.studymate.data.local.auth.AuthTokens
import com.ilyas.studymate.data.local.auth.TokenStorage
import com.ilyas.studymate.data.remote.RemoteErrorMapper
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import java.io.IOException

/**
 * Single-flight OkHttp [Authenticator] that rotates JWT tokens via POST /api/auth/refresh
 * when a protected endpoint returns HTTP 401.
 */
class TokenRefreshAuthenticator(
    private val tokenStorage: TokenStorage,
    private val refreshApiService: AuthRefreshApiService,
    private val errorMapper: RemoteErrorMapper,
    private val onSessionRefreshed: ((UserDto) -> Unit)? = null,
    private val onSessionInvalidated: ((String) -> Unit)? = null
) : Authenticator {
    private val refreshLock = Any()

    override fun authenticate(route: Route?, response: Response): Request? {
        val encodedPath = response.request.url.encodedPath
        if (AuthEndpointPolicy.shouldSkipTokenRefresh(encodedPath)) {
            return null
        }
        if (response.request.header(RETRY_HEADER) != null || responseCount(response) >= 2) {
            return null
        }

        synchronized(refreshLock) {
            val currentTokens = tokenStorage.getTokens()
            if (currentTokens == null) {
                onSessionInvalidated?.invoke("Your session has expired. Please sign in again.")
                return null
            }

            val requestBearer = response.request.header("Authorization")
                ?.removePrefix("Bearer ")
                ?.trim()
            if (!requestBearer.isNullOrBlank() && currentTokens.accessToken != requestBearer) {
                return response.request.newBuilder()
                    .header("Authorization", "Bearer ${currentTokens.accessToken}")
                    .header(RETRY_HEADER, "1")
                    .build()
            }

            val refreshResponse = try {
                refreshApiService
                    .refreshSync(RefreshTokenRequestDto(currentTokens.refreshToken))
                    .execute()
            } catch (_: IOException) {
                // Transient transport error: preserve tokens so user can retry when connected.
                return null
            }

            if (refreshResponse.isSuccessful) {
                val body = refreshResponse.body()
                val session = body?.data
                if (body != null && body.success && session != null) {
                    tokenStorage.saveTokens(
                        AuthTokens(
                            accessToken = session.accessToken,
                            refreshToken = session.refreshToken
                        )
                    )
                    tokenStorage.saveActiveUserServerId(session.user.id)
                    onSessionRefreshed?.invoke(session.user)
                    return response.request.newBuilder()
                        .header("Authorization", "Bearer ${session.accessToken}")
                        .header(RETRY_HEADER, "1")
                        .build()
                }
                return null
            }

            if (refreshResponse.code() == 401 || refreshResponse.code() == 403) {
                tokenStorage.clearTokens()
                val errorMessage = errorMapper.mapHttpError(
                    refreshResponse.code(),
                    refreshResponse.errorBody()?.string()
                ).message
                onSessionInvalidated?.invoke(errorMessage)
                return null
            }

            // Do not clear tokens on unexpected 5xx server failures.
            return null
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }

    companion object {
        const val RETRY_HEADER = "X-StudyMate-Auth-Retry"
    }
}
