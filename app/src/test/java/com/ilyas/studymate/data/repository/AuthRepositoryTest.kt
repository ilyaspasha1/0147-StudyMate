package com.ilyas.studymate.data.repository

import com.ilyas.studymate.data.local.UserLocalDataSource
import com.ilyas.studymate.data.local.auth.AuthTokens
import com.ilyas.studymate.data.local.auth.TokenStorage
import com.ilyas.studymate.data.remote.ApiResponse
import com.ilyas.studymate.data.remote.HealthDto
import com.ilyas.studymate.data.remote.RemoteErrorMapper
import com.ilyas.studymate.data.remote.StudyMateApiService
import com.ilyas.studymate.data.remote.auth.AuthSessionDto
import com.ilyas.studymate.data.remote.auth.LoginRequestDto
import com.ilyas.studymate.data.remote.auth.LogoutRequestDto
import com.ilyas.studymate.data.remote.auth.LogoutResponseDto
import com.ilyas.studymate.data.remote.auth.RefreshTokenRequestDto
import com.ilyas.studymate.data.remote.auth.RegisterRequestDto
import com.ilyas.studymate.data.remote.auth.UserDto
import com.ilyas.studymate.domain.model.AccountStatus
import com.ilyas.studymate.domain.model.AppResult
import com.ilyas.studymate.domain.model.User
import com.ilyas.studymate.domain.model.UserRole
import com.ilyas.studymate.domain.repository.AuthSessionState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.util.Base64

private fun testJwt(sub: Long, role: String, type: String, expEpochSeconds: Long): String {
    val encoder = Base64.getUrlEncoder().withoutPadding()
    val header = encoder.encodeToString("""{"alg":"HS256","typ":"JWT"}""".toByteArray(StandardCharsets.UTF_8))
    val payload = encoder.encodeToString(
        """{"sub":$sub,"role":"$role","type":"$type","exp":$expEpochSeconds}""".toByteArray(StandardCharsets.UTF_8)
    )
    return "$header.$payload.sig"
}

private class InMemoryTokenStorage : TokenStorage {
    private var storedTokens: AuthTokens? = null
    private var storedUserId: Long? = null

    override fun saveTokens(tokens: AuthTokens) {
        storedTokens = tokens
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
    }
}

private class InMemoryUserLocalDataSource : UserLocalDataSource {
    private val byLocalId = linkedMapOf<Long, User>()
    private var nextLocalId = 1L
    private val current = MutableStateFlow<User?>(null)

    override fun observeCurrentUser(): Flow<User?> = current.asStateFlow()

    override suspend fun getByLocalId(localId: Long): User? = byLocalId[localId]

    override suspend fun getByServerId(serverId: Long): User? =
        byLocalId.values.firstOrNull { it.serverId == serverId }

    override suspend fun getByEmail(email: String): User? =
        byLocalId.values.firstOrNull { it.email.equals(email.trim(), ignoreCase = true) }

    override suspend fun upsert(user: User): User {
        val existing = user.serverId?.let { sId -> byLocalId.values.firstOrNull { it.serverId == sId } }
            ?: byLocalId.values.firstOrNull { it.email.equals(user.email, ignoreCase = true) }
        val localId = existing?.id ?: nextLocalId++
        val saved = user.copy(id = localId, email = user.email.trim().lowercase())
        byLocalId[localId] = saved
        current.value = saved
        return saved
    }

    override fun setCurrentUserInMemory(user: User?) {
        current.value = user
    }

    override suspend fun clearCurrentUser() {
        current.value = null
    }
}

private open class StubStudyMateApiService : StudyMateApiService {
    override suspend fun checkHealth(): Response<ApiResponse<HealthDto>> = error("unused")
    override suspend fun register(request: RegisterRequestDto): Response<ApiResponse<AuthSessionDto>> = error("unused")
    override suspend fun login(request: LoginRequestDto): Response<ApiResponse<AuthSessionDto>> = error("unused")
    override suspend fun refresh(request: RefreshTokenRequestDto): Response<ApiResponse<AuthSessionDto>> = error("unused")
    override suspend fun logout(request: LogoutRequestDto): Response<ApiResponse<LogoutResponseDto>> = error("unused")
    override suspend fun getProfile(): Response<ApiResponse<UserDto>> = error("unused")
}

class AuthRepositoryTest {
    private val now = 1_700_000_000L
    private val studentDto = UserDto(
        id = 12L,
        name = "Ayu Lestari",
        email = "ayu.lestari+pam@example.com",
        role = "STUDENT",
        accountStatus = "ACTIVE"
    )
    private val adminDto = UserDto(
        id = 1L,
        name = "System Admin",
        email = "admin@studymate.local",
        role = "ADMIN",
        accountStatus = "ACTIVE"
    )

    private fun jsonError(code: Int, message: String): okhttp3.ResponseBody =
        """{"success":false,"message":"$message"}""".toResponseBody("application/json".toMediaType())

    @Test
    fun registerStudentNormalizesEmailStoresTokensAndAuthenticates() = runTest {
        val storage = InMemoryTokenStorage()
        val userSource = InMemoryUserLocalDataSource()
        val api = object : StubStudyMateApiService() {
            override suspend fun register(request: RegisterRequestDto): Response<ApiResponse<AuthSessionDto>> {
                assertEquals("Ayu Lestari", request.name)
                assertEquals("ayu.lestari+pam@example.com", request.email)
                return Response.success(
                    201,
                    ApiResponse(
                        success = true,
                        message = "Registered",
                        data = AuthSessionDto(
                            user = studentDto,
                            accessToken = testJwt(12L, "STUDENT", "access", now + 900),
                            refreshToken = testJwt(12L, "STUDENT", "refresh", now + 86400)
                        )
                    )
                )
            }
        }
        val repo = AuthRepositoryImpl(api, storage, userSource, RemoteErrorMapper(), object : ConnectivityChecker {
            override fun isOnline(): Boolean = true
        }, { now })

        val result = repo.registerStudent("  Ayu Lestari ", "  AYU.Lestari+PAM@Example.com ", "Password123")
        assertTrue(result is AppResult.Success)
        assertEquals(UserRole.STUDENT, (result as AppResult.Success).data.role)
        assertNotNull(storage.getTokens())
        assertEquals(12L, storage.getActiveUserServerId())
        assertTrue(repo.sessionState.value is AuthSessionState.Authenticated)
    }

    @Test
    fun loginSupportsAdminAndSurfaces401And403Properly() = runTest {
        val storage = InMemoryTokenStorage()
        val userSource = InMemoryUserLocalDataSource()
        var mode = "admin"
        val api = object : StubStudyMateApiService() {
            override suspend fun login(request: LoginRequestDto): Response<ApiResponse<AuthSessionDto>> =
                when (mode) {
                    "admin" -> Response.success(
                        ApiResponse(
                            success = true,
                            message = "Login successful",
                            data = AuthSessionDto(
                                user = adminDto,
                                accessToken = testJwt(1L, "ADMIN", "access", now + 900),
                                refreshToken = testJwt(1L, "ADMIN", "refresh", now + 86400)
                            )
                        )
                    )
                    "401" -> Response.error(401, jsonError(401, "Invalid email or password"))
                    else -> Response.error(403, jsonError(403, "Your account has been deactivated."))
                }
        }
        val repo = AuthRepositoryImpl(api, storage, userSource, RemoteErrorMapper(), object : ConnectivityChecker {
            override fun isOnline(): Boolean = true
        }, { now })

        val adminResult = repo.login("admin@studymate.local", "AdminPass123")
        assertTrue(adminResult is AppResult.Success)
        assertEquals(UserRole.ADMIN, (adminResult as AppResult.Success).data.role)

        mode = "401"
        val invalid = repo.login("a@b.com", "wrong")
        assertTrue(invalid is AppResult.Error)
        assertEquals(401, (invalid as AppResult.Error).code)

        mode = "403"
        val inactive = repo.login("a@b.com", "Password123")
        assertTrue(inactive is AppResult.Error)
        assertEquals(403, (inactive as AppResult.Error).code)
        assertTrue(inactive.message.contains("deactivated", ignoreCase = true))
    }

    @Test
    fun restoreSessionProactivelyRefreshesExpiredAccessTokenAndHandlesOfflineCache() = runTest {
        val storage = InMemoryTokenStorage()
        val userSource = InMemoryUserLocalDataSource()
        val cached = userSource.upsert(
            User(
                serverId = 12L,
                name = studentDto.name,
                email = studentDto.email,
                role = UserRole.STUDENT,
                accountStatus = AccountStatus.ACTIVE
            )
        )
        storage.saveTokens(
            AuthTokens(
                accessToken = testJwt(12L, "STUDENT", "access", now - 60),
                refreshToken = testJwt(12L, "STUDENT", "refresh", now + 3600)
            )
        )
        storage.saveActiveUserServerId(12L)

        var online = false
        var refreshed = false
        var profileFetched = false
        val api = object : StubStudyMateApiService() {
            override suspend fun refresh(request: RefreshTokenRequestDto): Response<ApiResponse<AuthSessionDto>> {
                refreshed = true
                return Response.success(
                    ApiResponse(
                        success = true,
                        message = "Refreshed",
                        data = AuthSessionDto(
                            user = studentDto,
                            accessToken = testJwt(12L, "STUDENT", "access", now + 900),
                            refreshToken = testJwt(12L, "STUDENT", "refresh", now + 86400)
                        )
                    )
                )
            }

            override suspend fun getProfile(): Response<ApiResponse<UserDto>> {
                profileFetched = true
                return Response.success(ApiResponse(success = true, message = "OK", data = studentDto))
            }
        }
        val repo = AuthRepositoryImpl(api, storage, userSource, RemoteErrorMapper(), object : ConnectivityChecker {
            override fun isOnline(): Boolean = online
        }, { now })

        // Offline with cached user
        repo.restoreSession()
        val offlineState = repo.sessionState.value as AuthSessionState.Authenticated
        assertEquals(cached.email, offlineState.user.email)
        assertTrue(offlineState.isOfflineSession)

        // Online with expired access token -> proactive refresh + profile fetch
        online = true
        repo.restoreSession()
        assertTrue(refreshed)
        assertTrue(profileFetched)
        val onlineState = repo.sessionState.value as AuthSessionState.Authenticated
        assertEquals(false, onlineState.isOfflineSession)
    }

    @Test
    fun restoreSessionClearsExpiredRefreshTokenAndLogoutClearsEvenOnNetworkFailure() = runTest {
        val storage = InMemoryTokenStorage()
        val userSource = InMemoryUserLocalDataSource()
        storage.saveTokens(
            AuthTokens(
                accessToken = testJwt(12L, "STUDENT", "access", now - 60),
                refreshToken = testJwt(12L, "STUDENT", "refresh", now - 10)
            )
        )
        val api = object : StubStudyMateApiService() {
            override suspend fun logout(request: LogoutRequestDto): Response<ApiResponse<LogoutResponseDto>> {
                throw IOException("Network unavailable")
            }
        }
        val repo = AuthRepositoryImpl(api, storage, userSource, RemoteErrorMapper(), object : ConnectivityChecker {
            override fun isOnline(): Boolean = true
        }, { now })

        repo.restoreSession()
        assertNull(storage.getTokens())
        val unauth = repo.sessionState.value as AuthSessionState.Unauthenticated
        assertTrue(unauth.message?.contains("expired", ignoreCase = true) == true)

        // Re-seed tokens and verify logout wipes them even when remote logout throws IOException.
        storage.saveTokens(AuthTokens("acc", "ref"))
        val logoutResult = repo.logout()
        assertTrue(logoutResult is AppResult.Success)
        assertNull(storage.getTokens())
        assertTrue(repo.sessionState.value is AuthSessionState.Unauthenticated)
    }

    @Test
    fun fetchProfileClearsSessionOn403DeactivatedAccount() = runTest {
        val storage = InMemoryTokenStorage()
        val userSource = InMemoryUserLocalDataSource()
        storage.saveTokens(AuthTokens("acc", "ref"))
        val api = object : StubStudyMateApiService() {
            override suspend fun getProfile(): Response<ApiResponse<UserDto>> =
                Response.error(403, jsonError(403, "Your account has been deactivated."))
        }
        val repo = AuthRepositoryImpl(api, storage, userSource, RemoteErrorMapper(), object : ConnectivityChecker {
            override fun isOnline(): Boolean = true
        }, { now })

        val result = repo.fetchProfile()
        assertTrue(result is AppResult.Error)
        assertEquals(403, (result as AppResult.Error).code)
        assertNull(storage.getTokens())
        val state = repo.sessionState.value as AuthSessionState.Unauthenticated
        assertTrue(state.message?.contains("deactivated", ignoreCase = true) == true)
    }
}
