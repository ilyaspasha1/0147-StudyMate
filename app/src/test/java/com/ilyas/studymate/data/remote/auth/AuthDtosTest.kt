package com.ilyas.studymate.data.remote.auth

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.ilyas.studymate.data.remote.ApiResponse
import com.ilyas.studymate.domain.model.AccountStatus
import com.ilyas.studymate.domain.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthDtosTest {
    private val gson = Gson()

    @Test
    fun registerRequestSerializesWithoutRoleField() {
        val dto = RegisterRequestDto(
            name = "Budi Santoso",
            email = "budi.santoso+pam@example.com",
            password = "Password123"
        )
        val jsonObject = JsonParser.parseString(gson.toJson(dto)).asJsonObject
        assertFalse(jsonObject.has("role"))
        assertEquals("Budi Santoso", jsonObject.get("name").asString)
        assertEquals("budi.santoso+pam@example.com", jsonObject.get("email").asString)
        assertEquals("Password123", jsonObject.get("password").asString)
    }

    @Test
    fun deserializesAuthSessionAndLogoutResponses() {
        val sessionJson = """
            {
              "success": true,
              "message": "Login successful",
              "data": {
                "user": {
                  "id": 42,
                  "name": "Admin User",
                  "email": "admin@studymate.local",
                  "role": "ADMIN",
                  "accountStatus": "ACTIVE",
                  "createdAt": "2026-12-27T01:00:00.000Z",
                  "updatedAt": "2026-12-27T02:00:00.000Z"
                },
                "accessToken": "access-jwt-secret",
                "refreshToken": "refresh-jwt-secret"
              }
            }
        """.trimIndent()

        val type = object : com.google.gson.reflect.TypeToken<ApiResponse<AuthSessionDto>>() {}.type
        val parsed = gson.fromJson<ApiResponse<AuthSessionDto>>(sessionJson, type)
        assertTrue(parsed.success)
        assertEquals(42L, parsed.data?.user?.id)
        assertEquals("ADMIN", parsed.data?.user?.role)
        assertEquals("access-jwt-secret", parsed.data?.accessToken)
        assertEquals("refresh-jwt-secret", parsed.data?.refreshToken)

        val logoutDto = gson.fromJson("""{"revokedAll":true}""", LogoutResponseDto::class.java)
        assertTrue(logoutDto.revokedAll)
    }

    @Test
    fun mapsUserDtoToDomainForStudentAndAdminStatuses() {
        val studentDto = UserDto(
            id = 7L,
            name = "Siti Aminah",
            email = "siti@example.com",
            role = "STUDENT",
            accountStatus = "ACTIVE",
            createdAt = "2026-12-01T00:00:00Z",
            updatedAt = "2026-12-02T00:00:00Z"
        )
        val student = studentDto.toDomain(localId = 11L)
        assertEquals(11L, student.id)
        assertEquals(7L, student.serverId)
        assertEquals(UserRole.STUDENT, student.role)
        assertEquals(AccountStatus.ACTIVE, student.accountStatus)

        val inactiveAdmin = studentDto.copy(
            id = 1L,
            role = "ADMIN",
            accountStatus = "INACTIVE"
        ).toDomain()
        assertEquals(0L, inactiveAdmin.id)
        assertEquals(1L, inactiveAdmin.serverId)
        assertEquals(UserRole.ADMIN, inactiveAdmin.role)
        assertEquals(AccountStatus.INACTIVE, inactiveAdmin.accountStatus)
    }

    @Test
    fun authDtosRedactSensitiveFieldsInToString() {
        val secretPassword = "SuperSecretPassword9"
        val secretAccess = "eyJaccess.payload.sig"
        val secretRefresh = "eyJrefresh.payload.sig"

        val registerStr = RegisterRequestDto("A", "a@b.com", secretPassword).toString()
        val loginStr = LoginRequestDto("a@b.com", secretPassword).toString()
        val refreshStr = RefreshTokenRequestDto(secretRefresh).toString()
        val logoutStr = LogoutRequestDto(secretRefresh, false).toString()
        val sessionStr = AuthSessionDto(
            user = UserDto(1L, "A", "a@b.com", "STUDENT", "ACTIVE"),
            accessToken = secretAccess,
            refreshToken = secretRefresh
        ).toString()

        assertFalse(registerStr.contains(secretPassword))
        assertFalse(loginStr.contains(secretPassword))
        assertFalse(refreshStr.contains(secretRefresh))
        assertFalse(logoutStr.contains(secretRefresh))
        assertFalse(sessionStr.contains(secretAccess))
        assertFalse(sessionStr.contains(secretRefresh))
    }
}
