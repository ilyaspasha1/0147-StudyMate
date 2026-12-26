package com.ilyas.studymate.domain.model

/**
 * Unified result wrapper for local, remote, and repository operations.
 */
sealed class AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>()

    data class Error(
        val message: String,
        val code: Int? = null,
        val fieldErrors: Map<String, String> = emptyMap(),
        val cause: Throwable? = null
    ) : AppResult<Nothing>()

    val isSuccess: Boolean
        get() = this is Success

    val isError: Boolean
        get() = this is Error

    fun getOrNull(): T? = when (this) {
        is Success -> data
        is Error -> null
    }
}
