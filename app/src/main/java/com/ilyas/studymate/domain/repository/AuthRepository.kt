package com.ilyas.studymate.domain.repository

import com.ilyas.studymate.domain.model.AppResult
import com.ilyas.studymate.domain.model.User
import kotlinx.coroutines.flow.StateFlow

/**
 * Global authentication session state observed by Navigation Compose and ViewModels.
 */
sealed interface AuthSessionState {
    data object Checking : AuthSessionState
    data class Unauthenticated(val message: String? = null) : AuthSessionState
    data class Authenticated(
        val user: User,
        val isOfflineSession: Boolean = false
    ) : AuthSessionState
}

/**
 * Coordinates authentication, token persistence, profile retrieval, and session restoration.
 */
interface AuthRepository {
    val sessionState: StateFlow<AuthSessionState>

    suspend fun restoreSession()
    suspend fun registerStudent(name: String, email: String, password: String): AppResult<User>
    suspend fun login(email: String, password: String): AppResult<User>
    suspend fun fetchProfile(): AppResult<User>
    suspend fun refreshSession(): AppResult<User>
    suspend fun logout(allDevices: Boolean = false): AppResult<Unit>
    fun onSessionInvalidated(reason: String)
    fun onSessionRefreshed(user: User)
    fun clearSessionMessage()
}
