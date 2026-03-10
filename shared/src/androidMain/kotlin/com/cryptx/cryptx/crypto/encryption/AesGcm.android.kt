package com.cryptx.cryptx.crypto.encryption

import com.cryptx.cryptx.crypto.secureRandomBytes
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

actual object AesGcm {
    private const val GCM_TAG_LENGTH = 128 // bits
    private const val IV_LENGTH = 12 // bytes

    actual fun encrypt(plaintext: ByteArray, key: ByteArray, iv: ByteArray?): ByteArray {
        require(key.size == 32) { "Key must be 32 bytes" }
        val actualIv = iv ?: secureRandomBytes(IV_LENGTH)
        require(actualIv.size == IV_LENGTH) { "IV must be $IV_LENGTH bytes" }

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val keySpec = SecretKeySpec(key, "AES")
        val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH, actualIv)
        cipher.init(Cipher.ENCRYPT_MODE, keySpec, gcmSpec)

        val ciphertext = cipher.doFinal(plaintext)
        // Return: IV + ciphertext (which includes GCM tag appended by JCE)
        return actualIv + ciphertext
    }

    actual fun decrypt(ciphertext: ByteArray, key: ByteArray): ByteArray {
        require(key.size == 32) { "Key must be 32 bytes" }
        require(ciphertext.size > IV_LENGTH + 16) { "Ciphertext too short" }

        val iv = ciphertext.copyOfRange(0, IV_LENGTH)
        val encrypted = ciphertext.copyOfRange(IV_LENGTH, ciphertext.size)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val keySpec = SecretKeySpec(key, "AES")
        val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
        cipher.init(Cipher.DECRYPT_MODE, keySpec, gcmSpec)

        return cipher.doFinal(encrypted)
    }
}
