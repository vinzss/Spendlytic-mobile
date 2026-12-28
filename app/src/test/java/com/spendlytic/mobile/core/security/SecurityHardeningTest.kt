package com.spendlytic.mobile.core.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityHardeningTest {
    @Test
    fun validatesJwtStructure() {
        val validJwt = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJ1c2VyLTEyMyJ9.dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"
        assertTrue(SecureTokenStorage.isPlausibleJwt(validJwt))
        assertFalse(SecureTokenStorage.isPlausibleJwt("not-a-jwt"))
        assertFalse(SecureTokenStorage.isPlausibleJwt("a.b.c"))
        assertFalse(SecureTokenStorage.isPlausibleJwt(""))
        assertFalse(SecureTokenStorage.isPlausibleJwt(null))
    }
}
