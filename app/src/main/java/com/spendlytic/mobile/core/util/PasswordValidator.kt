package com.spendlytic.mobile.core.util

data class PasswordRuleResult(
    val isMinLength: Boolean,
    val hasLetter: Boolean,
    val hasNumber: Boolean,
    val hasSpecialChar: Boolean
) {
    val isValid: Boolean
        get() = isMinLength && hasLetter && hasNumber && hasSpecialChar
}

object PasswordValidator {
    const val MIN_LENGTH = 8
    private val emailRegex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun validate(password: String): PasswordRuleResult {
        val isMinLength = password.length >= MIN_LENGTH
        val hasLetter = password.any { it in 'A'..'Z' || it in 'a'..'z' }
        val hasNumber = password.any { it.isDigit() }
        val hasSpecialChar = password.any { !it.isLetterOrDigit() }
        return PasswordRuleResult(
            isMinLength = isMinLength,
            hasLetter = hasLetter,
            hasNumber = hasNumber,
            hasSpecialChar = hasSpecialChar
        )
    }

    fun isValidEmail(email: String): Boolean = emailRegex.matches(email.trim())
}
