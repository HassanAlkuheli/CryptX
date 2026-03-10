package com.cryptx.cryptx.crypto.ec

/**
 * Pure Kotlin implementation of basic secp256k1 elliptic curve operations
 * needed for BIP-32 HD key derivation and ECDSA signing.
 *
 * This is a minimal implementation for key derivation. For production transaction
 * signing with full side-channel resistance, consider using platform native libraries.
 *
 * secp256k1 parameters:
 *   p  = FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEFFFFFC2F
 *   a  = 0
 *   b  = 7
 *   Gx = 79BE667EF9DCBBAC55A06295CE870B07029BFCDB2DCE28D959F2815B16F81798
 *   Gy = 483ADA7726A3C4655DA4FBFC0E1108A8FD17B448A68554199C47D08FFB10D4B8
 *   n  = FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEBAAEDCE6AF48A03BBFD25E8CD0364141
 */
object Secp256k1 {

    // Field prime
    val P = BigInteger256.fromHex("FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEFFFFFC2F")

    // Curve order
    val N = BigInteger256.fromHex("FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEBAAEDCE6AF48A03BBFD25E8CD0364141")

    // Generator point
    val G = ECPoint(
        x = BigInteger256.fromHex("79BE667EF9DCBBAC55A06295CE870B07029BFCDB2DCE28D959F2815B16F81798"),
        y = BigInteger256.fromHex("483ADA7726A3C4655DA4FBFC0E1108A8FD17B448A68554199C47D08FFB10D4B8")
    )

    /**
     * Validate that a private key is within the valid range [1, N-1].
     */
    fun isValidPrivateKey(key: ByteArray): Boolean {
        if (key.size != 32) return false
        val k = BigInteger256.fromByteArray(key)
        return !k.isZero() && k < N
    }

    /**
     * Derive the public key point from a private key scalar.
     * publicKey = privateKey * G
     */
    fun publicKeyFromPrivate(privateKey: ByteArray): ECPoint {
        require(privateKey.size == 32) { "Private key must be 32 bytes" }
        val k = BigInteger256.fromByteArray(privateKey)
        return multiply(G, k)
    }

    /**
     * Serialize a public key in compressed format (33 bytes).
     * 0x02 + X if Y is even, 0x03 + X if Y is odd.
     */
    fun compressPublicKey(point: ECPoint): ByteArray {
        val result = ByteArray(33)
        result[0] = if (point.y.isEven()) 0x02 else 0x03
        val xBytes = point.x.toByteArray32()
        xBytes.copyInto(result, 1)
        return result
    }

    /**
     * Serialize a public key in uncompressed format (65 bytes).
     * 0x04 + X + Y
     */
    fun uncompressPublicKey(point: ECPoint): ByteArray {
        val result = ByteArray(65)
        result[0] = 0x04
        point.x.toByteArray32().copyInto(result, 1)
        point.y.toByteArray32().copyInto(result, 33)
        return result
    }

    /**
     * Parse a compressed (33-byte) or uncompressed (65-byte) public key.
     */
    fun parsePublicKey(data: ByteArray): ECPoint {
        return when {
            data.size == 33 && (data[0] == 0x02.toByte() || data[0] == 0x03.toByte()) -> {
                val x = BigInteger256.fromByteArray(data.copyOfRange(1, 33))
                decompressPoint(x, data[0] == 0x03.toByte())
            }
            data.size == 65 && data[0] == 0x04.toByte() -> {
                ECPoint(
                    x = BigInteger256.fromByteArray(data.copyOfRange(1, 33)),
                    y = BigInteger256.fromByteArray(data.copyOfRange(33, 65))
                )
            }
            else -> throw IllegalArgumentException("Invalid public key format")
        }
    }

    /**
     * Decompress an x-coordinate to a full EC point.
     */
    private fun decompressPoint(x: BigInteger256, oddY: Boolean): ECPoint {
        // y² = x³ + 7 (mod p)
        val x3 = modMul(modMul(x, x, P), x, P)
        val y2 = modAdd(x3, BigInteger256.fromInt(7), P)
        val y = modSqrt(y2, P)
        return if (y.isEven() == oddY) {
            ECPoint(x, modSub(P, y, P))
        } else {
            ECPoint(x, y)
        }
    }

    // -- EC Point Operations --

    /**
     * Scalar multiplication: k * P using double-and-add.
     */
    fun multiply(point: ECPoint, scalar: BigInteger256): ECPoint {
        var result = ECPoint.INFINITY
        var current = point
        val bits = scalar.toBits()

        for (bit in bits.indices) {
            if (bits[bit]) {
                result = add(result, current)
            }
            current = double(current)
        }
        return result
    }

    /**
     * Point addition: P + Q
     */
    fun add(p1: ECPoint, p2: ECPoint): ECPoint {
        if (p1.isInfinity) return p2
        if (p2.isInfinity) return p1

        if (p1.x == p2.x) {
            return if (p1.y == p2.y) {
                double(p1)
            } else {
                ECPoint.INFINITY
            }
        }

        // λ = (y2 - y1) / (x2 - x1)
        val dy = modSub(p2.y, p1.y, P)
        val dx = modSub(p2.x, p1.x, P)
        val lambda = modMul(dy, modInverse(dx, P), P)

        // x3 = λ² - x1 - x2
        val x3 = modSub(modSub(modMul(lambda, lambda, P), p1.x, P), p2.x, P)
        // y3 = λ(x1 - x3) - y1
        val y3 = modSub(modMul(lambda, modSub(p1.x, x3, P), P), p1.y, P)

        return ECPoint(x3, y3)
    }

    /**
     * Point doubling: 2P
     */
    fun double(p: ECPoint): ECPoint {
        if (p.isInfinity) return p
        if (p.y.isZero()) return ECPoint.INFINITY

        // λ = (3x² + a) / (2y)  where a = 0 for secp256k1
        val three = BigInteger256.fromInt(3)
        val two = BigInteger256.fromInt(2)
        val x2 = modMul(p.x, p.x, P)
        val numerator = modMul(three, x2, P)
        val denominator = modMul(two, p.y, P)
        val lambda = modMul(numerator, modInverse(denominator, P), P)

        // x3 = λ² - 2x
        val x3 = modSub(modSub(modMul(lambda, lambda, P), p.x, P), p.x, P)
        // y3 = λ(x - x3) - y
        val y3 = modSub(modMul(lambda, modSub(p.x, x3, P), P), p.y, P)

        return ECPoint(x3, y3)
    }

    /**
     * Add a scalar to a private key modulo N.
     */
    fun addPrivateKeys(key1: ByteArray, key2: ByteArray): ByteArray {
        val a = BigInteger256.fromByteArray(key1)
        val b = BigInteger256.fromByteArray(key2)
        return modAdd(a, b, N).toByteArray32()
    }

    // -- Modular Arithmetic Helpers --

    fun modAdd(a: BigInteger256, b: BigInteger256, mod: BigInteger256): BigInteger256 {
        val sum = a.add(b)
        return if (sum >= mod) sum.subtract(mod) else sum
    }

    fun modSub(a: BigInteger256, b: BigInteger256, mod: BigInteger256): BigInteger256 {
        return if (a >= b) {
            val diff = a.subtract(b)
            if (diff >= mod) diff.subtract(mod) else diff
        } else {
            mod.subtract(b.subtract(a))
        }
    }

    fun modMul(a: BigInteger256, b: BigInteger256, mod: BigInteger256): BigInteger256 {
        return a.mulMod(b, mod)
    }

    fun modInverse(a: BigInteger256, mod: BigInteger256): BigInteger256 {
        // Fermat's little theorem: a^(p-2) mod p (p is prime)
        val exp = mod.subtract(BigInteger256.fromInt(2))
        return modPow(a, exp, mod)
    }

    fun modPow(base: BigInteger256, exp: BigInteger256, mod: BigInteger256): BigInteger256 {
        var result = BigInteger256.fromInt(1)
        var b = base
        val bits = exp.toBits()

        for (bit in bits.indices) {
            if (bits[bit]) {
                result = result.mulMod(b, mod)
            }
            b = b.mulMod(b, mod)
        }
        return result
    }

    fun modSqrt(a: BigInteger256, p: BigInteger256): BigInteger256 {
        // For secp256k1: p ≡ 3 (mod 4), so sqrt(a) = a^((p+1)/4) mod p
        val exp = p.add(BigInteger256.fromInt(1)).shiftRight(2)
        return modPow(a, exp, p)
    }
}

/**
 * Represents a point on the secp256k1 elliptic curve.
 */
data class ECPoint(
    val x: BigInteger256 = BigInteger256.ZERO,
    val y: BigInteger256 = BigInteger256.ZERO,
    val isInfinity: Boolean = false
) {
    companion object {
        val INFINITY = ECPoint(isInfinity = true)
    }
}

/**
 * Minimal 256-bit unsigned integer implementation for elliptic curve operations.
 *
 * Represented as 4 ULong values (little-endian: w[0] is least significant).
 */
class BigInteger256 private constructor(
    private val w: ULongArray // 4 x 64-bit words, little-endian
) : Comparable<BigInteger256> {

    init {
        require(w.size == 4)
    }

    companion object {
        val ZERO = BigInteger256(ulongArrayOf(0u, 0u, 0u, 0u))

        fun fromInt(value: Int): BigInteger256 {
            return BigInteger256(ulongArrayOf(value.toULong(), 0u, 0u, 0u))
        }

        fun fromByteArray(bytes: ByteArray): BigInteger256 {
            require(bytes.size <= 32) { "Byte array too large: ${bytes.size}" }
            val padded = if (bytes.size < 32) {
                ByteArray(32 - bytes.size) + bytes
            } else bytes

            val w = ULongArray(4)
            for (i in 0 until 4) {
                var v = 0uL
                for (j in 0 until 8) {
                    v = (v shl 8) or (padded[(3 - i) * 8 + j].toULong() and 0xFFu)
                }
                w[i] = v
            }
            return BigInteger256(w)
        }

        fun fromHex(hex: String): BigInteger256 {
            val clean = hex.removePrefix("0x").removePrefix("0X")
            val bytes = ByteArray(clean.length / 2) { i ->
                clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
            return fromByteArray(bytes)
        }
    }

    fun isZero(): Boolean = w[0] == 0uL && w[1] == 0uL && w[2] == 0uL && w[3] == 0uL

    fun isEven(): Boolean = (w[0] and 1uL) == 0uL

    fun toByteArray32(): ByteArray {
        val result = ByteArray(32)
        for (i in 0 until 4) {
            val v = w[3 - i]
            for (j in 0 until 8) {
                result[i * 8 + j] = ((v shr (56 - j * 8)) and 0xFFu).toByte()
            }
        }
        return result
    }

    /**
     * Get the value of bit at position `pos` (0 = LSB).
     */
    fun toBits(): BooleanArray {
        val bits = BooleanArray(256)
        for (i in 0 until 256) {
            val wordIdx = i / 64
            val bitIdx = i % 64
            bits[i] = ((w[wordIdx] shr bitIdx) and 1uL) == 1uL
        }
        return bits
    }

    fun add(other: BigInteger256): BigInteger256 {
        val r = ULongArray(4)
        var carry = 0uL
        for (i in 0 until 4) {
            val sum = w[i] + other.w[i] + carry
            r[i] = sum
            carry = if (sum < w[i] || (carry > 0uL && sum == w[i])) 1uL else {
                // Check overflow properly
                val a = w[i]
                val b = other.w[i]
                val s1 = a + b
                val c1 = if (s1 < a) 1uL else 0uL
                val s2 = s1 + carry
                val c2 = if (s2 < s1) 1uL else 0uL
                c1 + c2
            }
            // Simpler / correct carry calculation
            val a = w[i]
            val b = other.w[i]
            val s1 = a + b
            val c1: ULong = if (s1 < a) 1uL else 0uL
            val s2 = s1 + carry
            val c2: ULong = if (s2 < s1) 1uL else 0uL
            r[i] = s2
            carry = c1 + c2
        }
        return BigInteger256(r)
    }

    fun subtract(other: BigInteger256): BigInteger256 {
        val r = ULongArray(4)
        var borrow = 0uL
        for (i in 0 until 4) {
            val sub = w[i] - other.w[i] - borrow
            borrow = if (w[i] < other.w[i] + borrow) {
                // Handle the case where other.w[i] + borrow overflows
                if (other.w[i] == ULong.MAX_VALUE && borrow > 0uL) {
                    1uL
                } else if (w[i] < other.w[i] + borrow) {
                    1uL
                } else {
                    0uL
                }
            } else 0uL
            r[i] = sub
        }
        return BigInteger256(r)
    }

    fun shiftRight(n: Int): BigInteger256 {
        if (n == 0) return this
        val r = ULongArray(4)
        val wordShift = n / 64
        val bitShift = n % 64

        for (i in 0 until 4) {
            val srcIdx = i + wordShift
            if (srcIdx < 4) {
                r[i] = w[srcIdx] shr bitShift
                if (bitShift > 0 && srcIdx + 1 < 4) {
                    r[i] = r[i] or (w[srcIdx + 1] shl (64 - bitShift))
                }
            }
        }
        return BigInteger256(r)
    }

    /**
     * Modular multiplication using schoolbook method with 32-bit limbs
     * to avoid overflow.
     */
    fun mulMod(other: BigInteger256, mod: BigInteger256): BigInteger256 {
        // Use 32-bit limb multiplication to stay within ULong range
        val a = toLimbs32()
        val b = other.toLimbs32()
        val product = ULongArray(16) // 512-bit result in 32-bit limbs

        for (i in 0 until 8) {
            var carry = 0uL
            for (j in 0 until 8) {
                val v = product[i + j] + a[i] * b[j] + carry
                product[i + j] = v and 0xFFFFFFFFuL
                carry = v shr 32
            }
            product[i + 8] += carry
        }

        // Convert product to BigInteger and reduce mod p
        return from512BitLimbs(product).mod(mod)
    }

    private fun toLimbs32(): ULongArray {
        val limbs = ULongArray(8)
        for (i in 0 until 4) {
            limbs[i * 2] = w[i] and 0xFFFFFFFFuL
            limbs[i * 2 + 1] = w[i] shr 32
        }
        return limbs
    }

    override fun compareTo(other: BigInteger256): Int {
        for (i in 3 downTo 0) {
            if (w[i] != other.w[i]) {
                return if (w[i] > other.w[i]) 1 else -1
            }
        }
        return 0
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BigInteger256) return false
        return w.contentEquals(other.w)
    }

    override fun hashCode(): Int = w.contentHashCode()

    override fun toString(): String {
        return toByteArray32().joinToString("") {
            (it.toInt() and 0xFF).toString(16).padStart(2, '0')
        }
    }
}

/**
 * Reduce a 512-bit number (in 32-bit limbs) modulo a 256-bit modulus.
 */
private fun from512BitLimbs(limbs: ULongArray): BigInteger512 {
    return BigInteger512(limbs.copyOf(16))
}

/**
 * 512-bit integer for intermediate multiplication results.
 */
internal class BigInteger512(private val limbs: ULongArray) {
    init {
        require(limbs.size == 16)
    }

    fun mod(m: BigInteger256): BigInteger256 {
        // Binary reduction: shift-and-subtract
        val modLimbs = ULongArray(16)
        val mArr = m.toByteArray32()
        val mLimbs32 = ULongArray(8)
        for (i in 0 until 4) {
            val w64idx = i
            val b0 = (mArr[31 - i * 4].toLong() and 0xFF).toULong()
            val b1 = (mArr[30 - i * 4].toLong() and 0xFF).toULong()
            val b2 = (mArr[29 - i * 4].toLong() and 0xFF).toULong()
            val b3 = (mArr[28 - i * 4].toLong() and 0xFF).toULong()
            val lo = b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
            mLimbs32[i * 2] = lo

            if (28 - i * 4 >= 4) {
                val b4 = (mArr[27 - i * 4].toLong() and 0xFF).toULong()
                val b5 = (mArr[26 - i * 4].toLong() and 0xFF).toULong()
                val b6 = (mArr[25 - i * 4].toLong() and 0xFF).toULong()
                val b7 = (mArr[24 - i * 4].toLong() and 0xFF).toULong()
                mLimbs32[i * 2 + 1] = b4 or (b5 shl 8) or (b6 shl 16) or (b7 shl 24)
            }
        }

        // Simple approach: convert back to big-endian bytes and use Barrett-like reduction
        // For correctness, we'll use repeated subtraction with shifting
        var remainder = copyLimbs(limbs)

        // Find highest set bit
        val mBits = highBit(mLimbs32, 8)
        val rBits = highBit(remainder, 16)

        if (rBits < mBits) {
            // Already less than mod
            return limbs256(remainder)
        }

        // Align modulus to highest bit of remainder
        val shift = rBits - mBits
        var shifted = shiftLeft32(mLimbs32, 8, shift)

        for (i in shift downTo 0) {
            if (gte(remainder, shifted, 16)) {
                sub(remainder, shifted, 16)
            }
            shiftRight32InPlace(shifted, 16)
        }

        return limbs256(remainder)
    }

    private fun copyLimbs(src: ULongArray): ULongArray = src.copyOf()

    private fun highBit(limbs: ULongArray, size: Int): Int {
        for (i in size - 1 downTo 0) {
            if (limbs[i] != 0uL) {
                return i * 32 + (31 - limbs[i].countLeadingZeroBits32())
            }
        }
        return -1
    }

    private fun ULong.countLeadingZeroBits32(): Int {
        if (this == 0uL) return 32
        var n = 0
        var v = this and 0xFFFFFFFFuL
        if (v and 0xFFFF0000uL == 0uL) { n += 16; v = v shl 16 }
        if (v and 0xFF000000uL == 0uL) { n += 8; v = v shl 8 }
        if (v and 0xF0000000uL == 0uL) { n += 4; v = v shl 4 }
        if (v and 0xC0000000uL == 0uL) { n += 2; v = v shl 2 }
        if (v and 0x80000000uL == 0uL) { n += 1 }
        return n
    }

    private fun gte(a: ULongArray, b: ULongArray, size: Int): Boolean {
        for (i in size - 1 downTo 0) {
            if (a[i] > b[i]) return true
            if (a[i] < b[i]) return false
        }
        return true // equal
    }

    private fun sub(a: ULongArray, b: ULongArray, size: Int) {
        var borrow = 0uL
        for (i in 0 until size) {
            val diff = a[i] - b[i] - borrow
            borrow = if (a[i] < b[i] + borrow) 1uL else 0uL
            a[i] = diff and 0xFFFFFFFFuL
        }
    }

    private fun shiftLeft32(src: ULongArray, srcSize: Int, bits: Int): ULongArray {
        val result = ULongArray(16)
        val wordShift = bits / 32
        val bitShift = bits % 32

        for (i in 0 until srcSize) {
            val dstIdx = i + wordShift
            if (dstIdx < 16) {
                result[dstIdx] = result[dstIdx] or ((src[i] shl bitShift) and 0xFFFFFFFFuL)
                if (bitShift > 0 && dstIdx + 1 < 16) {
                    result[dstIdx + 1] = result[dstIdx + 1] or (src[i] shr (32 - bitShift))
                }
            }
        }
        return result
    }

    private fun shiftRight32InPlace(arr: ULongArray, size: Int) {
        for (i in 0 until size - 1) {
            arr[i] = ((arr[i] shr 1) or ((arr[i + 1] and 1uL) shl 31)) and 0xFFFFFFFFuL
        }
        arr[size - 1] = arr[size - 1] shr 1
    }

    private fun limbs256(limbs: ULongArray): BigInteger256 {
        val w = ULongArray(4)
        for (i in 0 until 4) {
            w[i] = (limbs[i * 2] and 0xFFFFFFFFuL) or ((limbs[i * 2 + 1] and 0xFFFFFFFFuL) shl 32)
        }
        return BigInteger256.fromByteArray(
            BigInteger256.fromInt(0).let { _ ->
                // Build from words directly
                val bytes = ByteArray(32)
                for (i in 0 until 4) {
                    val v = w[3 - i]
                    for (j in 0 until 8) {
                        bytes[i * 8 + j] = ((v shr (56 - j * 8)) and 0xFFu).toByte()
                    }
                }
                bytes
            }
        )
    }
}
