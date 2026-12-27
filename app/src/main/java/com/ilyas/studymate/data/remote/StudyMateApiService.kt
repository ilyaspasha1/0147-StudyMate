package com.ilyas.studymate.data.remote

import com.ilyas.studymate.data.remote.auth.AuthSessionDto
import com.ilyas.studymate.data.remote.auth.LoginRequestDto
import com.ilyas.studymate.data.remote.auth.LogoutRequestDto
import com.ilyas.studymate.data.remote.auth.LogoutResponseDto
import com.ilyas.studymate.data.remote.auth.RefreshTokenRequestDto
import com.ilyas.studymate.data.remote.auth.RegisterRequestDto
import com.ilyas.studymate.data.remote.auth.UserDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/**
 * Retrofit service interface for the StudyMate REST API.
 * Feature CRUDS and Admin endpoints will be added in subsequent phases.
 */
interface StudyMateApiService {
    @GET("health")
    suspend fun checkHealth(): Response<ApiResponse<HealthDto>>

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequestDto): Response<ApiResponse<AuthSessionDto>>

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequestDto): Response<ApiResponse<AuthSessionDto>>

    @POST("auth/refresh")
    suspend fun refresh(@Body request: RefreshTokenRequestDto): Response<ApiResponse<AuthSessionDto>>

    @POST("auth/logout")
    suspend fun logout(@Body request: LogoutRequestDto): Response<ApiResponse<LogoutResponseDto>>

    @GET("profile")
    suspend fun getProfile(): Response<ApiResponse<UserDto>>
}
