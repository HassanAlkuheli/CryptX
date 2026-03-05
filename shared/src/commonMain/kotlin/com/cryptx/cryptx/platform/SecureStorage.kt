package com.cryptx.cryptx.platform

/**
 * Platform-agnostic interface for secure key/data storage.
 *
 * Implementations:
 * - Android: Android Keystore + EncryptedSharedPreferences
 * - iOS: Keychain Services
 * - Test: In-memory map
 */
interface SecureStorage {
    /**
     * Store a string value under the given key.
     */
    suspend fun store(key: String, value: String)

    /**
     * Retrieve the string value for the given key, or null if not found.
     */
    suspend fun retrieve(key: String): String?

    /**
     * Delete the entry for the given key.
     */
    suspend fun delete(key: String)

    /**
     * Check if a key exists in storage.
     */
    suspend fun contains(key: String): Boolean

    /**
     * Delete all stored data.
     */
    suspend fun clear()
}
