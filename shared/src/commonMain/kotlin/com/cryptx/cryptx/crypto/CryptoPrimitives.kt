package com.cryptx.cryptx.crypto

/**
 * Platform-specific cryptographic operations.
 * Uses expect/actual for secure random, SHA-256, SHA-512, HMAC, PBKDF2.
 */

/**
 * Generate cryptographically secure random bytes.
 */
expect fun secureRandomBytes(size: Int): ByteArray

/**
 * SHA-256 hash.
 */
expect fun sha256(input: ByteArray): ByteArray

/**
 * SHA-512 hash.
 */
expect fun sha512(input: ByteArray): ByteArray

/**
 * HMAC-SHA512.
 */
expect fun hmacSha512(key: ByteArray, data: ByteArray): ByteArray

/**
 * PBKDF2 with HMAC-SHA512.
 * Used for BIP-39 seed derivation and key encryption.
 */
expect fun pbkdf2Sha512(
    password: ByteArray,
    salt: ByteArray,
    iterations: Int,
    keyLengthBytes: Int
): ByteArray

/**
 * RIPEMD-160 hash (used in Bitcoin address derivation).
 */
expect fun ripemd160(input: ByteArray): ByteArray
