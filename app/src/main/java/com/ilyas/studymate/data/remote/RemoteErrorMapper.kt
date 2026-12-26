package com.ilyas.studymate.data.remote

import com.google.gson.Gson
import com.ilyas.studymate.domain.model.AppResult
import retrofit2.Response
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Maps Retrofit responses and transport exceptions into safe domain [AppResult] values.
 */
class RemoteErrorMapper(
    private val gson: Gson = Gson()
) {
    fun <T> mapApiResponse(response: Response<ApiResponse<T>>): AppResult<T> {
        if (response.isSuccessful) {
            val body = response.body()
            val data = body?.data
            return if (body != null && body.success && data != null) {
                AppResult.Success(data)
            } else {
                AppResult.Error(
                    message = body?.message?.takeIf { it.isNotBlank() }
                        ?: "Unexpected empty response from server.",
                    code = response.code()
                )
            }
        }
        return mapHttpError(response.code(), response.errorBody()?.string())
    }

    fun mapHttpError(code: Int, rawErrorBody: String?): AppResult.Error {
        val parsed = parseErrorBody(rawErrorBody)
        val fieldErrors = parsed?.errors
            ?.mapNotNull { item ->
                val field = item.field?.takeIf { it.isNotBlank() }
                val message = item.message?.takeIf { it.isNotBlank() }
                if (field != null && message != null) field to message else null
            }
            ?.toMap()
            .orEmpty()
        val message = parsed?.message?.takeIf { it.isNotBlank() }
            ?: defaultMessageForStatus(code)
        return AppResult.Error(
            message = message,
            code = code,
            fieldErrors = fieldErrors
        )
    }

    fun mapException(throwable: Throwable): AppResult.Error = when (throwable) {
        is SocketTimeoutException -> AppResult.Error(
            message = "The request timed out. Please try again.",
            cause = throwable
        )
        is UnknownHostException -> AppResult.Error(
            message = "Unable to reach the server. Check your connection and API URL.",
            cause = throwable
        )
        is ConnectException -> AppResult.Error(
            message = "Could not connect to the StudyMate API server.",
            cause = throwable
        )
        is IOException -> AppResult.Error(
            message = "A network error occurred. Your local data remains safe.",
            cause = throwable
        )
        else -> AppResult.Error(
            message = throwable.message?.takeIf { it.isNotBlank() }
                ?: "An unexpected error occurred.",
            cause = throwable
        )
    }

    private fun parseErrorBody(rawErrorBody: String?): ApiErrorResponse? {
        if (rawErrorBody.isNullOrBlank()) return null
        return try {
            gson.fromJson(rawErrorBody, ApiErrorResponse::class.java)
        } catch (_: Exception) {
            null
        }
    }

    private fun defaultMessageForStatus(code: Int): String = when (code) {
        400 -> "Invalid request."
        401 -> "Authentication required."
        403 -> "You do not have permission to perform this action."
        404 -> "The requested resource was not found."
        409 -> "This operation conflicts with existing data."
        in 500..599 -> "Server error. Please try again later."
        else -> "Request failed with status $code."
    }
}
