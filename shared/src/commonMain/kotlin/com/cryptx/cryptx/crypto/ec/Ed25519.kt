package com.cryptx.cryptx.crypto.ec

import com.cryptx.cryptx.crypto.sha512

/**
 * Pure Kotlin Ed25519 key derivation and signing.
 *
 * Uses the TweetNaCl algorithm adapted to Kotlin:
 * - Field elements (mod p = 2^255-19) in 16-limb radix-2^16 representation
 * - Montgomery ladder scalar multiplication
 * - Unified addition formula on extended twisted Edwards coordinates
 *
 * Implements publicKeyFromPrivate and sign per RFC 8032 §5.1.
 * Reference: RFC 8032 §5.1.5-5.1.6, TweetNaCl
 */
object Ed25519 {

    // ── Field element constants (16 limbs, radix 2^16, little-endian) ──

    /** d = -121665/121666 mod p */
    private val D = longArrayOf(
        0x78a3, 0x1359, 0x4dca, 0x75eb, 0xd8ab, 0x4141, 0x0a4d, 0x0070,
        0xe898, 0x7779, 0x4079, 0x8cc7, 0xfe73, 0x2b6f, 0x6cee, 0x5203
    )

    /** 2d mod p */
    private val D2 = longArrayOf(
        0xf159, 0x26b2, 0x9b94, 0xebd6, 0xb156, 0x8283, 0x149a, 0x00e0,
        0xd130, 0xeef3, 0x80f2, 0x198e, 0xfce7, 0x56df, 0xd9dc, 0x2406
    )

    /** Base point x-coordinate */
    private val GX = longArrayOf(
        0xd51a, 0x8f25, 0x2d60, 0xc956, 0xa7b2, 0x9525, 0xc760, 0x692c,
        0xdc5c, 0xfdd6, 0xe231, 0xc0a4, 0x53fe, 0xcd6e, 0x36d3, 0x2169
    )

    /** Base point y-coordinate = 4/5 mod p */
    private val GY = longArrayOf(
        0x6658, 0x6666, 0x6666, 0x6666, 0x6666, 0x6666, 0x6666, 0x6666,
        0x6666, 0x6666, 0x6666, 0x6666, 0x6666, 0x6666, 0x6666, 0x6666
    )

    // ── Public API ──────────────────────────────────────────────────

    /**
     * Derive a 32-byte Ed25519 public key from a 32-byte seed (private key).
     *
     * Per RFC 8032 §5.1.5:
     * 1. SHA-512(seed) → 64 bytes
     * 2. Clamp first 32 bytes → scalar s
     * 3. A = s * B (base-point multiplication)
     * 4. Encode A as 32 bytes
     */
    fun publicKeyFromPrivate(privateKey: ByteArray): ByteArray {
        require(privateKey.size == 32) { "Ed25519 private key must be 32 bytes" }

        val h = sha512(privateKey)

        // Clamp (RFC 8032 §5.1.5 step 2)
        h[0] = (h[0].toInt() and 248).toByte()
        h[31] = (h[31].toInt() and 127).toByte()
        h[31] = (h[31].toInt() or 64).toByte()

        val point = scalarBase(h.copyOfRange(0, 32))
        return packPoint(point)
    }

    /**
     * Sign a message using Ed25519.
     *
     * Per RFC 8032 §5.1.6:
     * 1. SHA-512(seed) → (az, prefix) where az[0..31] is clamped scalar, prefix[32..63]
     * 2. r = SHA-512(prefix || message) mod L
     * 3. R = r * B
     * 4. S = (r + SHA-512(R || A || message) * az) mod L
     * 5. Signature = R || S (64 bytes)
     *
     * @param message  The message bytes to sign.
     * @param privateKey  32-byte Ed25519 seed (private key).
     * @return 64-byte signature (R || S).
     */
    fun sign(message: ByteArray, privateKey: ByteArray): ByteArray {
        require(privateKey.size == 32) { "Ed25519 private key must be 32 bytes" }

        val h = sha512(privateKey)

        // Clamp the scalar (az)
        h[0] = (h[0].toInt() and 248).toByte()
        h[31] = (h[31].toInt() and 127).toByte()
        h[31] = (h[31].toInt() or 64).toByte()
        val az = h.copyOfRange(0, 32) // clamped scalar
        val prefix = h.copyOfRange(32, 64) // nonce prefix

        // Derive public key A = az * B
        val publicKey = packPoint(scalarBase(az))

        // r = SHA-512(prefix || message) mod L
        val rHash = sha512(prefix + message)
        val rReduced = reduceModL(rHash)

        // R = r * B
        val rPoint = scalarBase(rReduced)
        val rEncoded = packPoint(rPoint) // 32 bytes

        // k = SHA-512(R || A || message) mod L
        val kHash = sha512(rEncoded + publicKey + message)
        val kReduced = reduceModL(kHash)

        // S = (r + k * az) mod L
        val sBytes = scAddModL(rReduced, kReduced, az)

        // Signature = R (32 bytes) || S (32 bytes)
        return rEncoded + sBytes
    }

    // ── L (group order) arithmetic ──────────────────────────────────
    // L = 2^252 + 27742317777372353535851937790883648493

    /**
     * The group order L as byte array (little-endian).
     * L = 2^252 + 27742317777372353535851937790883648493
     */
    private val L = byteArrayOf(
        0xed.toByte(), 0xd3.toByte(), 0xf5.toByte(), 0x5c.toByte(),
        0x1a.toByte(), 0x63.toByte(), 0x12.toByte(), 0x58.toByte(),
        0xd6.toByte(), 0x9c.toByte(), 0xf7.toByte(), 0xa2.toByte(),
        0xde.toByte(), 0xf9.toByte(), 0xde.toByte(), 0x14.toByte(),
        0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x00.toByte(),
        0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x00.toByte(),
        0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x00.toByte(),
        0x00.toByte(), 0x00.toByte(), 0x00.toByte(), 0x10.toByte()
    )

    /**
     * Reduce a 64-byte hash modulo L to a 32-byte scalar (little-endian).
     * Direct implementation of Barrett/schoolbook reduction for Ed25519.
     */
    private fun reduceModL(input: ByteArray): ByteArray {
        val x = LongArray(64)
        for (i in 0 until 64) x[i] = (input[i].toLong() and 0xFF)

        // Schoolbook reduction mod L, ported from TweetNaCl
        for (i in 63 downTo 32) {
            var carry: Long = 0
            val j0 = i - 32
            val j1 = i - 12
            for (j in j0 until j1) {
                x[j] += carry - 16 * x[i] * (L[j - (i - 32)].toLong() and 0xFF)
                carry = (x[j] + 128) shr 8
                x[j] -= carry shl 8
            }
            x[j1] += carry
            x[i] = 0
        }

        var carry: Long = 0
        for (j in 0 until 32) {
            x[j] += carry - (x[31] shr 4) * (L[j].toLong() and 0xFF)
            carry = x[j] shr 8
            x[j] = x[j] and 0xFF
        }
        for (j in 0 until 32) {
            x[j] -= carry * (L[j].toLong() and 0xFF)
        }
        val result = ByteArray(32)
        for (i in 0 until 32) {
            x[i + 1] += x[i] shr 8
            result[i] = (x[i] and 0xFF).toByte()
        }
        return result
    }

    /**
     * Compute (a + b * c) mod L where a, b, c are 32-byte little-endian scalars.
     * Returns 32-byte result.
     */
    private fun scAddModL(a: ByteArray, b: ByteArray, c: ByteArray): ByteArray {
        // Compute a + b * c as 64-byte value, then reduce mod L
        val x = LongArray(64)

        // a
        for (i in 0 until 32) x[i] = (a[i].toLong() and 0xFF)

        // + b * c (schoolbook multiplication)
        for (i in 0 until 32) {
            for (j in 0 until 32) {
                x[i + j] += (b[i].toLong() and 0xFF) * (c[j].toLong() and 0xFF)
            }
        }

        // Reduce mod L
        for (i in 63 downTo 32) {
            var carry: Long = 0
            val j0 = i - 32
            val j1 = i - 12
            for (j in j0 until j1) {
                x[j] += carry - 16 * x[i] * (L[j - (i - 32)].toLong() and 0xFF)
                carry = (x[j] + 128) shr 8
                x[j] -= carry shl 8
            }
            x[j1] += carry
            x[i] = 0
        }

        var carry: Long = 0
        for (j in 0 until 32) {
            x[j] += carry - (x[31] shr 4) * (L[j].toLong() and 0xFF)
            carry = x[j] shr 8
            x[j] = x[j] and 0xFF
        }
        for (j in 0 until 32) {
            x[j] -= carry * (L[j].toLong() and 0xFF)
        }
        val result = ByteArray(32)
        for (i in 0 until 32) {
            x[i + 1] += x[i] shr 8
            result[i] = (x[i] and 0xFF).toByte()
        }
        return result
    }

    // ── Scalar multiplication ───────────────────────────────────────
    // Point = Array<LongArray>[4] → [X, Y, Z, T] in extended coordinates

    /** Compute scalar * B (base point). */
    private fun scalarBase(s: ByteArray): Array<LongArray> {
        val q = arrayOf(GX.copyOf(), GY.copyOf(), gf1(), feMultiply(GX, GY))
        return scalarMult(q, s)
    }

    /**
     * Montgomery ladder scalar multiplication (constant-time).
     * @param q base point [X, Y, Z, T]
     * @param s 32-byte scalar (little-endian)
     */
    private fun scalarMult(q: Array<LongArray>, s: ByteArray): Array<LongArray> {
        val p = arrayOf(gf0(), gf1(), gf1(), gf0()) // identity
        for (i in 255 downTo 0) {
            val b = ((s[i / 8].toInt() shr (i and 7)) and 1)
            cswap(p, q, b)
            pointAdd(q, p)  // q = q + p
            pointAdd(p, p)  // p = 2p (unified formula handles doubling)
            cswap(p, q, b)
        }
        return p
    }

    // ── Point operations ────────────────────────────────────────────

    /**
     * Unified point addition: first arg ← first arg + second arg.
     * Works for both distinct addition and doubling (complete formula).
     * Reference: Hisil–Wong–Carter–Dawson 2008, §3.1
     */
    private fun pointAdd(p: Array<LongArray>, q: Array<LongArray>) {
        val a = feMultiply(feSub(p[1], p[0]), feSub(q[1], q[0]))
        val b = feMultiply(feAdd(p[1], p[0]), feAdd(q[1], q[0]))
        val c = feMultiply(feMultiply(p[3], q[3]), D2)
        val zz = feMultiply(p[2], q[2])
        val d = feAdd(zz, zz)
        val e = feSub(b, a)
        val f = feSub(d, c)
        val g = feAdd(d, c)
        val hh = feAdd(b, a)
        feCopy(p[0], feMultiply(e, f))
        feCopy(p[1], feMultiply(hh, g))
        feCopy(p[2], feMultiply(g, f))
        feCopy(p[3], feMultiply(e, hh))
    }

    // ── Point encoding ──────────────────────────────────────────────

    /** Encode extended point as 32 bytes (compressed Edwards). */
    private fun packPoint(p: Array<LongArray>): ByteArray {
        val zi = feInverse(p[2])
        val tx = feMultiply(p[0], zi)
        val ty = feMultiply(p[1], zi)
        val r = pack25519(ty)
        r[31] = (r[31].toInt() xor (par25519(tx) shl 7)).toByte()
        return r
    }

    // ── Conditional swap (constant-time) ────────────────────────────

    private fun cswap(p: Array<LongArray>, q: Array<LongArray>, b: Int) {
        for (i in 0 until 4) sel25519(p[i], q[i], b)
    }

    private fun sel25519(p: LongArray, q: LongArray, b: Int) {
        // b=1 → c = all-ones (swap); b=0 → c = 0 (no swap)
        val c = (b - 1).toLong().inv()
        for (i in 0 until 16) {
            val t = c and (p[i] xor q[i])
            p[i] = p[i] xor t
            q[i] = q[i] xor t
        }
    }

    // ── Field arithmetic (mod p = 2^255 - 19, 16-limb radix 2^16) ──

    private fun gf0() = LongArray(16)
    private fun gf1() = LongArray(16).also { it[0] = 1 }

    private fun feCopy(dst: LongArray, src: LongArray) {
        for (i in 0 until 16) dst[i] = src[i]
    }

    private fun feAdd(a: LongArray, b: LongArray): LongArray {
        val o = LongArray(16)
        for (i in 0 until 16) o[i] = a[i] + b[i]
        return o
    }

    private fun feSub(a: LongArray, b: LongArray): LongArray {
        val o = LongArray(16)
        for (i in 0 until 16) o[i] = a[i] - b[i]
        return o
    }

    private fun feMultiply(a: LongArray, b: LongArray): LongArray {
        val t = LongArray(31)
        for (i in 0 until 16) {
            for (j in 0 until 16) {
                t[i + j] += a[i] * b[j]
            }
        }
        // Reduce: 2^256 ≡ 38 (mod p), so t[i+16] folds with factor 38
        for (i in 0 until 15) t[i] += 38 * t[i + 16]
        val o = LongArray(16)
        for (i in 0 until 16) o[i] = t[i]
        carry(o)
        carry(o)
        return o
    }

    private fun feSquare(a: LongArray) = feMultiply(a, a)

    /**
     * Carry propagation for 16-limb field elements.
     * Uses a bias of 2^16 to handle negative limbs correctly.
     */
    private fun carry(o: LongArray) {
        for (i in 0 until 16) {
            o[i] += (1L shl 16)
            val c = o[i] shr 16
            if (i < 15) {
                o[i + 1] += c - 1
            } else {
                // Wrap: 2^256 ≡ 38 (mod p)
                o[0] += 38 * (c - 1)
            }
            o[i] -= c shl 16
        }
    }

    /**
     * Field inversion: z^(p-2) mod p via repeated squaring.
     * p - 2 = 2^255 - 21 = binary all-ones except bits 2 and 4.
     */
    private fun feInverse(a: LongArray): LongArray {
        val c = a.copyOf()
        for (i in 253 downTo 0) {
            val sq = feSquare(c)
            feCopy(c, sq)
            if (i != 2 && i != 4) {
                val m = feMultiply(c, a)
                feCopy(c, m)
            }
        }
        return c
    }

    /**
     * Pack field element as 32 bytes (little-endian), fully reduced mod p.
     */
    private fun pack25519(n: LongArray): ByteArray {
        val t = n.copyOf()
        carry(t); carry(t); carry(t)
        // Conditional subtraction of p (twice for full reduction)
        for (j in 0 until 2) {
            val m = LongArray(16)
            m[0] = t[0] - 0xFFED
            for (i in 1 until 15) {
                m[i] = t[i] - 0xFFFF - ((m[i - 1] shr 16) and 1)
                m[i - 1] = m[i - 1] and 0xFFFF
            }
            m[15] = t[15] - 0x7FFF - ((m[14] shr 16) and 1)
            val b = ((m[15] shr 16) and 1).toInt()
            m[14] = m[14] and 0xFFFF
            sel25519(t, m, 1 - b)
        }
        val o = ByteArray(32)
        for (i in 0 until 16) {
            o[2 * i] = (t[i] and 0xFF).toByte()
            o[2 * i + 1] = ((t[i] shr 8) and 0xFF).toByte()
        }
        return o
    }

    /** Parity of field element (least significant bit). */
    private fun par25519(a: LongArray): Int {
        val d = pack25519(a)
        return d[0].toInt() and 1
    }
}
