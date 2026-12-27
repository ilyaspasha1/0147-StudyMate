package com.ilyas.studymate.domain.validation

/**
 * Pure Kotlin authentication validation rules aligned with StudyMate backend validators.
 */
object AuthValidator {
    const val MIN_NAME_LENGTH = 2
    const val MAX_NAME_LENGTH = 120
    const val MAX_EMAIL_LENGTH = 191
    const val MIN_PASSWORD_LENGTH = 8
    const val MAX_PASSWORD_LENGTH = 128

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val LETTER_REGEX = Regex("[A-Za-z]")
    private val DIGIT_REGEX = Regex("\\d")

    /**
     * Trims and lowercases email without stripping dots or plus-addressing, matching backend email.js.
     */
    fun normalizeEmail(email: String): String = email.trim().lowercase()

    fun validateLogin(email: String, password: String): Map<String, String> {
        val errors = linkedMapOf<String, String>()
        val normalizedEmail = normalizeEmail(email)
        when {
            normalizedEmail.isEmpty() -> errors["email"] = "Email is required."
            !EMAIL_REGEX.matches(normalizedEmail) -> errors["email"] = "Must be a valid email address."
        }
        if (password.isEmpty()) {
            errors["password"] = "Password is required."
        }
        return errors
    }

    fun validateRegistration(
        name: String,
        email: String,
        password: String,
        confirmPassword: String
    ): Map<String, String> {
        val errors = linkedMapOf<String, String>()
        val trimmedName = name.trim()
        when {
            trimmedName.isEmpty() -> errors["name"] = "Name is required."
            trimmedName.length < MIN_NAME_LENGTH || trimmedName.length > MAX_NAME_LENGTH ->
                errors["name"] = "Name must be between $MIN_NAME_LENGTH and $MAX_NAME_LENGTH characters."
        }

        val normalizedEmail = normalizeEmail(email)
        when {
            normalizedEmail.isEmpty() -> errors["email"] = "Email is required."
            !EMAIL_REGEX.matches(normalizedEmail) -> errors["email"] = "Must be a valid email address."
            normalizedEmail.length > MAX_EMAIL_LENGTH ->
                errors["email"] = "Email must not exceed $MAX_EMAIL_LENGTH characters."
        }

        when {
            password.isEmpty() -> errors["password"] = "Password is required."
            password.length < MIN_PASSWORD_LENGTH || password.length > MAX_PASSWORD_LENGTH ->
                errors["password"] = "Password must be between $MIN_PASSWORD_LENGTH and $MAX_PASSWORD_LENGTH characters."
            !LETTER_REGEX.containsMatchIn(password) ->
                errors["password"] = "Password must contain at least one letter."
            !DIGIT_REGEX.containsMatchIn(password) ->
                errors["password"] = "Password must contain at least one number."
        }

        when {
            confirmPassword.isEmpty() -> errors["confirmPassword"] = "Please confirm your password."
            confirmPassword != password -> errors["confirmPassword"] = "Passwords do not match."
        }
        return errors
    }
}
