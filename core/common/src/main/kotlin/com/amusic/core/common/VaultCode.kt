package com.amusic.core.common

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class LockType { PIN, PATTERN }

/** Rules for the vault's lock, and how a secret is stored: never as given, only as a salted hash. */
object VaultCode {
    const val MIN_PIN = 4
    const val MAX_PIN = 8
    const val MIN_DOTS = 4
    private const val ITERATIONS = 120_000

    fun validPin(pin: String) = pin.length in MIN_PIN..MAX_PIN && pin.all { it in '0'..'9' }

    /** Dots are numbered 0..8 across the rows of a three by three grid. */
    fun validPattern(dots: List<Int>) =
        dots.size >= MIN_DOTS && dots.size == dots.toSet().size && dots.all { it in 0..8 }

    fun encodePattern(dots: List<Int>) = dots.joinToString("")

    fun newSalt(): ByteArray = ByteArray(16).also { SecureRandom().nextBytes(it) }

    fun hash(secret: String, salt: ByteArray): String {
        val spec = PBEKeySpec(secret.toCharArray(), salt, ITERATIONS, 256)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun matches(secret: String, salt: ByteArray, expected: String): Boolean =
        MessageDigest.isEqual(hash(secret, salt).toByteArray(), expected.toByteArray())

    /** Wrong tries in a row allowed before waiting: the first four are free, then 30 s, 1 min, 2 min… up to 15 min. */
    fun lockoutMs(failures: Int): Long {
        if (failures < 5) return 0
        val doublings = (failures - 5).coerceAtMost(5)
        return minOf(15 * 60_000L, 30_000L shl doublings)
    }
}
