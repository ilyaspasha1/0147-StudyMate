package com.ilyas.studymate.data.repository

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
import com.ilyas.studymate.domain.model.AppResult
import com.ilyas.studymate.domain.model.SyncStatus
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class OfflineFirstSupportTest {
    @Test
    fun resolvesConflictsUsingLatestValidIsoTimestampDefaultingToRemote() {
        assertEquals(
            ConflictResolution.USE_LOCAL,
            resolveTimestampConflict("2026-12-27T12:00:00Z", "2026-12-27T11:00:00Z")
        )
        assertEquals(
            ConflictResolution.USE_REMOTE,
            resolveTimestampConflict("2026-12-27T10:00:00Z", "2026-12-27T11:00:00Z")
        )
        assertEquals(
            ConflictResolution.USE_REMOTE,
            resolveTimestampConflict("2026-12-27T11:00:00Z", "2026-12-27T11:00:00Z")
        )
        assertEquals(
            ConflictResolution.USE_REMOTE,
            resolveTimestampConflict("not-a-timestamp", "2026-12-27T11:00:00Z")
        )
        assertEquals(
            ConflictResolution.USE_REMOTE,
            resolveTimestampConflict(null, "2026-12-27T11:00:00Z")
        )
    }

    @Test
    fun determinesPendingMutationStatusAndConnectivityFlag() {
        val offlineHelper = OfflineFirstRecordHelper(object : ConnectivityChecker {
            override fun isOnline(): Boolean = false
        })
        assertFalse(offlineHelper.canAttemptRemoteSync())
        assertEquals(SyncStatus.PENDING_CREATE, offlineHelper.pendingMutationStatus(hasServerId = false))
        assertEquals(SyncStatus.PENDING_UPDATE, offlineHelper.pendingMutationStatus(hasServerId = true))
    }

    @Test
    fun systemHealthRepositoryShortCircuitsWhenOffline() = runBlocking {
        var apiCalled = false
        val fakeService = object : StudyMateApiService {
            override suspend fun checkHealth(): Response<ApiResponse<HealthDto>> {
                apiCalled = true
                error("Should not be called while offline")
            }

            override suspend fun register(request: RegisterRequestDto): Response<ApiResponse<AuthSessionDto>> =
                error("Not used in this test")

            override suspend fun login(request: LoginRequestDto): Response<ApiResponse<AuthSessionDto>> =
                error("Not used in this test")

            override suspend fun refresh(request: RefreshTokenRequestDto): Response<ApiResponse<AuthSessionDto>> =
                error("Not used in this test")

            override suspend fun logout(request: LogoutRequestDto): Response<ApiResponse<LogoutResponseDto>> =
                error("Not used in this test")

            override suspend fun getProfile(): Response<ApiResponse<UserDto>> =
                error("Not used in this test")
        }
        val repo = SystemHealthRepository(
            apiService = fakeService,
            errorMapper = RemoteErrorMapper(),
            connectivityChecker = object : ConnectivityChecker {
                override fun isOnline(): Boolean = false
            }
        )
        val result = repo.checkHealth()
        assertFalse(apiCalled)
        assertTrue(result is AppResult.Error)
        assertTrue((result as AppResult.Error).message.contains("offline", ignoreCase = true))
    }
}
