package com.cryptx.cryptx.crypto.encryption

import com.cryptx.cryptx.crypto.pbkdf2Sha512
import com.cryptx.cryptx.crypto.secureRandomBytes

/**
 * AES-256-GCM encryption for securing wallet private keys.
 *
 * The encryption scheme:
 * 1. Derive a 256-bit encryption key from user's PIN using PBKDF2-SHA512
 * 2. Generate a random 12-byte IV (nonce) for each encryption
 * 3. Encrypt data using AES-256-GCM
 * 4. Store: salt (32 bytes) + IV (12 bytes) + ciphertext + tag (16 bytes)
 */
expect object AesGcm {
    /**
     * Encrypt data using AES-256-GCM.
     *
     * @param plaintext data to encrypt
     * @param key 32-byte encryption key
     * @param iv 12-byte initialization vector (generated if null)
     * @return IV (12 bytes) + ciphertext + GCM tag (16 bytes)
     */
    fun encrypt(plaintext: ByteArray, key: ByteArray, iv: ByteArray? = null): ByteArray

    /**
     * Decrypt AES-256-GCM encrypted data.
     *
     * @param ciphertext IV (12 bytes) + encrypted data + GCM tag (16 bytes)
     * @param key 32-byte encryption key
     * @return decrypted plaintext
     * @throws Exception if authentication fails (wrong key or tampered data)
     */
    fun decrypt(ciphertext: ByteArray, key: ByteArray): ByteArray
}

/**
 * High-level key encryption operations.
 *
 * Handles PIN-based key derivation and encryption/decryption of wallet data.
 */
object KeyEncryption {
    private const val PBKDF2_ITERATIONS = 600_000
    private const val SALT_LENGTH = 32
    private const val KEY_LENGTH = 32 // 256 bits

    /**
     * Encrypt sensitive data (e.g., mnemonic, private key) with a PIN.
     *
     * @param plaintext data to encrypt
     * @param pin user's PIN
     * @return encrypted blob: salt (32) + IV (12) + ciphertext + tag (16)
     */
    fun encryptWithPin(plaintext: ByteArray, pin: String): ByteArray {
        val salt = secureRandomBytes(SALT_LENGTH)
        val key = deriveKeyFromPin(pin, salt)

        try {
            val encrypted = AesGcm.encrypt(plaintext, key)
            return salt + encrypted
        } finally {
            key.fill(0)
        }
    }

    /**
     * Decrypt data that was encrypted with [encryptWithPin].
     *
     * @param encryptedBlob salt (32) + IV (12) + ciphertext + tag (16)
     * @param pin user's PIN
     * @return decrypted plaintext
     * @throws Exception if PIN is wrong or data is tampered
     */
    fun decryptWithPin(encryptedBlob: ByteArray, pin: String): ByteArray {
        require(encryptedBlob.size > SALT_LENGTH + 12 + 16) {
            "Encrypted data too short"
        }

        val salt = encryptedBlob.copyOfRange(0, SALT_LENGTH)
        val ciphertext = encryptedBlob.copyOfRange(SALT_LENGTH, encryptedBlob.size)
        val key = deriveKeyFromPin(pin, salt)

        try {
            return AesGcm.decrypt(ciphertext, key)
        } finally {
            key.fill(0)
        }
    }

    /**
     * Derive an encryption key from a PIN using PBKDF2-SHA512.
     */
    fun deriveKeyFromPin(pin: String, salt: ByteArray): ByteArray {
        return pbkdf2Sha512(
            password = pin.encodeToByteArray(),
            salt = salt,
            iterations = PBKDF2_ITERATIONS,
            keyLengthBytes = KEY_LENGTH
        )
    }
}
