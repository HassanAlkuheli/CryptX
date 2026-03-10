package com.cryptx.cryptx.crypto

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

actual fun secureRandomBytes(size: Int): ByteArray {
    val bytes = ByteArray(size)
    SecureRandom().nextBytes(bytes)
    return bytes
}

actual fun sha256(input: ByteArray): ByteArray {
    return MessageDigest.getInstance("SHA-256").digest(input)
}

actual fun sha512(input: ByteArray): ByteArray {
    return MessageDigest.getInstance("SHA-512").digest(input)
}

actual fun hmacSha512(key: ByteArray, data: ByteArray): ByteArray {
    val mac = Mac.getInstance("HmacSHA512")
    mac.init(SecretKeySpec(key, "HmacSHA512"))
    return mac.doFinal(data)
}

actual fun pbkdf2Sha512(
    password: ByteArray,
    salt: ByteArray,
    iterations: Int,
    keyLengthBytes: Int
): ByteArray {
    val spec = PBEKeySpec(
        String(password, Charsets.UTF_8).toCharArray(),
        salt,
        iterations,
        keyLengthBytes * 8
    )
    val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA512")
    return factory.generateSecret(spec).encoded
}

actual fun ripemd160(input: ByteArray): ByteArray {
    return Ripemd160.hash(input)
}
