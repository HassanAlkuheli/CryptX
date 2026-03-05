package com.cryptx.cryptx.crypto

/**
 * Pure Kotlin RIPEMD-160 implementation.
 * Used for Bitcoin address derivation: Hash160 = RIPEMD160(SHA256(pubkey)).
 *
 * This is shared across all platforms (commonMain) to avoid duplication.
 *
 * Reference: https://homes.esat.kuleuven.be/~bosMDselaers/ripemd160.html
 */
internal object Ripemd160 {
    private val KL = intArrayOf(0x00000000, 0x5A827999, 0x6ED9EBA1, 0x8F1BBCDC.toInt(), 0xA953FD4E.toInt())
    private val KR = intArrayOf(0x50A28BE6, 0x5C4DD124, 0x6D703EF3, 0x7A6D76E9, 0x00000000)

    private val RL = intArrayOf(
        0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15,
        7, 4, 13, 1, 10, 6, 15, 3, 12, 0, 9, 5, 2, 14, 11, 8,
        3, 10, 14, 4, 9, 15, 8, 1, 2, 7, 0, 6, 13, 11, 5, 12,
        1, 9, 11, 10, 0, 8, 12, 4, 13, 3, 7, 15, 14, 5, 6, 2,
        4, 0, 5, 9, 7, 12, 2, 10, 14, 1, 3, 8, 11, 6, 15, 13
    )

    private val RR = intArrayOf(
        5, 14, 7, 0, 9, 2, 11, 4, 13, 6, 15, 8, 1, 10, 3, 12,
        6, 11, 3, 7, 0, 13, 5, 10, 14, 15, 8, 12, 4, 9, 1, 2,
        15, 5, 1, 3, 7, 14, 6, 9, 11, 8, 12, 2, 10, 0, 4, 13,
        8, 6, 4, 1, 3, 11, 15, 0, 5, 12, 2, 13, 9, 7, 10, 14,
        12, 15, 10, 4, 1, 5, 8, 7, 6, 2, 13, 14, 0, 3, 9, 11
    )

    private val SL = intArrayOf(
        11, 14, 15, 12, 5, 8, 7, 9, 11, 13, 14, 15, 6, 7, 9, 8,
        7, 6, 8, 13, 11, 9, 7, 15, 7, 12, 15, 9, 11, 7, 13, 12,
        11, 13, 6, 7, 14, 9, 13, 15, 14, 8, 13, 6, 5, 12, 7, 5,
        11, 12, 14, 15, 14, 15, 9, 8, 9, 14, 5, 6, 8, 6, 5, 12,
        9, 15, 5, 11, 6, 8, 13, 12, 5, 12, 13, 14, 11, 8, 5, 6
    )

    private val SR = intArrayOf(
        8, 9, 9, 11, 13, 15, 15, 5, 7, 7, 8, 11, 14, 14, 12, 6,
        9, 13, 15, 7, 12, 8, 9, 11, 7, 7, 12, 7, 6, 15, 13, 11,
        9, 7, 15, 11, 8, 6, 6, 14, 12, 13, 5, 14, 13, 13, 7, 5,
        15, 5, 8, 11, 14, 14, 6, 14, 6, 9, 12, 9, 12, 5, 15, 8,
        8, 5, 12, 9, 12, 5, 14, 6, 8, 13, 6, 5, 15, 13, 11, 11
    )

    fun hash(input: ByteArray): ByteArray {
        val paddedMsg = pad(input)
        var h0 = 0x67452301
        var h1 = 0xEFCDAB89.toInt()
        var h2 = 0x98BADCFE.toInt()
        var h3 = 0x10325476
        var h4 = 0xC3D2E1F0.toInt()

        for (i in paddedMsg.indices step 64) {
            val x = IntArray(16)
            for (j in 0 until 16) {
                x[j] = (paddedMsg[i + j * 4].toInt() and 0xFF) or
                        ((paddedMsg[i + j * 4 + 1].toInt() and 0xFF) shl 8) or
                        ((paddedMsg[i + j * 4 + 2].toInt() and 0xFF) shl 16) or
                        ((paddedMsg[i + j * 4 + 3].toInt() and 0xFF) shl 24)
            }

            var al = h0; var bl = h1; var cl = h2; var dl = h3; var el = h4
            var ar = h0; var br = h1; var cr = h2; var dr = h3; var er = h4

            for (j in 0 until 80) {
                val round = j / 16
                var tl = al + f(round, bl, cl, dl) + x[RL[j]] + KL[round]
                tl = rotl(tl, SL[j]) + el
                al = el; el = dl; dl = rotl(cl, 10); cl = bl; bl = tl

                var tr = ar + f(4 - round, br, cr, dr) + x[RR[j]] + KR[round]
                tr = rotl(tr, SR[j]) + er
                ar = er; er = dr; dr = rotl(cr, 10); cr = br; br = tr
            }

            val t = h1 + cl + dr
            h1 = h2 + dl + er
            h2 = h3 + el + ar
            h3 = h4 + al + br
            h4 = h0 + bl + cr
            h0 = t
        }

        val result = ByteArray(20)
        encodeLe(h0, result, 0)
        encodeLe(h1, result, 4)
        encodeLe(h2, result, 8)
        encodeLe(h3, result, 12)
        encodeLe(h4, result, 16)
        return result
    }

    private fun f(j: Int, x: Int, y: Int, z: Int): Int = when (j) {
        0 -> x xor y xor z
        1 -> (x and y) or (x.inv() and z)
        2 -> (x or y.inv()) xor z
        3 -> (x and z) or (y and z.inv())
        4 -> x xor (y or z.inv())
        else -> throw IllegalArgumentException()
    }

    private fun rotl(x: Int, n: Int): Int = (x shl n) or (x ushr (32 - n))

    private fun pad(msg: ByteArray): ByteArray {
        val bitLen = msg.size.toLong() * 8
        val padLen = (55 - msg.size % 64 + 64) % 64 + 1
        val padded = ByteArray(msg.size + padLen + 8)
        msg.copyInto(padded)
        padded[msg.size] = 0x80.toByte()
        encodeLe64(bitLen, padded, padded.size - 8)
        return padded
    }

    private fun encodeLe(value: Int, dst: ByteArray, offset: Int) {
        dst[offset] = value.toByte()
        dst[offset + 1] = (value ushr 8).toByte()
        dst[offset + 2] = (value ushr 16).toByte()
        dst[offset + 3] = (value ushr 24).toByte()
    }

    private fun encodeLe64(value: Long, dst: ByteArray, offset: Int) {
        dst[offset] = value.toByte()
        dst[offset + 1] = (value ushr 8).toByte()
        dst[offset + 2] = (value ushr 16).toByte()
        dst[offset + 3] = (value ushr 24).toByte()
        dst[offset + 4] = (value ushr 32).toByte()
        dst[offset + 5] = (value ushr 40).toByte()
        dst[offset + 6] = (value ushr 48).toByte()
        dst[offset + 7] = (value ushr 56).toByte()
    }
}
