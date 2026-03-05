package com.cryptx.cryptx.crypto

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.refTo
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.CoreCrypto.CC_SHA256
import platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH
import platform.CoreCrypto.CC_SHA512
import platform.CoreCrypto.CC_SHA512_DIGEST_LENGTH
import platform.CoreCrypto.CCHmac
import platform.CoreCrypto.CCKeyDerivationPBKDF
import platform.CoreCrypto.kCCHmacAlgSHA512
import platform.CoreCrypto.kCCPBKDF2
import platform.CoreCrypto.kCCPRFHmacAlgSHA512
import platform.Security.SecRandomCopyBytes
import platform.Security.kSecRandomDefault

@OptIn(ExperimentalForeignApi::class)
actual fun secureRandomBytes(size: Int): ByteArray {
    val bytes = ByteArray(size)
    bytes.usePinned { pinned ->
        SecRandomCopyBytes(kSecRandomDefault, size.toULong(), pinned.addressOf(0))
    }
    return bytes
}

@OptIn(ExperimentalForeignApi::class)
actual fun sha256(input: ByteArray): ByteArray {
    val result = ByteArray(CC_SHA256_DIGEST_LENGTH)
    input.usePinned { pinnedInput ->
        result.usePinned { pinnedResult ->
            CC_SHA256(pinnedInput.addressOf(0), input.size.toUInt(), pinnedResult.addressOf(0))
        }
    }
    return result
}

@OptIn(ExperimentalForeignApi::class)
actual fun sha512(input: ByteArray): ByteArray {
    val result = ByteArray(CC_SHA512_DIGEST_LENGTH)
    input.usePinned { pinnedInput ->
        result.usePinned { pinnedResult ->
            CC_SHA512(pinnedInput.addressOf(0), input.size.toUInt(), pinnedResult.addressOf(0))
        }
    }
    return result
}

@OptIn(ExperimentalForeignApi::class)
actual fun hmacSha512(key: ByteArray, data: ByteArray): ByteArray {
    val result = ByteArray(CC_SHA512_DIGEST_LENGTH)
    key.usePinned { pinnedKey ->
        data.usePinned { pinnedData ->
            result.usePinned { pinnedResult ->
                CCHmac(
                    kCCHmacAlgSHA512,
                    pinnedKey.addressOf(0),
                    key.size.toULong(),
                    pinnedData.addressOf(0),
                    data.size.toULong(),
                    pinnedResult.addressOf(0)
                )
            }
        }
    }
    return result
}

@OptIn(ExperimentalForeignApi::class)
actual fun pbkdf2Sha512(
    password: ByteArray,
    salt: ByteArray,
    iterations: Int,
    keyLengthBytes: Int
): ByteArray {
    val result = ByteArray(keyLengthBytes)
    val passwordString = password.decodeToString()
    password.usePinned { _ ->
        salt.usePinned { pinnedSalt ->
            result.usePinned { pinnedResult ->
                CCKeyDerivationPBKDF(
                    kCCPBKDF2,
                    passwordString,
                    passwordString.length.toULong(),
                    pinnedSalt.addressOf(0).reinterpret(),
                    salt.size.toULong(),
                    kCCPRFHmacAlgSHA512,
                    iterations.toUInt(),
                    pinnedResult.addressOf(0).reinterpret(),
                    keyLengthBytes.toULong()
                )
            }
        }
    }
    return result
}

actual fun ripemd160(input: ByteArray): ByteArray {
    return Ripemd160.hash(input)
}
