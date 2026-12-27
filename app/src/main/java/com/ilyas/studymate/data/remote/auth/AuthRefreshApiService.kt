package com.ilyas.studymate.data.remote.auth

import com.ilyas.studymate.data.remote.ApiResponse
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * Dedicated synchronous refresh contract used by OkHttp's Authenticator to avoid recursive
 * auth-header interception and coroutine suspension inside Authenticator.authenticate().
 */
interface AuthRefreshApiService {
    @POST("auth/refresh")
    fun refreshSync(@Body request: RefreshTokenRequestDto): Call<ApiResponse<AuthSessionDto>>
}
