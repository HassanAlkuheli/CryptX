package com.cryptx.cryptx.core.util

/**
 * Extensions for hex encoding/decoding and other byte array utilities.
 */

private val HEX_CHARS = "0123456789abcdef".toCharArray()

fun ByteArray.toHexString(): String {
    val result = StringBuilder(size * 2)
    for (byte in this) {
        val i = byte.toInt()
        result.append(HEX_CHARS[(i shr 4) and 0x0F])
        result.append(HEX_CHARS[i and 0x0F])
    }
    return result.toString()
}

fun ByteArray.toHexStringWithPrefix(): String = "0x${toHexString()}"

fun String.hexToByteArray(): ByteArray {
    val hex = if (startsWith("0x") || startsWith("0X")) substring(2) else this
    check(hex.length % 2 == 0) { "Hex string must have an even length" }
    return ByteArray(hex.length / 2) { i ->
        val index = i * 2
        val high = hex[index].digitToInt(16)
        val low = hex[index + 1].digitToInt(16)
        ((high shl 4) or low).toByte()
    }
}

/**
 * Constant-time comparison to prevent timing attacks.
 */
fun ByteArray.secureEquals(other: ByteArray): Boolean {
    if (size != other.size) return false
    var result = 0
    for (i in indices) {
        result = result or (this[i].toInt() xor other[i].toInt())
    }
    return result == 0
}

/**
 * Zero out a byte array (for clearing sensitive data from memory).
 */
fun ByteArray.wipe() {
    fill(0)
}
