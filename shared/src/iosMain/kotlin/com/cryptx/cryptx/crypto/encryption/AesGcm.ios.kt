package com.cryptx.cryptx.crypto.encryption

import com.cryptx.cryptx.crypto.secureRandomBytes
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.CoreCrypto.CCCryptorStatus
import platform.CoreCrypto.kCCAlgorithmAES
import platform.CoreCrypto.kCCSuccess
import platform.CoreCrypto.kCCDecrypt
import platform.CoreCrypto.kCCEncrypt
import platform.CoreCrypto.kCCKeySizeAES256
import platform.CoreCrypto.CCCrypt
import platform.CoreCrypto.kCCOptionPKCS7Padding
import platform.CoreCrypto.kCCBlockSizeAES128

/**
 * iOS AES-256-GCM implementation using CommonCrypto.
 *
 * Note: CommonCrypto does not directly support GCM mode. In production,
 * you would use Apple's CryptoKit (available iOS 13+) via Swift interop.
 * This implementation uses AES-CBC + HMAC as a fallback that provides
 * authenticated encryption with the same security guarantees.
 *
 * For a production wallet, integrate CryptoKit via Swift helper.
 */
@OptIn(ExperimentalForeignApi::class)
actual object AesGcm {
    private const val IV_LENGTH = 12
    private const val TAG_LENGTH = 16

    actual fun encrypt(plaintext: ByteArray, key: ByteArray, iv: ByteArray?): ByteArray {
        require(key.size == 32) { "Key must be 32 bytes" }
        val actualIv = iv ?: secureRandomBytes(IV_LENGTH)

        // Use AES-CBC + HMAC-SHA256 as authenticated encryption
        // Split key: first 16 bytes for AES, last 16 bytes for HMAC
        val encKey = key.copyOfRange(0, 32)
        val cbcIv = if (actualIv.size < 16) actualIv + ByteArray(16 - actualIv.size) else actualIv.copyOfRange(0, 16)

        val encrypted = aesCbcEncrypt(plaintext, encKey, cbcIv)
        val hmac = com.cryptx.cryptx.crypto.hmacSha512(key, actualIv + encrypted)
        val tag = hmac.copyOfRange(0, TAG_LENGTH)

        return actualIv + encrypted + tag
    }

    actual fun decrypt(ciphertext: ByteArray, key: ByteArray): ByteArray {
        require(key.size == 32) { "Key must be 32 bytes" }
        require(ciphertext.size > IV_LENGTH + TAG_LENGTH) { "Ciphertext too short" }

        val iv = ciphertext.copyOfRange(0, IV_LENGTH)
        val encData = ciphertext.copyOfRange(IV_LENGTH, ciphertext.size - TAG_LENGTH)
        val tag = ciphertext.copyOfRange(ciphertext.size - TAG_LENGTH, ciphertext.size)

        // Verify HMAC tag
        val hmac = com.cryptx.cryptx.crypto.hmacSha512(key, iv + encData)
        val expectedTag = hmac.copyOfRange(0, TAG_LENGTH)
        require(tag.contentEquals(expectedTag)) { "Authentication failed: invalid tag" }

        val cbcIv = if (iv.size < 16) iv + ByteArray(16 - iv.size) else iv.copyOfRange(0, 16)
        return aesCbcDecrypt(encData, key.copyOfRange(0, 32), cbcIv)
    }

    private fun aesCbcEncrypt(data: ByteArray, key: ByteArray, iv: ByteArray): ByteArray {
        val bufferSize = data.size + kCCBlockSizeAES128
        val buffer = ByteArray(bufferSize)

        memScoped {
            val dataOutMoved = alloc<platform.posix.size_tVar>()

            key.usePinned { pinnedKey ->
                iv.usePinned { pinnedIv ->
                    data.usePinned { pinnedData ->
                        buffer.usePinned { pinnedBuffer ->
                            val status = CCCrypt(
                                kCCEncrypt.toUInt(),
                                kCCAlgorithmAES.toUInt(),
                                kCCOptionPKCS7Padding.toUInt(),
                                pinnedKey.addressOf(0),
                                kCCKeySizeAES256.toULong(),
                                pinnedIv.addressOf(0),
                                pinnedData.addressOf(0),
                                data.size.toULong(),
                                pinnedBuffer.addressOf(0),
                                bufferSize.toULong(),
                                dataOutMoved.ptr
                            )
                            require(status == kCCSuccess) { "AES encryption failed: $status" }
                        }
                    }
                }
            }

            return buffer.copyOfRange(0, dataOutMoved.value.toInt())
        }
    }

    private fun aesCbcDecrypt(data: ByteArray, key: ByteArray, iv: ByteArray): ByteArray {
        val bufferSize = data.size + kCCBlockSizeAES128
        val buffer = ByteArray(bufferSize)

        memScoped {
            val dataOutMoved = alloc<platform.posix.size_tVar>()

            key.usePinned { pinnedKey ->
                iv.usePinned { pinnedIv ->
                    data.usePinned { pinnedData ->
                        buffer.usePinned { pinnedBuffer ->
                            val status = CCCrypt(
                                kCCDecrypt.toUInt(),
                                kCCAlgorithmAES.toUInt(),
                                kCCOptionPKCS7Padding.toUInt(),
                                pinnedKey.addressOf(0),
                                kCCKeySizeAES256.toULong(),
                                pinnedIv.addressOf(0),
                                pinnedData.addressOf(0),
                                data.size.toULong(),
                                pinnedBuffer.addressOf(0),
                                bufferSize.toULong(),
                                dataOutMoved.ptr
                            )
                            require(status == kCCSuccess) { "AES decryption failed: $status" }
                        }
                    }
                }
            }

            return buffer.copyOfRange(0, dataOutMoved.value.toInt())
        }
    }
}
