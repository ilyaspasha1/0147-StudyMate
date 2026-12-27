package com.ilyas.studymate.ui.viewmodel

import com.ilyas.studymate.domain.model.AccountStatus
import com.ilyas.studymate.domain.model.AppResult
import com.ilyas.studymate.domain.model.User
import com.ilyas.studymate.domain.model.UserRole
import com.ilyas.studymate.domain.repository.AuthRepository
import com.ilyas.studymate.domain.repository.AuthSessionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeAuthRepository : AuthRepository {
    private val _session = MutableStateFlow<AuthSessionState>(AuthSessionState.Unauthenticated())
    override val sessionState: StateFlow<AuthSessionState> = _session.asStateFlow()

    var loginResult: AppResult<User> = AppResult.Error("Invalid email or password", code = 401)
    var registerResult: AppResult<User> = AppResult.Error(
        "Validation failed",
        code = 400,
        fieldErrors = mapOf("email" to "Email already registered")
    )
    var profileResult: AppResult<User> = AppResult.Error("Network error")
    var logoutCalled = false

    override suspend fun restoreSession() = Unit

    override suspend fun registerStudent(name: String, email: String, password: String): AppResult<User> {
        if (registerResult is AppResult.Success) {
            _session.value = AuthSessionState.Authenticated((registerResult as AppResult.Success).data)
        }
        return registerResult
    }

    override suspend fun login(email: String, password: String): AppResult<User> {
        if (loginResult is AppResult.Success) {
            _session.value = AuthSessionState.Authenticated((loginResult as AppResult.Success).data)
        }
        return loginResult
    }

    override suspend fun fetchProfile(): AppResult<User> {
        if (profileResult is AppResult.Success) {
            _session.value = AuthSessionState.Authenticated((profileResult as AppResult.Success).data)
        }
        return profileResult
    }

    override suspend fun refreshSession(): AppResult<User> = loginResult

    override suspend fun logout(allDevices: Boolean): AppResult<Unit> {
        logoutCalled = true
        _session.value = AuthSessionState.Unauthenticated()
        return AppResult.Success(Unit)
    }

    override fun onSessionInvalidated(reason: String) {
        _session.value = AuthSessionState.Unauthenticated(reason)
    }

    override fun onSessionRefreshed(user: User) {
        _session.value = AuthSessionState.Authenticated(user)
    }

    override fun clearSessionMessage() {
        if (_session.value is AuthSessionState.Unauthenticated) {
            _session.value = AuthSessionState.Unauthenticated(null)
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val studentUser = User(
        id = 1L,
        serverId = 10L,
        name = "Budi",
        email = "budi@example.com",
        role = UserRole.STUDENT,
        accountStatus = AccountStatus.ACTIVE
    )
    private val adminUser = User(
        id = 2L,
        serverId = 1L,
        name = "Admin",
        email = "admin@studymate.local",
        role = UserRole.ADMIN,
        accountStatus = AccountStatus.ACTIVE
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loginValidationPreventsNetworkCallAndSurfacesFieldErrors() {
        val repo = FakeAuthRepository()
        val vm = AuthViewModel(repo)

        vm.login("bad-email", "")
        assertFalse(vm.uiState.value.isLoading)
        assertTrue(vm.uiState.value.fieldErrors.containsKey("email"))
        assertTrue(vm.uiState.value.fieldErrors.containsKey("password"))

        vm.clearFieldError("email")
        assertFalse(vm.uiState.value.fieldErrors.containsKey("email"))
    }

    @Test
    fun loginSuccessUpdatesRoleSessionAndFailureSurfacesServerMessage() {
        val repo = FakeAuthRepository()
        val vm = AuthViewModel(repo)

        vm.login("student@example.com", "Password1")
        assertEquals("Invalid email or password", vm.uiState.value.errorMessage)
        assertTrue(vm.sessionState.value is AuthSessionState.Unauthenticated)

        repo.loginResult = AppResult.Success(adminUser)
        vm.login("admin@studymate.local", "AdminPass1")
        assertNull(vm.uiState.value.errorMessage)
        val authState = vm.sessionState.value as AuthSessionState.Authenticated
        assertEquals(UserRole.ADMIN, authState.user.role)
    }

    @Test
    fun registerSurfacesServerFieldErrorsAndSucceedsForStudent() {
        val repo = FakeAuthRepository()
        val vm = AuthViewModel(repo)

        vm.registerStudent("Budi", "budi@example.com", "Password1", "Password1")
        assertEquals("Email already registered", vm.uiState.value.fieldErrors["email"])

        repo.registerResult = AppResult.Success(studentUser)
        vm.registerStudent("Budi", "budi@example.com", "Password1", "Password1")
        assertTrue(vm.uiState.value.fieldErrors.isEmpty())
        assertEquals("Account created successfully.", vm.uiState.value.infoMessage)
        assertEquals(UserRole.STUDENT, (vm.sessionState.value as AuthSessionState.Authenticated).user.role)
    }

    @Test
    fun refreshProfileAndLogoutUpdateUiAndSessionState() {
        val repo = FakeAuthRepository()
        repo.loginResult = AppResult.Success(studentUser)
        val vm = AuthViewModel(repo)

        vm.login("budi@example.com", "Password1")
        repo.profileResult = AppResult.Success(studentUser.copy(name = "Budi Updated"))
        vm.refreshProfile()
        assertEquals("Profile refreshed.", vm.uiState.value.infoMessage)
        assertEquals("Budi Updated", (vm.sessionState.value as AuthSessionState.Authenticated).user.name)

        vm.logout()
        assertTrue(repo.logoutCalled)
        assertTrue(vm.sessionState.value is AuthSessionState.Unauthenticated)
        assertNull(vm.uiState.value.infoMessage)
    }
}
