package com.ilyas.studymate.data.remote

import com.ilyas.studymate.domain.model.AppResult
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

class NetworkInfrastructureTest {
    @Test
    fun normalizesBaseUrlWithTrailingSlash() {
        assertEquals(
            "http://10.0.2.2:3000/api/",
            ApiConfig.normalizeBaseUrl("http://10.0.2.2:3000/api")
        )
        assertEquals(
            "http://10.0.2.2:3000/api/",
            ApiConfig.normalizeBaseUrl("  http://10.0.2.2:3000/api/  ")
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsBlankBaseUrl() {
        ApiConfig.normalizeBaseUrl("   ")
    }

    @Test
    fun configuresRetrofitWithNormalizedBaseUrl() {
        val config = ApiConfig(baseUrl = "http://10.0.2.2:3000/api", enableDebugLogging = false)
        val client = NetworkClient(apiConfig = config)
        assertEquals("http://10.0.2.2:3000/api/", client.retrofit.baseUrl().toString())
        client.createService(StudyMateApiService::class.java)
    }

    @Test
    fun mapsSuccessfulApiResponseEnvelope() {
        val mapper = RemoteErrorMapper()
        val dto = HealthDto(status = "ok", service = "studymate-api", timestamp = "2026-12-27T00:00:00Z")
        val response = Response.success(
            ApiResponse(success = true, message = "StudyMate API is running", data = dto)
        )
        val result = mapper.mapApiResponse(response)
        assertTrue(result is AppResult.Success)
        assertEquals("studymate-api", (result as AppResult.Success).data.service)
    }

    @Test
    fun mapsValidationErrorResponseAndNetworkExceptions() {
        val mapper = RemoteErrorMapper()
        val errorJson = """{"success":false,"message":"Validation failed","errors":[{"field":"email","message":"Invalid email"}]}"""
        val errorResponse = Response.error<ApiResponse<HealthDto>>(
            400,
            errorJson.toResponseBody("application/json".toMediaType())
        )
        val mappedHttp = mapper.mapApiResponse(errorResponse)
        assertTrue(mappedHttp is AppResult.Error)
        mappedHttp as AppResult.Error
        assertEquals(400, mappedHttp.code)
        assertEquals("Validation failed", mappedHttp.message)
        assertEquals("Invalid email", mappedHttp.fieldErrors["email"])

        val timeout = mapper.mapException(SocketTimeoutException("timeout"))
        assertTrue(timeout.message.contains("timed out", ignoreCase = true))

        val io = mapper.mapException(IOException("reset"))
        assertTrue(io.message.contains("network error", ignoreCase = true))
    }
}
