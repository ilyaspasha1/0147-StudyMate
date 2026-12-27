package com.ilyas.studymate.data.repository

import com.ilyas.studymate.data.local.UserLocalDataSource
import com.ilyas.studymate.data.local.auth.AuthTokens
import com.ilyas.studymate.data.local.auth.JwtTokenInspector
import com.ilyas.studymate.data.local.auth.TokenStorage
import com.ilyas.studymate.data.remote.RemoteErrorMapper
import com.ilyas.studymate.data.remote.StudyMateApiService
import com.ilyas.studymate.data.remote.auth.AuthSessionDto
import com.ilyas.studymate.data.remote.auth.LoginRequestDto
import com.ilyas.studymate.data.remote.auth.LogoutRequestDto
import com.ilyas.studymate.data.remote.auth.RefreshTokenRequestDto
import com.ilyas.studymate.data.remote.auth.RegisterRequestDto
import com.ilyas.studymate.data.remote.auth.toDomain
import com.ilyas.studymate.domain.model.AppResult
import com.ilyas.studymate.domain.model.User
import com.ilyas.studymate.domain.repository.AuthRepository
import com.ilyas.studymate.domain.repository.AuthSessionState
import com.ilyas.studymate.domain.validation.AuthValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant

/**
 * Coordinates remote authentication APIs, encrypted token storage, and native SQLite user caching.
 */
class AuthRepositoryImpl(
    private val apiService: StudyMateApiService,
    private val tokenStorage: TokenStorage,
    private val userLocalDataSource: UserLocalDataSource,
    private val errorMapper: RemoteErrorMapper,
    private val connectivityChecker: ConnectivityChecker,
    private val nowEpochSecondsProvider: () -> Long = { Instant.now().epochSecond }
) : AuthRepository {

    private val _sessionState = MutableStateFlow<AuthSessionState>(AuthSessionState.Checking)
    override val sessionState: StateFlow<AuthSessionState> = _sessionState.asStateFlow()

    override suspend fun restoreSession() {
        _sessionState.value = AuthSessionState.Checking
        val tokens = tokenStorage.getTokens()
        if (tokens == null) {
            userLocalDataSource.setCurrentUserInMemory(null)
            _sessionState.value = AuthSessionState.Unauthenticated(null)
            return
        }

        val now = nowEpochSecondsProvider()
        if (JwtTokenInspector.isExpired(tokens.refreshToken, nowEpochSeconds = now)) {
            clearLocalSession("Your session has expired. Please sign in again.")
            return
        }

        val cachedServerId = tokenStorage.getActiveUserServerId()
            ?: JwtTokenInspector.parseClaims(tokens.refreshToken)?.subjectUserId
            ?: JwtTokenInspector.parseClaims(tokens.accessToken)?.subjectUserId
        val cachedUser = cachedServerId?.let { userLocalDataSource.getByServerId(it) }

        if (!connectivityChecker.isOnline()) {
            if (cachedUser != null) {
                userLocalDataSource.setCurrentUserInMemory(cachedUser)
                _sessionState.value = AuthSessionState.Authenticated(
                    user = cachedUser,
                    isOfflineSession = true
                )
            } else {
                _sessionState.value = AuthSessionState.Unauthenticated(
                    "You are offline. Sign in when connected."
                )
            }
            return
        }

        if (JwtTokenInspector.isExpired(tokens.accessToken, nowEpochSeconds = now)) {
            val refreshResult = refreshSession()
            if (refreshResult is AppResult.Error) {
                if (refreshResult.code == 401 || refreshResult.code == 403) {
                    return
                }
                if (cachedUser != null) {
                    userLocalDataSource.setCurrentUserInMemory(cachedUser)
                    _sessionState.value = AuthSessionState.Authenticated(
                        user = cachedUser,
                        isOfflineSession = true
                    )
                } else {
                    _sessionState.value = AuthSessionState.Unauthenticated(refreshResult.message)
                }
                return
            }
        }

        val profileResult = fetchProfile()
        if (profileResult is AppResult.Error) {
            if (profileResult.code == 401 || profileResult.code == 403) {
                return
            }
            if (cachedUser != null) {
                userLocalDataSource.setCurrentUserInMemory(cachedUser)
                _sessionState.value = AuthSessionState.Authenticated(
                    user = cachedUser,
                    isOfflineSession = true
                )
            } else {
                _sessionState.value = AuthSessionState.Unauthenticated(profileResult.message)
            }
        }
    }

    override suspend fun registerStudent(
        name: String,
        email: String,
        password: String
    ): AppResult<User> {
        if (!connectivityChecker.isOnline()) {
            return AppResult.Error("No internet connection. Please connect to register.")
        }
        return try {
            val request = RegisterRequestDto(
                name = name.trim(),
                email = AuthValidator.normalizeEmail(email),
                password = password
            )
            when (val mapped = errorMapper.mapApiResponse(apiService.register(request))) {
                is AppResult.Success -> persistAuthenticatedSession(mapped.data)
                is AppResult.Error -> mapped
            }
        } catch (throwable: Throwable) {
            errorMapper.mapException(throwable)
        }
    }

    override suspend fun login(email: String, password: String): AppResult<User> {
        if (!connectivityChecker.isOnline()) {
            return AppResult.Error("No internet connection. Please connect to sign in.")
        }
        return try {
            val request = LoginRequestDto(
                email = AuthValidator.normalizeEmail(email),
                password = password
            )
            when (val mapped = errorMapper.mapApiResponse(apiService.login(request))) {
                is AppResult.Success -> persistAuthenticatedSession(mapped.data)
                is AppResult.Error -> {
                    if (_sessionState.value is AuthSessionState.Checking) {
                        _sessionState.value = AuthSessionState.Unauthenticated(null)
                    }
                    mapped
                }
            }
        } catch (throwable: Throwable) {
            errorMapper.mapException(throwable)
        }
    }

    override suspend fun fetchProfile(): AppResult<User> {
        if (tokenStorage.getTokens() == null) {
            val message = "Authentication required."
            clearLocalSession(message)
            return AppResult.Error(message, code = 401)
        }
        if (!connectivityChecker.isOnline()) {
            return AppResult.Error("You are offline. Showing cached profile data.")
        }
        return try {
            when (val mapped = errorMapper.mapApiResponse(apiService.getProfile())) {
                is AppResult.Success -> {
                    val savedUser = userLocalDataSource.upsert(mapped.data.toDomain())
                    savedUser.serverId?.let(tokenStorage::saveActiveUserServerId)
                    _sessionState.value = AuthSessionState.Authenticated(
                        user = savedUser,
                        isOfflineSession = false
                    )
                    AppResult.Success(savedUser)
                }
                is AppResult.Error -> {
                    if (mapped.code == 401 || mapped.code == 403) {
                        val current = _sessionState.value
                        val alreadyInvalidatedByRefresh = tokenStorage.getTokens() == null &&
                            current is AuthSessionState.Unauthenticated &&
                            !current.message.isNullOrBlank()
                        if (!alreadyInvalidatedByRefresh) {
                            clearLocalSession(mapped.message)
                        }
                    }
                    mapped
                }
            }
        } catch (throwable: Throwable) {
            errorMapper.mapException(throwable)
        }
    }

    override suspend fun refreshSession(): AppResult<User> {
        val refreshToken = tokenStorage.getRefreshToken()
        if (refreshToken.isNullOrBlank()) {
            val message = "Your session has expired. Please sign in again."
            clearLocalSession(message)
            return AppResult.Error(message, code = 401)
        }
        if (JwtTokenInspector.isExpired(refreshToken, nowEpochSeconds = nowEpochSecondsProvider())) {
            val message = "Your session has expired. Please sign in again."
            clearLocalSession(message)
            return AppResult.Error(message, code = 401)
        }
        if (!connectivityChecker.isOnline()) {
            return AppResult.Error("You are offline. Cannot refresh session right now.")
        }
        return try {
            val response = apiService.refresh(RefreshTokenRequestDto(refreshToken))
            when (val mapped = errorMapper.mapApiResponse(response)) {
                is AppResult.Success -> persistAuthenticatedSession(mapped.data)
                is AppResult.Error -> {
                    if (mapped.code == 401 || mapped.code == 403) {
                        val current = _sessionState.value
                        val alreadyInvalidatedByRefresh = tokenStorage.getTokens() == null &&
                            current is AuthSessionState.Unauthenticated &&
                            !current.message.isNullOrBlank()
                        if (!alreadyInvalidatedByRefresh) {
                            clearLocalSession(mapped.message)
                        }
                    }
                    mapped
                }
            }
        } catch (throwable: Throwable) {
            errorMapper.mapException(throwable)
        }
    }

    override suspend fun logout(allDevices: Boolean): AppResult<Unit> {
        val refreshToken = tokenStorage.getRefreshToken()
        if (connectivityChecker.isOnline()) {
            try {
                apiService.logout(
                    LogoutRequestDto(
                        refreshToken = refreshToken,
                        allDevices = allDevices
                    )
                )
            } catch (_: Throwable) {
                // Always complete local logout even if remote revocation is unreachable.
            }
        }
        clearLocalSession(null)
        return AppResult.Success(Unit)
    }

    override fun onSessionInvalidated(reason: String) {
        tokenStorage.clearTokens()
        userLocalDataSource.setCurrentUserInMemory(null)
        _sessionState.value = AuthSessionState.Unauthenticated(reason)
    }

    override fun onSessionRefreshed(user: User) {
        userLocalDataSource.setCurrentUserInMemory(user)
        val current = _sessionState.value
        if (current is AuthSessionState.Authenticated) {
            _sessionState.value = AuthSessionState.Authenticated(
                user = user.copy(id = current.user.id),
                isOfflineSession = false
            )
        }
    }

    override fun clearSessionMessage() {
        val current = _sessionState.value
        if (current is AuthSessionState.Unauthenticated && current.message != null) {
            _sessionState.value = AuthSessionState.Unauthenticated(null)
        }
    }

    private suspend fun persistAuthenticatedSession(session: AuthSessionDto): AppResult.Success<User> {
        tokenStorage.saveTokens(
            AuthTokens(
                accessToken = session.accessToken,
                refreshToken = session.refreshToken
            )
        )
        tokenStorage.saveActiveUserServerId(session.user.id)
        val savedUser = userLocalDataSource.upsert(session.user.toDomain())
        _sessionState.value = AuthSessionState.Authenticated(
            user = savedUser,
            isOfflineSession = false
        )
        return AppResult.Success(savedUser)
    }

    private suspend fun clearLocalSession(reason: String?) {
        tokenStorage.clearTokens()
        userLocalDataSource.clearCurrentUser()
        _sessionState.value = AuthSessionState.Unauthenticated(reason)
    }
}
