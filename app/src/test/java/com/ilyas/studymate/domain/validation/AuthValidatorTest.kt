package com.ilyas.studymate.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthValidatorTest {
    @Test
    fun normalizesEmailPreservingDotsAndPlus() {
        assertEquals(
            "ilyas.pasha+pam@example.com",
            AuthValidator.normalizeEmail("  Ilyas.Pasha+PAM@Example.COM  ")
        )
    }

    @Test
    fun validatesLoginFields() {
        assertTrue(AuthValidator.validateLogin("student@example.com", "Password1").isEmpty())

        val missing = AuthValidator.validateLogin("", "")
        assertTrue(missing.containsKey("email"))
        assertTrue(missing.containsKey("password"))

        val invalidEmail = AuthValidator.validateLogin("not-an-email", "Password1")
        assertTrue(invalidEmail.containsKey("email"))
        assertEquals(1, invalidEmail.size)
    }

    @Test
    fun validatesRegistrationFieldsAndPasswordPolicy() {
        assertTrue(
            AuthValidator.validateRegistration(
                name = "Siti Rahma",
                email = "siti.rahma+test@university.ac.id",
                password = "Password123",
                confirmPassword = "Password123"
            ).isEmpty()
        )

        val shortName = AuthValidator.validateRegistration("A", "a@b.com", "Password1", "Password1")
        assertTrue(shortName.containsKey("name"))

        val weakPasswordNoDigit = AuthValidator.validateRegistration("Budi", "b@c.com", "PasswordOnly", "PasswordOnly")
        assertTrue(weakPasswordNoDigit.containsKey("password"))

        val weakPasswordNoLetter = AuthValidator.validateRegistration("Budi", "b@c.com", "12345678", "12345678")
        assertTrue(weakPasswordNoLetter.containsKey("password"))

        val mismatch = AuthValidator.validateRegistration("Budi", "b@c.com", "Password1", "Password2")
        assertTrue(mismatch.containsKey("confirmPassword"))
    }
}
