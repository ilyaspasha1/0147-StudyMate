package com.ilyas.studymate.data.remote

import retrofit2.Response
import retrofit2.http.GET

/**
 * Retrofit service interface for the StudyMate REST API.
 * Feature and authentication endpoints will be added in subsequent phases.
 */
interface StudyMateApiService {
    @GET("health")
    suspend fun checkHealth(): Response<ApiResponse<HealthDto>>
}
