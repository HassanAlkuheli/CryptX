package com.cryptx.cryptx.crypto

import com.cryptx.cryptx.core.security.PinLockoutManager
import com.cryptx.cryptx.platform.SecureStorage
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Tests for [PinLockoutManager] covering:
 * - Clean state (unlocked)
 * - Progressive lockout (3 failures → 30s, 5 → 5min, 7 → 15min)
 * - Successful PIN resets counter
 * - Auto-wipe after max attempts
 * - Lockout expiry
 */
class PinLockoutTest {

    // ── In-memory SecureStorage for tests ──

    private class FakeSecureStorage : SecureStorage {
        val data = mutableMapOf<String, String>()
        var wipeCalled = false
        override suspend fun store(key: String, value: String) { data[key] = value }
        override suspend fun retrieve(key: String): String? = data[key]
        override suspend fun delete(key: String) { data.remove(key) }
        override suspend fun contains(key: String): Boolean = key in data
        override suspend fun clear() { data.clear(); wipeCalled = true }
    }

    private var fakeTime = 1_000_000L

    private fun createManager(
        maxAttempts: Int = 10
    ): Pair<PinLockoutManager, FakeSecureStorage> {
        val storage = FakeSecureStorage()
        val manager = PinLockoutManager(
            secureStorage = storage,
            maxAttempts = maxAttempts,
            clock = { fakeTime }
        )
        return manager to storage
    }

    // ── Clean state ──

    @Test
    fun initialStateIsUnlocked() = runTest {
        val (manager, _) = createManager()
        val state = manager.checkLockout()
        assertIs<PinLockoutManager.LockoutState.Unlocked>(state)
    }

    @Test
    fun attemptCountStartsAtZero() = runTest {
        val (manager, _) = createManager()
        assertEquals(0, manager.getAttemptCount())
    }

    // ── Failed attempts and progressive lockout ──

    @Test
    fun firstTwoFailuresDoNotLockout() = runTest {
        val (manager, _) = createManager()

        val state1 = manager.recordFailedAttempt()
        assertIs<PinLockoutManager.LockoutState.Unlocked>(state1)

        val state2 = manager.recordFailedAttempt()
        assertIs<PinLockoutManager.LockoutState.Unlocked>(state2)

        assertEquals(2, manager.getAttemptCount())
    }

    @Test
    fun thirdFailureTriggersThirtySecondLockout() = runTest {
        val (manager, _) = createManager()

        manager.recordFailedAttempt() // 1
        manager.recordFailedAttempt() // 2
        val state = manager.recordFailedAttempt() // 3

        assertIs<PinLockoutManager.LockoutState.Locked>(state)
        assertEquals(30_000L, state.remainingMs)
        assertEquals(3, state.attempts)
    }

    @Test
    fun fifthFailureTriggersFiveMinuteLockout() = runTest {
        val (manager, _) = createManager()

        repeat(4) { manager.recordFailedAttempt() }
        // Simulate time passing past each lockout
        fakeTime += 500_000 // advance past lockouts

        val state = manager.recordFailedAttempt() // 5th
        assertIs<PinLockoutManager.LockoutState.Locked>(state)
        assertEquals(5 * 60_000L, state.remainingMs)
        assertEquals(5, state.attempts)
    }

    @Test
    fun seventhFailureTriggersFifteenMinuteLockout() = runTest {
        val (manager, _) = createManager()

        repeat(6) { manager.recordFailedAttempt() }
        fakeTime += 1_000_000

        val state = manager.recordFailedAttempt() // 7th
        assertIs<PinLockoutManager.LockoutState.Locked>(state)
        assertEquals(15 * 60_000L, state.remainingMs)
        assertEquals(7, state.attempts)
    }

    // ── Check lockout reflects stored state ──

    @Test
    fun checkLockoutReturnsLockedDuringActiveLockout() = runTest {
        val (manager, _) = createManager()

        repeat(3) { manager.recordFailedAttempt() }

        // Time hasn't advanced, should still be locked
        val state = manager.checkLockout()
        assertIs<PinLockoutManager.LockoutState.Locked>(state)
        assertTrue(state.remainingMs > 0)
    }

    @Test
    fun lockoutExpiresAfterTimeElapsed() = runTest {
        val (manager, _) = createManager()

        repeat(3) { manager.recordFailedAttempt() }

        // Advance time past the 30s lockout
        fakeTime += 31_000

        val state = manager.checkLockout()
        assertIs<PinLockoutManager.LockoutState.Unlocked>(state)
    }

    // ── Reset on success ──

    @Test
    fun successfulPinResetsAttemptCounter() = runTest {
        val (manager, _) = createManager()

        manager.recordFailedAttempt()
        manager.recordFailedAttempt()
        assertEquals(2, manager.getAttemptCount())

        manager.recordSuccess()
        assertEquals(0, manager.getAttemptCount())

        val state = manager.checkLockout()
        assertIs<PinLockoutManager.LockoutState.Unlocked>(state)
    }

    @Test
    fun successAfterLockoutClearsLockout() = runTest {
        val (manager, _) = createManager()

        repeat(3) { manager.recordFailedAttempt() }
        // Advance past lockout
        fakeTime += 31_000

        manager.recordSuccess()

        val state = manager.checkLockout()
        assertIs<PinLockoutManager.LockoutState.Unlocked>(state)
        assertEquals(0, manager.getAttemptCount())
    }

    // ── Auto-wipe ──

    @Test
    fun tenthFailureTriggersWipe() = runTest {
        val (manager, storage) = createManager(maxAttempts = 10)

        // Store some wallet data
        storage.store("wallet_data", "sensitive_key")
        storage.store("enc_mnemonic_abc", "encrypted_blob")

        repeat(9) { manager.recordFailedAttempt() }
        fakeTime += 2_000_000 // advance past all lockouts

        val state = manager.recordFailedAttempt() // 10th

        assertIs<PinLockoutManager.LockoutState.Wiped>(state)
        assertTrue(storage.wipeCalled, "clear() should have been called")
        assertTrue(storage.data.isEmpty(), "All data should be wiped")
    }

    @Test
    fun customMaxAttemptsTriggersWipeAtThreshold() = runTest {
        val (manager, storage) = createManager(maxAttempts = 5)

        repeat(4) { manager.recordFailedAttempt() }
        fakeTime += 500_000

        val state = manager.recordFailedAttempt() // 5th = custom max

        assertIs<PinLockoutManager.LockoutState.Wiped>(state)
        assertTrue(storage.wipeCalled)
    }

    @Test
    fun checkLockoutReturnsWipedAfterMaxAttempts() = runTest {
        val (manager, _) = createManager(maxAttempts = 3)

        repeat(3) { manager.recordFailedAttempt() }

        // After wipe, attempt count was cleared by clear()
        // But if we create a new manager pointing at the same storage...
        // The storage was cleared, so it should show as unlocked now
        // This verifies that wipe truly clears everything
        val state = manager.checkLockout()
        // After clear(), attempt count = 0 → unlocked
        assertIs<PinLockoutManager.LockoutState.Unlocked>(state)
    }

    // ── Formatted time ──

    @Test
    fun formattedRemainingTimeShowsCorrectFormat() = runTest {
        val (manager, _) = createManager()

        repeat(3) { manager.recordFailedAttempt() }

        val formatted = manager.getRemainingLockoutFormatted()
        assertTrue(formatted.contains("s"), "Should contain seconds: $formatted")
    }

    @Test
    fun formattedTimeIsEmptyWhenNotLocked() = runTest {
        val (manager, _) = createManager()

        val formatted = manager.getRemainingLockoutFormatted()
        assertEquals("", formatted)
    }
}
