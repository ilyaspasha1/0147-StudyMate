package com.ilyas.studymate.data.local.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets
import java.util.Base64

class JwtTokenInspectorTest {
    private fun encodeSegment(json: String): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(json.toByteArray(StandardCharsets.UTF_8))

    private fun buildJwt(payloadJson: String): String =
        "${encodeSegment("""{"alg":"HS256","typ":"JWT"}""")}.${encodeSegment(payloadJson)}.signature"

    @Test
    fun authTokensToStringRedactsBothTokens() {
        val tokens = AuthTokens("access-token-raw", "refresh-token-raw")
        val str = tokens.toString()
        assertFalse(str.contains("access-token-raw"))
        assertFalse(str.contains("refresh-token-raw"))
    }

    @Test
    fun parsesValidJwtClaims() {
        val token = buildJwt("""{"sub":15,"role":"ADMIN","type":"access","exp":2000000000}""")
        val claims = JwtTokenInspector.parseClaims(token)
        assertNotNull(claims)
        assertEquals(15L, claims?.subjectUserId)
        assertEquals("ADMIN", claims?.role)
        assertEquals("access", claims?.type)
        assertEquals(2000000000L, claims?.expiresAtEpochSeconds)
    }

    @Test
    fun returnsNullForMalformedOrBlankToken() {
        assertNull(JwtTokenInspector.parseClaims(null))
        assertNull(JwtTokenInspector.parseClaims("   "))
        assertNull(JwtTokenInspector.parseClaims("not-a-jwt"))
        assertNull(JwtTokenInspector.parseClaims("aaa.!!!invalid!!!.ccc"))
    }

    @Test
    fun detectsExpiryAndLeewayAccurately() {
        val now = 1_700_000_000L
        val validToken = buildJwt("""{"sub":1,"type":"access","exp":${now + 120}}""")
        val expiringWithinLeeway = buildJwt("""{"sub":1,"type":"access","exp":${now + 20}}""")
        val expiredToken = buildJwt("""{"sub":1,"type":"access","exp":${now - 10}}""")
        val missingExpToken = buildJwt("""{"sub":1,"type":"access"}""")

        assertFalse(JwtTokenInspector.isExpired(validToken, nowEpochSeconds = now, leewaySeconds = 30))
        assertTrue(JwtTokenInspector.isExpired(expiringWithinLeeway, nowEpochSeconds = now, leewaySeconds = 30))
        assertTrue(JwtTokenInspector.isExpired(expiredToken, nowEpochSeconds = now, leewaySeconds = 30))
        assertTrue(JwtTokenInspector.isExpired(missingExpToken, nowEpochSeconds = now, leewaySeconds = 30))
        assertTrue(JwtTokenInspector.isExpired(null, nowEpochSeconds = now, leewaySeconds = 30))
    }
}
