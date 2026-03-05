package com.cryptx.cryptx.platform

/**
 * Platform-agnostic interface for biometric authentication.
 *
 * Implementations:
 * - Android: BiometricPrompt
 * - iOS: LocalAuthentication (Face ID / Touch ID)
 */
interface BiometricAuth {
    /**
     * Check if biometric authentication is available on this device.
     */
    fun isAvailable(): Boolean

    /**
     * Authenticate the user with biometrics.
     * Returns true if authentication succeeded, false otherwise.
     */
    suspend fun authenticate(reason: String): Result<Boolean>
}
