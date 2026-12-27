package com.ilyas.studymate.data.local.auth

import com.google.gson.JsonParser
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.util.Base64

/**
 * Subset of non-sensitive JWT claims inspected client-side for session UX and proactive refresh.
 * Signature verification is always performed by the backend.
 */
data class JwtClaims(
    val subjectUserId: Long?,
    val role: String?,
    val type: String?,
    val expiresAtEpochSeconds: Long?
)

object JwtTokenInspector {
    private const val DEFAULT_LEEWAY_SECONDS = 30L

    fun parseClaims(token: String?): JwtClaims? {
        if (token.isNullOrBlank()) return null
        val parts = token.split('.')
        if (parts.size < 2 || parts[1].isBlank()) return null
        return try {
            val decodedBytes = Base64.getUrlDecoder().decode(parts[1])
            val payloadJson = String(decodedBytes, StandardCharsets.UTF_8)
            val obj = JsonParser.parseString(payloadJson).asJsonObject

            val subjectUserId = obj.get("sub")?.takeIf { it.isJsonPrimitive }?.asString?.toLongOrNull()
            val role = obj.get("role")?.takeIf { it.isJsonPrimitive }?.asString
            val type = obj.get("type")?.takeIf { it.isJsonPrimitive }?.asString
            val exp = obj.get("exp")?.takeIf { it.isJsonPrimitive }?.let { primitive ->
                try {
                    primitive.asLong
                } catch (_: NumberFormatException) {
                    null
                }
            }
            JwtClaims(
                subjectUserId = subjectUserId,
                role = role,
                type = type,
                expiresAtEpochSeconds = exp
            )
        } catch (_: Exception) {
            null
        }
    }

    fun isExpired(
        token: String?,
        nowEpochSeconds: Long = Instant.now().epochSecond,
        leewaySeconds: Long = DEFAULT_LEEWAY_SECONDS
    ): Boolean {
        val exp = parseClaims(token)?.expiresAtEpochSeconds ?: return true
        return exp <= nowEpochSeconds + leewaySeconds
    }
}
