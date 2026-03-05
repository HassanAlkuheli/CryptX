package com.cryptx.cryptx.core.security

/**
 * Cross-platform interface for device integrity checks.
 *
 * Implementations:
 * - Android: Checks for root (su binary, Supersu, Magisk, test-keys build)
 * - iOS: Checks for jailbreak (Cydia, suspicious paths, sandbox escapes)
 */
expect object DeviceSecurityChecker {
    /**
     * Returns true if the device appears to be rooted (Android) or jailbroken (iOS).
     * This is best-effort; determined attackers can bypass these checks.
     */
    fun isDeviceCompromised(): Boolean

    /**
     * Returns a human-readable description of findings, or empty string if clean.
     */
    fun compromiseDetails(): String
}
