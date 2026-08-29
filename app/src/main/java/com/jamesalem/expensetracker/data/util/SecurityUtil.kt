package com.jamesalem.expensetracker.data.util

import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Cryptographic utility for securing the app-lock PIN.
 *
 * PINs are stretched with PBKDF2-HMAC so that the tiny keyspace of a 4-digit PIN is not
 * trivially brute-forced from a stolen database. Stored values are self-describing:
 *
 *   `pbkdf2$<algorithm>$<iterations>$<saltB64>$<hashB64>`
 *
 * Two legacy formats are still accepted so existing users are not locked out:
 * `<saltB64>$<sha256B64>` from the original single-round hashing, and a bare plaintext
 * PIN from before hashing existed. [needsUpgrade] reports those so callers can re-hash
 * after a successful unlock.
 */
object SecurityUtil {

    private const val SALT_BYTES = 16
    private const val PBKDF2_ITERATIONS = 120_000
    private const val PBKDF2_KEY_BITS = 256
    private const val PBKDF2_PREFIX = "pbkdf2"

    // PBKDF2WithHmacSHA256 only arrived in API 26; on the older devices this app still
    // supports we fall back to the SHA-1 variant, which has been present since API 10.
    // The algorithm is part of the stored value so verification always knows which ran.
    private const val ALGORITHM_SHA256 = "PBKDF2WithHmacSHA256"
    private const val ALGORITHM_SHA1 = "PBKDF2WithHmacSHA1"

    /**
     * Generates a secure random 16-byte salt encoded as Base64.
     */
    fun generateSalt(): String {
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES)
        random.nextBytes(salt)
        return Base64.getEncoder().encodeToString(salt)
    }

    /**
     * Derives a storable representation of [pin]. The returned string carries the
     * algorithm, iteration count and salt, so it can be verified by future versions
     * even after those parameters change.
     */
    fun hashPin(pin: String, salt: String = generateSalt()): String {
        val algorithm = try {
            SecretKeyFactory.getInstance(ALGORITHM_SHA256)
            ALGORITHM_SHA256
        } catch (e: NoSuchAlgorithmException) {
            ALGORITHM_SHA1
        }
        val hash = derive(pin, salt, algorithm, PBKDF2_ITERATIONS)
        return "$PBKDF2_PREFIX\$$algorithm\$$PBKDF2_ITERATIONS\$$salt\$$hash"
    }

    /**
     * Verifies an entered PIN against a stored value.
     *
     * Returns false when nothing is stored: an app lock with no PIN must stay locked
     * rather than accept any input. Input-shape rules (such as "PINs are four digits")
     * belong to the setup screen, not here.
     */
    fun verifyPin(enteredPin: String, storedHashOrPlain: String?): Boolean {
        if (storedHashOrPlain.isNullOrBlank()) return false
        if (enteredPin.isEmpty()) return false

        val parts = storedHashOrPlain.split("$")
        return when {
            parts.size == 5 && parts[0] == PBKDF2_PREFIX -> {
                val algorithm = parts[1]
                val iterations = parts[2].toIntOrNull() ?: return false
                val computed = runCatching { derive(enteredPin, parts[3], algorithm, iterations) }
                    .getOrNull() ?: return false
                constantTimeEquals(computed, parts[4])
            }
            parts.size == 2 -> constantTimeEquals(legacySha256(enteredPin, parts[0]), parts[1])
            else -> constantTimeEquals(enteredPin, storedHashOrPlain)
        }
    }

    /**
     * True when [storedHashOrPlain] holds a PIN in a weaker legacy format, so callers
     * can transparently re-hash it after the user next unlocks successfully.
     */
    fun needsUpgrade(storedHashOrPlain: String?): Boolean {
        if (storedHashOrPlain.isNullOrBlank()) return false
        val parts = storedHashOrPlain.split("$")
        if (parts.size != 5 || parts[0] != PBKDF2_PREFIX) return true
        return (parts[2].toIntOrNull() ?: 0) < PBKDF2_ITERATIONS
    }

    private fun derive(pin: String, salt: String, algorithm: String, iterations: Int): String {
        val spec = PBEKeySpec(pin.toCharArray(), saltBytes(salt), iterations, PBKDF2_KEY_BITS)
        try {
            val key = SecretKeyFactory.getInstance(algorithm).generateSecret(spec).encoded
            return Base64.getEncoder().encodeToString(key)
        } finally {
            spec.clearPassword()
        }
    }

    // Salts are stored Base64-encoded, but a hand-written or legacy value may not decode;
    // using its raw bytes still yields a stable, per-user salt.
    private fun saltBytes(salt: String): ByteArray =
        runCatching { Base64.getDecoder().decode(salt) }
            .getOrElse { salt.toByteArray(Charsets.UTF_8) }

    private fun legacySha256(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(digest.digest(pin.toByteArray(Charsets.UTF_8)))
    }

    private fun constantTimeEquals(a: String, b: String): Boolean =
        MessageDigest.isEqual(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))
}
