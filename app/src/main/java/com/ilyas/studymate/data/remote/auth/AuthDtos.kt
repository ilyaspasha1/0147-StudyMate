package com.ilyas.studymate.data.remote.auth

import com.ilyas.studymate.domain.model.AccountStatus
import com.ilyas.studymate.domain.model.User
import com.ilyas.studymate.domain.model.UserRole

/**
 * Request DTO for POST /api/auth/register.
 * Intentionally omits any role field; the backend always assigns STUDENT for public registration.
 */
data class RegisterRequestDto(
    val name: String,
    val email: String,
    val password: String
) {
    override fun toString(): String = "RegisterRequestDto(name=$name, email=$email, password=***)"
}

/**
 * Request DTO for POST /api/auth/login.
 */
data class LoginRequestDto(
    val email: String,
    val password: String
) {
    override fun toString(): String = "LoginRequestDto(email=$email, password=***)"
}

/**
 * Request DTO for POST /api/auth/refresh.
 */
data class RefreshTokenRequestDto(
    val refreshToken: String
) {
    override fun toString(): String = "RefreshTokenRequestDto(refreshToken=***)"
}

/**
 * Request DTO for POST /api/auth/logout.
 */
data class LogoutRequestDto(
    val refreshToken: String? = null,
    val allDevices: Boolean? = null
) {
    override fun toString(): String =
        "LogoutRequestDto(refreshToken=${if (refreshToken == null) "null" else "***"}, allDevices=$allDevices)"
}

/**
 * User DTO returned by authentication and /api/profile endpoints.
 */
data class UserDto(
    val id: Long,
    val name: String,
    val email: String,
    val role: String,
    val accountStatus: String,
    val createdAt: String? = null,
    val updatedAt: String? = null
)

/**
 * Session DTO returned by register, login, and refresh endpoints.
 */
data class AuthSessionDto(
    val user: UserDto,
    val accessToken: String,
    val refreshToken: String
) {
    override fun toString(): String =
        "AuthSessionDto(user=$user, accessToken=***, refreshToken=***)"
}

/**
 * Response DTO returned by POST /api/auth/logout.
 */
data class LogoutResponseDto(
    val revokedAll: Boolean
)

/**
 * Maps a remote [UserDto] to the local domain [User] model without password data.
 */
fun UserDto.toDomain(localId: Long = 0L): User = User(
    id = localId,
    serverId = id,
    name = name,
    email = email,
    role = UserRole.fromWireValue(role),
    accountStatus = AccountStatus.fromWireValue(accountStatus),
    createdAt = createdAt,
    updatedAt = updatedAt
)
