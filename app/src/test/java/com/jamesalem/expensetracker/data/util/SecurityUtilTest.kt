package com.jamesalem.expensetracker.data.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest
import java.util.Base64

class SecurityUtilTest {

    @Test
    fun testPinHashingAndVerification() {
        val pin = "1234"
        val hash = SecurityUtil.hashPin(pin)

        assertNotEquals(pin, hash)

        // Verification success
        assertTrue(SecurityUtil.verifyPin("1234", hash))

        // Verification fail
        assertFalse(SecurityUtil.verifyPin("0000", hash))
        assertFalse(SecurityUtil.verifyPin("1235", hash))
    }

    @Test
    fun testStoredFormatIsSelfDescribing() {
        val parts = SecurityUtil.hashPin("1234").split("$")

        assertEquals(5, parts.size)
        assertEquals("pbkdf2", parts[0])
        assertTrue(parts[1].startsWith("PBKDF2WithHmac"))
        assertTrue((parts[2].toIntOrNull() ?: 0) >= 120_000)
    }

    @Test
    fun testEachHashUsesAFreshSalt() {
        assertNotEquals(SecurityUtil.hashPin("1234"), SecurityUtil.hashPin("1234"))
    }

    @Test
    fun testMissingPinNeverUnlocks() {
        // An app lock whose PIN went missing must stay locked, not admit any input.
        assertFalse(SecurityUtil.verifyPin("1234", null))
        assertFalse(SecurityUtil.verifyPin("1234", ""))
        assertFalse(SecurityUtil.verifyPin("1234", "   "))
        assertFalse(SecurityUtil.verifyPin("", null))
    }

    @Test
    fun testPinLengthIsNotAVerificationRule() {
        val hash = SecurityUtil.hashPin("123456")

        assertTrue(SecurityUtil.verifyPin("123456", hash))
        assertFalse(SecurityUtil.verifyPin("1234", hash))
    }

    @Test
    fun testLegacySha256PinStillVerifies() {
        val salt = SecurityUtil.generateSalt()
        val legacy = legacySha256Hash("5678", salt)

        assertTrue(SecurityUtil.verifyPin("5678", legacy))
        assertFalse(SecurityUtil.verifyPin("1234", legacy))
    }

    @Test
    fun testLegacyPlaintextPinFallback() {
        val legacyPin = "5678"

        assertTrue(SecurityUtil.verifyPin("5678", legacyPin))
        assertFalse(SecurityUtil.verifyPin("1234", legacyPin))
    }

    @Test
    fun testOnlyLegacyFormatsAreFlaggedForUpgrade() {
        assertFalse(SecurityUtil.needsUpgrade(SecurityUtil.hashPin("1234")))
        assertTrue(SecurityUtil.needsUpgrade(legacySha256Hash("1234", SecurityUtil.generateSalt())))
        assertTrue(SecurityUtil.needsUpgrade("1234"))
        assertFalse(SecurityUtil.needsUpgrade(null))
    }

    /** Reproduces the single-round format written by earlier builds. */
    private fun legacySha256Hash(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt.toByteArray(Charsets.UTF_8))
        val hash = Base64.getEncoder().encodeToString(digest.digest(pin.toByteArray(Charsets.UTF_8)))
        return "$salt\$$hash"
    }
}
