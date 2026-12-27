package com.ilyas.studymate.data.remote.auth

import com.ilyas.studymate.data.local.auth.AuthTokens
import com.ilyas.studymate.data.local.auth.TokenStorage
import com.ilyas.studymate.data.remote.ApiConfig
import com.ilyas.studymate.data.remote.ApiResponse
import com.ilyas.studymate.data.remote.NetworkClient
import com.ilyas.studymate.data.remote.RemoteErrorMapper
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Call
import retrofit2.Callback
import java.io.IOException

private class FakeTokenStorage(
    initialTokens: AuthTokens? = null,
    initialUserId: Long? = null
) : TokenStorage {
    private var storedTokens: AuthTokens? = initialTokens
    private var storedUserId: Long? = initialUserId
    var clearCount: Int = 0

    override fun saveTokens(tokens: AuthTokens) {
        this.storedTokens = tokens
    }

    override fun getTokens(): AuthTokens? = storedTokens

    override fun getAccessToken(): String? = storedTokens?.accessToken

    override fun getRefreshToken(): String? = storedTokens?.refreshToken

    override fun saveActiveUserServerId(serverId: Long) {
        storedUserId = serverId
    }

    override fun getActiveUserServerId(): Long? = storedUserId

    override fun clearTokens() {
        storedTokens = null
        storedUserId = null
        clearCount++
    }
}

private class FakeRefreshCall(
    private val block: () -> retrofit2.Response<ApiResponse<AuthSessionDto>>
) : Call<ApiResponse<AuthSessionDto>> {
    override fun execute(): retrofit2.Response<ApiResponse<AuthSessionDto>> = block()
    override fun enqueue(callback: Callback<ApiResponse<AuthSessionDto>>) = error("Unused")
    override fun isExecuted(): Boolean = false
    override fun cancel() = Unit
    override fun isCanceled(): Boolean = false
    override fun clone(): Call<ApiResponse<AuthSessionDto>> = FakeRefreshCall(block)
    override fun request(): Request = Request.Builder().url("http://10.0.2.2:3000/api/auth/refresh").build()
    override fun timeout(): okio.Timeout = okio.Timeout.NONE
}

class AuthInterceptorAndRefreshTest {
    private val sampleUser = UserDto(
        id = 10L,
        name = "Student One",
        email = "student@example.com",
        role = "STUDENT",
        accountStatus = "ACTIVE"
    )

    private fun buildOkHttpResponse(
        url: String,
        code: Int,
        authorizationHeader: String? = null,
        retryHeader: String? = null
    ): Response {
        val requestBuilder = Request.Builder().url(url)
        if (authorizationHeader != null) requestBuilder.header("Authorization", authorizationHeader)
        if (retryHeader != null) requestBuilder.header(TokenRefreshAuthenticator.RETRY_HEADER, retryHeader)
        return Response.Builder()
            .request(requestBuilder.build())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code == 401) "Unauthorized" else "OK")
            .body("{}".toResponseBody("application/json".toMediaType()))
            .build()
    }

    @Test
    fun authHeaderInterceptorAttachesTokenOnlyOnProtectedAndLogoutEndpoints() {
        val storage = FakeTokenStorage(AuthTokens("access-123", "refresh-123"))
        val recordedHeaders = mutableMapOf<String, String?>()

        val client = OkHttpClient.Builder()
            .addInterceptor(AuthHeaderInterceptor(storage))
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                recordedHeaders[req.url.encodedPath] = req.header("Authorization")
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("{}".toResponseBody("application/json".toMediaType()))
                    .build()
            })
            .build()

        val paths = listOf(
            "/api/profile",
            "/api/auth/logout",
            "/api/auth/login",
            "/api/auth/register",
            "/api/auth/refresh",
            "/api/health"
        )
        paths.forEach { path ->
            client.newCall(Request.Builder().url("http://10.0.2.2:3000$path").build()).execute().close()
        }

        assertEquals("Bearer access-123", recordedHeaders["/api/profile"])
        assertEquals("Bearer access-123", recordedHeaders["/api/auth/logout"])
        assertNull(recordedHeaders["/api/auth/login"])
        assertNull(recordedHeaders["/api/auth/register"])
        assertNull(recordedHeaders["/api/auth/refresh"])
        assertNull(recordedHeaders["/api/health"])
    }

    @Test
    fun authenticatorRotatesTokensAndRetriesOnProtected401() {
        val storage = FakeTokenStorage(AuthTokens("old-access", "old-refresh"))
        var refreshedUser: UserDto? = null
        var refreshCalls = 0
        val refreshService = object : AuthRefreshApiService {
            override fun refreshSync(request: RefreshTokenRequestDto): Call<ApiResponse<AuthSessionDto>> =
                FakeRefreshCall {
                    refreshCalls++
                    assertEquals("old-refresh", request.refreshToken)
                    retrofit2.Response.success(
                        ApiResponse(
                            success = true,
                            message = "Tokens refreshed successfully",
                            data = AuthSessionDto(sampleUser, "new-access", "new-refresh")
                        )
                    )
                }
        }
        val authenticator = TokenRefreshAuthenticator(
            tokenStorage = storage,
            refreshApiService = refreshService,
            errorMapper = RemoteErrorMapper(),
            onSessionRefreshed = { refreshedUser = it }
        )

        val retryRequest = authenticator.authenticate(
            null,
            buildOkHttpResponse("http://10.0.2.2:3000/api/profile", 401, "Bearer old-access")
        )

        assertNotNull(retryRequest)
        assertEquals(1, refreshCalls)
        assertEquals("Bearer new-access", retryRequest?.header("Authorization"))
        assertEquals("1", retryRequest?.header(TokenRefreshAuthenticator.RETRY_HEADER))
        assertEquals("new-access", storage.getAccessToken())
        assertEquals("new-refresh", storage.getRefreshToken())
        assertEquals(10L, storage.getActiveUserServerId())
        assertEquals(10L, refreshedUser?.id)
    }

    @Test
    fun authenticatorSkipsAuthEndpointsAndStopsAfterRetryHeader() {
        val storage = FakeTokenStorage(AuthTokens("access", "refresh"))
        var refreshCalls = 0
        val refreshService = object : AuthRefreshApiService {
            override fun refreshSync(request: RefreshTokenRequestDto): Call<ApiResponse<AuthSessionDto>> =
                FakeRefreshCall {
                    refreshCalls++
                    error("Should not refresh")
                }
        }
        val authenticator = TokenRefreshAuthenticator(storage, refreshService, RemoteErrorMapper())

        assertNull(authenticator.authenticate(null, buildOkHttpResponse("http://10.0.2.2:3000/api/auth/login", 401)))
        assertNull(authenticator.authenticate(null, buildOkHttpResponse("http://10.0.2.2:3000/api/auth/register", 401)))
        assertNull(authenticator.authenticate(null, buildOkHttpResponse("http://10.0.2.2:3000/api/auth/refresh", 401)))
        assertNull(authenticator.authenticate(null, buildOkHttpResponse("http://10.0.2.2:3000/api/auth/logout", 401)))
        assertNull(
            authenticator.authenticate(
                null,
                buildOkHttpResponse("http://10.0.2.2:3000/api/profile", 401, "Bearer access", retryHeader = "1")
            )
        )
        assertEquals(0, refreshCalls)
    }

    @Test
    fun authenticatorReusesAlreadyRotatedTokenWithoutDuplicateRefresh() {
        val storage = FakeTokenStorage(AuthTokens("rotated-access", "rotated-refresh"))
        var refreshCalls = 0
        val refreshService = object : AuthRefreshApiService {
            override fun refreshSync(request: RefreshTokenRequestDto): Call<ApiResponse<AuthSessionDto>> =
                FakeRefreshCall {
                    refreshCalls++
                    error("Should reuse already rotated token")
                }
        }
        val authenticator = TokenRefreshAuthenticator(storage, refreshService, RemoteErrorMapper())

        val retryRequest = authenticator.authenticate(
            null,
            buildOkHttpResponse("http://10.0.2.2:3000/api/profile", 401, "Bearer stale-access")
        )

        assertEquals(0, refreshCalls)
        assertEquals("Bearer rotated-access", retryRequest?.header("Authorization"))
        assertEquals("1", retryRequest?.header(TokenRefreshAuthenticator.RETRY_HEADER))
    }

    @Test
    fun authenticatorClearsTokensOn401And403AndPreservesOnIOException() {
        var invalidatedReason: String? = null
        val storage403 = FakeTokenStorage(AuthTokens("a", "r"))
        val deactivatedService = object : AuthRefreshApiService {
            override fun refreshSync(request: RefreshTokenRequestDto): Call<ApiResponse<AuthSessionDto>> =
                FakeRefreshCall {
                    retrofit2.Response.error(
                        403,
                        """{"success":false,"message":"Your account has been deactivated."}"""
                            .toResponseBody("application/json".toMediaType())
                    )
                }
        }
        val auth403 = TokenRefreshAuthenticator(
            storage403,
            deactivatedService,
            RemoteErrorMapper(),
            onSessionInvalidated = { invalidatedReason = it }
        )
        assertNull(auth403.authenticate(null, buildOkHttpResponse("http://10.0.2.2:3000/api/profile", 401, "Bearer a")))
        assertNull(storage403.getTokens())
        assertEquals(1, storage403.clearCount)
        assertTrue(invalidatedReason?.contains("deactivated", ignoreCase = true) == true)

        val storageIo = FakeTokenStorage(AuthTokens("a", "r"))
        val ioService = object : AuthRefreshApiService {
            override fun refreshSync(request: RefreshTokenRequestDto): Call<ApiResponse<AuthSessionDto>> =
                FakeRefreshCall { throw IOException("network down") }
        }
        val authIo = TokenRefreshAuthenticator(storageIo, ioService, RemoteErrorMapper())
        assertNull(authIo.authenticate(null, buildOkHttpResponse("http://10.0.2.2:3000/api/profile", 401, "Bearer a")))
        assertNotNull(storageIo.getTokens())
        assertEquals(0, storageIo.clearCount)
    }

    @Test
    fun networkClientUsesBasicLoggingLevelAndNeverLogsBodiesOrHeaders() {
        val client = NetworkClient(
            apiConfig = ApiConfig(baseUrl = "http://10.0.2.2:3000/api/", enableDebugLogging = true)
        )
        val loggingInterceptors = client.okHttpClient.interceptors.filterIsInstance<HttpLoggingInterceptor>()
        assertEquals(1, loggingInterceptors.size)
        assertEquals(HttpLoggingInterceptor.Level.BASIC, loggingInterceptors.first().level)
    }
}
