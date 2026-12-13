package com.amusic.data

import android.content.Context
import android.util.Base64
import com.amusic.core.common.LockType
import com.amusic.core.common.VaultCode
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

sealed interface Attempt {
    data object Right : Attempt
    data class Wrong(val failures: Int) : Attempt

    /** Too many wrong tries: nothing is checked until [untilMs]. */
    data class Waiting(val untilMs: Long) : Attempt
}

/** The vault's PIN or pattern. Only a salted hash is kept, and wrong tries are slowed down. */
@Singleton
class VaultLock @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("vault", Context.MODE_PRIVATE)

    val type: LockType?
        get() = prefs.getString("type", null)?.let { runCatching { LockType.valueOf(it) }.getOrNull() }
            ?.takeIf { prefs.contains("hash") }

    val isSet get() = type != null

    fun set(type: LockType, secret: String) {
        val salt = VaultCode.newSalt()
        prefs.edit()
            .putString("type", type.name)
            .putString("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("hash", VaultCode.hash(secret, salt))
            .putInt("failures", 0)
            .putLong("until", 0)
            .commit()
    }

    fun waitingUntil(now: Long = System.currentTimeMillis()): Long = prefs.getLong("until", 0).takeIf { it > now } ?: 0

    fun verify(secret: String, now: Long = System.currentTimeMillis()): Attempt {
        val until = waitingUntil(now)
        if (until > 0) return Attempt.Waiting(until)
        val salt = prefs.getString("salt", null)?.let { Base64.decode(it, Base64.NO_WRAP) }
        val hash = prefs.getString("hash", null)
        if (salt != null && hash != null && VaultCode.matches(secret, salt, hash)) {
            prefs.edit().putInt("failures", 0).putLong("until", 0).commit()
            return Attempt.Right
        }
        val failures = prefs.getInt("failures", 0) + 1
        val wait = VaultCode.lockoutMs(failures)
        prefs.edit().putInt("failures", failures).putLong("until", if (wait > 0) now + wait else 0).commit()
        return if (wait > 0) Attempt.Waiting(now + wait) else Attempt.Wrong(failures)
    }
}
