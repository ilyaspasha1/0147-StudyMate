package com.ilyas.studymate.data.auth

import com.google.gson.Gson
import com.ilyas.studymate.data.local.UserLocalDataSource
import com.ilyas.studymate.data.local.auth.AuthTokens
import com.ilyas.studymate.data.local.auth.TokenStorage
import com.ilyas.studymate.data.remote.ApiConfig
import com.ilyas.studymate.data.remote.ApiResponse
import com.ilyas.studymate.data.remote.NetworkClient
import com.ilyas.studymate.data.remote.RemoteErrorMapper
import com.ilyas.studymate.data.remote.StudyMateApiService
import com.ilyas.studymate.data.remote.auth.AuthHeaderInterceptor
import com.ilyas.studymate.data.remote.auth.AuthRefreshApiService
import com.ilyas.studymate.data.remote.auth.AuthSessionDto
import com.ilyas.studymate.data.remote.auth.TokenRefreshAuthenticator
import com.ilyas.studymate.data.remote.auth.UserDto
import com.ilyas.studymate.data.remote.auth.toDomain
import com.ilyas.studymate.data.repository.AuthRepositoryImpl
import com.ilyas.studymate.data.repository.ConnectivityChecker
import com.ilyas.studymate.domain.model.User
import com.ilyas.studymate.domain.model.UserRole
import com.ilyas.studymate.domain.repository.AuthSessionState
import com.ilyas.studymate.ui.navigation.StudyMateDestination
import com.ilyas.studymate.ui.viewmodel.AuthViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

private class IntegrationTokenStorage : TokenStorage {
    private var storedTokens: AuthTokens? = null
    private var storedUserId: Long? = null

    @Synchronized
    override fun saveTokens(tokens: AuthTokens) {
        storedTokens = tokens
    }

    @Synchronized
    override fun getTokens(): AuthTokens? = storedTokens

    @Synchronized
    override fun getAccessToken(): String? = storedTokens?.accessToken

    @Synchronized
    override fun getRefreshToken(): String? = storedTokens?.refreshToken

    @Synchronized
    override fun saveActiveUserServerId(serverId: Long) {
        storedUserId = serverId
    }

    @Synchronized
    override fun getActiveUserServerId(): Long? = storedUserId

    @Synchronized
    override fun clearTokens() {
        storedTokens = null
        storedUserId = null
    }
}

private class IntegrationUserLocalDataSource : UserLocalDataSource {
    private val rows = linkedMapOf<Long, User>()
    private var nextId = 1L
    private val current = MutableStateFlow<User?>(null)

    override fun observeCurrentUser(): Flow<User?> = current.asStateFlow()
    override suspend fun getByLocalId(localId: Long): User? = rows[localId]
    override suspend fun getByServerId(serverId: Long): User? = rows.values.firstOrNull { it.serverId == serverId }
    override suspend fun getByEmail(email: String): User? =
        rows.values.firstOrNull { it.email.equals(email.trim(), ignoreCase = true) }

    override suspend fun upsert(user: User): User {
        val existing = user.serverId?.let { id -> rows.values.firstOrNull { it.serverId == id } }
            ?: rows.values.firstOrNull { it.email.equals(user.email, ignoreCase = true) }
        val localId = existing?.id ?: nextId++
        val saved = user.copy(id = localId, email = user.email.trim().lowercase())
        rows[localId] = saved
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

private data class RecordedHttpRequest(
    val method: String,
    val path: String,
    val headers: Map<String, String>,
    val body: String
)

private data class StubHttpResponse(
    val statusCode: Int,
    val jsonBody: String
)

private class LocalLoopbackHttpServer(
    private val handler: (RecordedHttpRequest) -> StubHttpResponse
) : AutoCloseable {
    private val socket = ServerSocket(0, 16, InetAddress.getByName("127.0.0.1"))
    private val executor = Executors.newCachedThreadPool()

    @Volatile
    private var running = true

    val baseUrl: String = "http://127.0.0.1:${socket.localPort}/api/"

    init {
        executor.execute {
            while (running) {
                val client = try {
                    socket.accept()
                } catch (_: Exception) {
                    break
                }
                executor.execute {
                    client.use { s ->
                        val input = BufferedInputStream(s.getInputStream())
                        val requestLine = readLine(input) ?: return@use
                        val parts = requestLine.split(" ")
                        val method = parts.getOrNull(0) ?: "GET"
                        val path = parts.getOrNull(1) ?: "/"

                        val headers = linkedMapOf<String, String>()
                        var contentLength = 0
                        while (true) {
                            val line = readLine(input) ?: break
                            if (line.isEmpty()) break
                            val colon = line.indexOf(':')
                            if (colon > 0) {
                                val key = line.substring(0, colon).trim().lowercase()
                                val value = line.substring(colon + 1).trim()
                                headers[key] = value
                                if (key == "content-length") {
                                    contentLength = value.toIntOrNull() ?: 0
                                }
                            }
                        }

                        val bodyBytes = ByteArray(contentLength)
                        var readTotal = 0
                        while (readTotal < contentLength) {
                            val read = input.read(bodyBytes, readTotal, contentLength - readTotal)
                            if (read <= 0) break
                            readTotal += read
                        }
                        val body = String(bodyBytes, 0, readTotal, StandardCharsets.UTF_8)

                        val resp = handler(RecordedHttpRequest(method, path, headers, body))
                        val respBytes = resp.jsonBody.toByteArray(StandardCharsets.UTF_8)
                        val statusText = if (resp.statusCode in 200..299) "OK" else "Error"
                        val headerText = buildString {
                            append("HTTP/1.1 ${resp.statusCode} $statusText\r\n")
                            append("Content-Type: application/json\r\n")
                            append("Content-Length: ${respBytes.size}\r\n")
                            append("Connection: close\r\n\r\n")
                        }
                        val output = s.getOutputStream()
                        output.write(headerText.toByteArray(StandardCharsets.US_ASCII))
                        output.write(respBytes)
                        output.flush()
                    }
                }
            }
        }
    }

    private fun readLine(input: BufferedInputStream): String? {
        val baos = ByteArrayOutputStream()
        while (true) {
            val b = input.read()
            if (b == -1) {
                return if (baos.size() == 0) null else String(baos.toByteArray(), StandardCharsets.US_ASCII)
            }
            if (b == '\n'.code) break
            if (b != '\r'.code) baos.write(b)
        }
        return String(baos.toByteArray(), StandardCharsets.US_ASCII)
    }

    override fun close() {
        running = false
        try {
            socket.close()
        } catch (_: Exception) {
        }
        executor.shutdownNow()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AuthFlowIntegrationTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val gson = Gson()
    private val now = 1_700_000_000L

    private fun jwt(sub: Long, role: String, type: String, exp: Long): String {
        val encoder = Base64.getUrlEncoder().withoutPadding()
        val h = encoder.encodeToString("""{"alg":"HS256","typ":"JWT"}""".toByteArray(StandardCharsets.UTF_8))
        val p = encoder.encodeToString(
            """{"sub":$sub,"role":"$role","type":"$type","exp":$exp}""".toByteArray(StandardCharsets.UTF_8)
        )
        return "$h.$p.sig"
    }

    private fun awaitCondition(condition: () -> Boolean) = runBlocking {
        withTimeout(5_000L) {
            while (!condition()) {
                kotlinx.coroutines.delay(kotlin.time.Duration.parse("15ms"))
            }
        }
    }

    private fun buildWiredAuthStack(
        baseUrl: String,
        storage: TokenStorage,
        userCache: UserLocalDataSource
    ): AuthViewModel {
        val errorMapper = RemoteErrorMapper(gson)
        val config = ApiConfig(baseUrl = baseUrl, enableDebugLogging = false)
        val refreshClient = NetworkClient(apiConfig = config, gson = gson)
        val refreshService = refreshClient.createService(AuthRefreshApiService::class.java)
        lateinit var authRepo: AuthRepositoryImpl

        val authenticator = TokenRefreshAuthenticator(
            tokenStorage = storage,
            refreshApiService = refreshService,
            errorMapper = errorMapper,
            onSessionRefreshed = { authRepo.onSessionRefreshed(it.toDomain()) },
            onSessionInvalidated = { authRepo.onSessionInvalidated(it) }
        )
        val primaryClient = NetworkClient(
            apiConfig = config,
            gson = gson,
            extraInterceptors = listOf(AuthHeaderInterceptor(storage)),
            authenticator = authenticator
        )
        authRepo = AuthRepositoryImpl(
            apiService = primaryClient.createService(StudyMateApiService::class.java),
            tokenStorage = storage,
            userLocalDataSource = userCache,
            errorMapper = errorMapper,
            connectivityChecker = object : ConnectivityChecker {
                override fun isOnline(): Boolean = true
            },
            nowEpochSecondsProvider = { now }
        )
        return AuthViewModel(authRepo)
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun studentRegisterProfileRefreshRotationAndLogoutFlow() {
        val student = UserDto(
            id = 21L,
            name = "Dewi Kartika",
            email = "dewi.kartika+pam@example.com",
            role = "STUDENT",
            accountStatus = "ACTIVE"
        )
        val initialAccess = jwt(21L, "STUDENT", "access", now + 900)
        val initialRefresh = jwt(21L, "STUDENT", "refresh", now + 86400)
        val rotatedAccess = jwt(21L, "STUDENT", "access", now + 1800)
        val rotatedRefresh = jwt(21L, "STUDENT", "refresh", now + 172800)

        var registeredBodyJson = ""
        var logoutAuthHeader: String? = null
        var logoutBodyJson = ""
        val refreshCalls = AtomicInteger(0)

        LocalLoopbackHttpServer { req ->
            when (req.path) {
                "/api/auth/register" -> {
                    registeredBodyJson = req.body
                    assertNull(req.headers["authorization"])
                    StubHttpResponse(
                        201,
                        gson.toJson(
                            ApiResponse(
                                success = true,
                                message = "Student account registered successfully",
                                data = AuthSessionDto(student, initialAccess, initialRefresh)
                            )
                        )
                    )
                }
                "/api/auth/refresh" -> {
                    refreshCalls.incrementAndGet()
                    assertTrue(req.body.contains(initialRefresh))
                    StubHttpResponse(
                        200,
                        gson.toJson(
                            ApiResponse(
                                success = true,
                                message = "Tokens refreshed successfully",
                                data = AuthSessionDto(student, rotatedAccess, rotatedRefresh)
                            )
                        )
                    )
                }
                "/api/profile" -> {
                    when (req.headers["authorization"]) {
                        "Bearer $initialAccess" -> StubHttpResponse(
                            401,
                            """{"success":false,"message":"Access token has expired"}"""
                        )
                        "Bearer $rotatedAccess" -> StubHttpResponse(
                            200,
                            gson.toJson(ApiResponse(success = true, message = "OK", data = student))
                        )
                        else -> StubHttpResponse(401, """{"success":false,"message":"Unauthorized"}""")
                    }
                }
                "/api/auth/logout" -> {
                    logoutAuthHeader = req.headers["authorization"]
                    logoutBodyJson = req.body
                    StubHttpResponse(200, """{"success":true,"message":"Logged out","data":{"revokedAll":false}}""")
                }
                else -> StubHttpResponse(404, """{"success":false,"message":"Not found"}""")
            }
        }.use { server ->
            val storage = IntegrationTokenStorage()
            val userCache = IntegrationUserLocalDataSource()
            val viewModel = buildWiredAuthStack(server.baseUrl, storage, userCache)

            viewModel.registerStudent(
                "Dewi Kartika",
                "DEWI.Kartika+PAM@Example.com",
                "Password123",
                "Password123"
            )
            awaitCondition { viewModel.sessionState.value is AuthSessionState.Authenticated }
            assertFalse(registeredBodyJson.contains("\"role\""))
            assertTrue(registeredBodyJson.contains("dewi.kartika+pam@example.com"))
            assertEquals(initialAccess, storage.getAccessToken())
            assertEquals(
                StudyMateDestination.StudentHome,
                StudyMateDestination.authenticatedDestinationFor(
                    (viewModel.sessionState.value as AuthSessionState.Authenticated).user.role
                )
            )

            // Protected 401 triggers OkHttp Authenticator -> POST /api/auth/refresh -> retries /api/profile
            viewModel.refreshProfile()
            awaitCondition { !viewModel.uiState.value.isRefreshingProfile && viewModel.uiState.value.infoMessage != null }
            assertEquals(1, refreshCalls.get())
            assertEquals(rotatedAccess, storage.getAccessToken())
            assertEquals(rotatedRefresh, storage.getRefreshToken())
            assertEquals("Profile refreshed.", viewModel.uiState.value.infoMessage)

            // Logout sends rotated bearer token + refresh token and wipes local tokens
            viewModel.logout()
            awaitCondition { viewModel.sessionState.value is AuthSessionState.Unauthenticated }
            assertEquals("Bearer $rotatedAccess", logoutAuthHeader)
            assertTrue(logoutBodyJson.contains(rotatedRefresh))
            assertNull(storage.getTokens())
        }
    }

    @Test
    fun adminLoginRoutesToAdminAndDeactivationInvalidatesSession() {
        val admin = UserDto(
            id = 1L,
            name = "Admin StudyMate",
            email = "admin@studymate.local",
            role = "ADMIN",
            accountStatus = "ACTIVE"
        )
        val access = jwt(1L, "ADMIN", "access", now + 900)
        val refresh = jwt(1L, "ADMIN", "refresh", now + 86400)

        LocalLoopbackHttpServer { req ->
            when (req.path) {
                "/api/auth/login" -> StubHttpResponse(
                    200,
                    gson.toJson(ApiResponse(true, "Login successful", AuthSessionDto(admin, access, refresh)))
                )
                "/api/profile" -> StubHttpResponse(
                    401,
                    """{"success":false,"message":"Access token expired"}"""
                )
                "/api/auth/refresh" -> StubHttpResponse(
                    403,
                    """{"success":false,"message":"Your account has been deactivated."}"""
                )
                else -> StubHttpResponse(404, """{"success":false,"message":"Not found"}""")
            }
        }.use { server ->
            val storage = IntegrationTokenStorage()
            val userCache = IntegrationUserLocalDataSource()
            val viewModel = buildWiredAuthStack(server.baseUrl, storage, userCache)

            viewModel.login("admin@studymate.local", "AdminPass123")
            awaitCondition { viewModel.sessionState.value is AuthSessionState.Authenticated }
            val authed = viewModel.sessionState.value as AuthSessionState.Authenticated
            assertEquals(UserRole.ADMIN, authed.user.role)
            assertEquals(
                StudyMateDestination.AdminHome,
                StudyMateDestination.authenticatedDestinationFor(authed.user.role)
            )

            // Protected 401 -> refresh 403 deactivated -> clears tokens & sets Unauthenticated(message)
            viewModel.refreshProfile()
            awaitCondition { viewModel.sessionState.value is AuthSessionState.Unauthenticated }
            assertNull(storage.getTokens())
            val unauth = viewModel.sessionState.value as AuthSessionState.Unauthenticated
            assertTrue(unauth.message?.contains("deactivated", ignoreCase = true) == true)
        }
    }

    @Test
    fun invalidLoginCredentialsNeverTriggerRefresh() {
        val refreshCalls = AtomicInteger(0)
        LocalLoopbackHttpServer { req ->
            when (req.path) {
                "/api/auth/refresh" -> {
                    refreshCalls.incrementAndGet()
                    StubHttpResponse(500, """{"success":false,"message":"Should never be called"}""")
                }
                else -> StubHttpResponse(
                    401,
                    """{"success":false,"message":"Invalid email or password"}"""
                )
            }
        }.use { server ->
            val storage = IntegrationTokenStorage()
            val userCache = IntegrationUserLocalDataSource()
            val viewModel = buildWiredAuthStack(server.baseUrl, storage, userCache)

            viewModel.login("student@example.com", "WrongPassword1")
            awaitCondition { !viewModel.uiState.value.isLoading && viewModel.uiState.value.errorMessage != null }
            assertEquals(0, refreshCalls.get())
            assertNull(storage.getTokens())
            assertEquals("Invalid email or password", viewModel.uiState.value.errorMessage)
            assertTrue(viewModel.sessionState.value is AuthSessionState.Unauthenticated)
        }
    }
}
