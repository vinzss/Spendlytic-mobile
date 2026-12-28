package com.spendlytic.mobile.core.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordValidatorTest {
    @Test
    fun acceptsStrongPassword() {
        val res = PasswordValidator.validate("Spendlytic2026!")
        assertTrue(res.isValid)
        assertTrue(res.isMinLength)
        assertTrue(res.hasLetter)
        assertTrue(res.hasNumber)
        assertTrue(res.hasSpecialChar)
    }

    @Test
    fun rejectsWeakPasswords() {
        assertFalse(PasswordValidator.validate("Short1!").isValid)
        assertFalse(PasswordValidator.validate("NoNumber!").isValid)
        assertFalse(PasswordValidator.validate("NoSpecial123").isValid)
        assertFalse(PasswordValidator.validate("12345678!").isValid)
    }

    @Test
    fun validatesEmailFormat() {
        assertTrue(PasswordValidator.isValidEmail("mahasiswa@kampus.ac.id"))
        assertFalse(PasswordValidator.isValidEmail("invalid-email"))
    }
}
