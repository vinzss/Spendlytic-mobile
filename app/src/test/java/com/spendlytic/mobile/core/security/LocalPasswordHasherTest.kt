package com.spendlytic.mobile.core.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalPasswordHasherTest {

    @Test
    fun `hash produces unique salted outputs and verifies matching password`() {
        val raw = "Mahasiswa#2026"
        val hashA = LocalPasswordHasher.hash(raw)
        val hashB = LocalPasswordHasher.hash(raw)

        assertNotEquals(hashA, hashB)
        assertTrue(hashA.startsWith("pbkdf2_sha256\$120000\$"))
        assertTrue(LocalPasswordHasher.verify(raw, hashA))
        assertTrue(LocalPasswordHasher.verify(raw, hashB))
    }

    @Test
    fun `verify rejects wrong password and malformed hashes`() {
        val stored = LocalPasswordHasher.hash("Rahasia!99")

        assertFalse(LocalPasswordHasher.verify("Rahasia!98", stored))
        assertFalse(LocalPasswordHasher.verify("", stored))
        assertFalse(LocalPasswordHasher.verify("Rahasia!99", "invalid-hash-format"))
        assertFalse(LocalPasswordHasher.verify("Rahasia!99", "pbkdf2_sha256\$100\$abc\$def"))
    }
}
