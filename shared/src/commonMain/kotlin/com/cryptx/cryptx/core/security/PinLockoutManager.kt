package com.cryptx.cryptx.core.security

import com.cryptx.cryptx.platform.SecureStorage
import kotlinx.datetime.Clock

/**
 * Manages PIN attempt tracking with progressive lockout and auto-wipe.
 *
 * Lockout policy:
 * - 3 consecutive wrong PINs → 30s lockout
 * - 5 attempts → 5 min lockout
 * - 7 attempts → 15 min lockout
 * - 10 attempts → auto-wipe (clear all wallet data)
 *
 * State is persisted in [SecureStorage] so it survives app restarts.
 * A correct PIN (or explicit reset) clears the attempt counter.
 */
class PinLockoutManager(
    private val secureStorage: SecureStorage,
    private val maxAttempts: Int = MAX_ATTEMPTS_BEFORE_WIPE,
    private val clock: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) {

    companion object {
        const val MAX_ATTEMPTS_BEFORE_WIPE = 10

        private const val KEY_ATTEMPT_COUNT = "pin_lockout_attempt_count"
        private const val KEY_LAST_ATTEMPT_TIME = "pin_lockout_last_attempt_ms"
        private const val KEY_LOCKOUT_UNTIL = "pin_lockout_until_ms"

        // Lockout durations in milliseconds
        private const val LOCKOUT_30S = 30_000L
        private const val LOCKOUT_5M = 5 * 60_000L
        private const val LOCKOUT_15M = 15 * 60_000L
    }

    /**
     * Result of a lockout check or PIN attempt recording.
     */
    sealed class LockoutState {
        /** No lockout, free to attempt PIN. */
        data object Unlocked : LockoutState()

        /** Currently locked out. [remainingMs] until unlock. [attempts] so far. */
        data class Locked(val remainingMs: Long, val attempts: Int) : LockoutState()

        /** Maximum attempts reached. Wallet data should be wiped. */
        data object Wiped : LockoutState()
    }

    /**
     * Check current lockout status without recording an attempt.
     */
    suspend fun checkLockout(): LockoutState {
        val attempts = getAttemptCount()

        if (attempts >= maxAttempts) {
            return LockoutState.Wiped
        }

        val lockoutUntil = getLockoutUntil()
        if (lockoutUntil > 0) {
            val now = clock()
            val remaining = lockoutUntil - now
            if (remaining > 0) {
                return LockoutState.Locked(remaining, attempts)
            }
            // Lockout expired, clear it
            secureStorage.delete(KEY_LOCKOUT_UNTIL)
        }

        return LockoutState.Unlocked
    }

    /**
     * Record a failed PIN attempt. Returns the new lockout state.
     *
     * If [maxAttempts] is reached, returns [LockoutState.Wiped] and the
     * caller should trigger a full data wipe via [SecureStorage.clear].
     */
    suspend fun recordFailedAttempt(): LockoutState {
        val attempts = incrementAttemptCount()
        val now = clock()

        secureStorage.store(KEY_LAST_ATTEMPT_TIME, now.toString())

        if (attempts >= maxAttempts) {
            // Auto-wipe: clear all secure storage
            secureStorage.clear()
            return LockoutState.Wiped
        }

        // Calculate lockout duration based on attempt count
        val lockoutDuration = lockoutDurationForAttempt(attempts)
        if (lockoutDuration > 0) {
            val lockoutUntil = now + lockoutDuration
            secureStorage.store(KEY_LOCKOUT_UNTIL, lockoutUntil.toString())
            return LockoutState.Locked(lockoutDuration, attempts)
        }

        return LockoutState.Unlocked
    }

    /**
     * Record a successful PIN entry. Resets the attempt counter.
     */
    suspend fun recordSuccess() {
        secureStorage.delete(KEY_ATTEMPT_COUNT)
        secureStorage.delete(KEY_LAST_ATTEMPT_TIME)
        secureStorage.delete(KEY_LOCKOUT_UNTIL)
    }

    /**
     * Get the current number of failed attempts.
     */
    suspend fun getAttemptCount(): Int {
        return secureStorage.retrieve(KEY_ATTEMPT_COUNT)?.toIntOrNull() ?: 0
    }

    /**
     * Get the remaining lockout time in human-readable form.
     */
    suspend fun getRemainingLockoutFormatted(): String {
        val lockoutUntil = getLockoutUntil()
        if (lockoutUntil <= 0) return ""

        val now = clock()
        val remaining = lockoutUntil - now
        if (remaining <= 0) return ""

        val seconds = (remaining / 1000) % 60
        val minutes = (remaining / 60_000)

        return if (minutes > 0) {
            "${minutes}m ${seconds}s"
        } else {
            "${seconds}s"
        }
    }

    // ── Private helpers ──

    private suspend fun incrementAttemptCount(): Int {
        val current = getAttemptCount()
        val next = current + 1
        secureStorage.store(KEY_ATTEMPT_COUNT, next.toString())
        return next
    }

    private suspend fun getLockoutUntil(): Long {
        return secureStorage.retrieve(KEY_LOCKOUT_UNTIL)?.toLongOrNull() ?: 0L
    }

    /**
     * Progressive lockout schedule:
     * - Attempts 1-2: no lockout
     * - Attempt 3: 30 seconds
     * - Attempts 4-5: 5 minutes
     * - Attempts 6-9: 15 minutes
     * - Attempt 10+: wipe (handled in [recordFailedAttempt])
     */
    private fun lockoutDurationForAttempt(attempt: Int): Long {
        return when {
            attempt < 3 -> 0L
            attempt == 3 -> LOCKOUT_30S
            attempt <= 5 -> LOCKOUT_5M
            attempt < maxAttempts -> LOCKOUT_15M
            else -> 0L // wipe handled separately
        }
    }
}
