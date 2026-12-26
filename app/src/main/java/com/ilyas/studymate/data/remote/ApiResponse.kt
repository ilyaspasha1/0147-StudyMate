package com.ilyas.studymate.data.remote

/**
 * DTOs matching StudyMate API JSON response envelopes.
 */
data class ApiResponse<T>(
    val success: Boolean,
    val message: String,
    val data: T? = null,
    val meta: PaginationMeta? = null
)

data class PaginationMeta(
    val page: Int,
    val limit: Int,
    val total: Int,
    val totalPages: Int,
    val hasNextPage: Boolean,
    val hasPrevPage: Boolean
)

data class ApiErrorResponse(
    val success: Boolean = false,
    val message: String? = null,
    val errors: List<ValidationFieldError>? = null
)

data class ValidationFieldError(
    val field: String? = null,
    val message: String? = null
)

data class HealthDto(
    val status: String,
    val service: String,
    val timestamp: String
)
