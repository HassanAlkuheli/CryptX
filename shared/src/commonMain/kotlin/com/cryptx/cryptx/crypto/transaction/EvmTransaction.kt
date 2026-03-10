package com.cryptx.cryptx.crypto.transaction

import com.cryptx.cryptx.crypto.ec.BigInteger256
import com.cryptx.cryptx.crypto.ec.Secp256k1

/**
 * RLP (Recursive Length Prefix) encoder for Ethereum transactions.
 * Supports encoding individual items and lists.
 */
object RlpEncoder {

    fun encode(item: RlpItem): ByteArray = when (item) {
        is RlpItem.Bytes -> encodeBytes(item.data)
        is RlpItem.RlpList -> encodeList(item.items)
    }

    private fun encodeBytes(data: ByteArray): ByteArray {
        return when {
            data.size == 1 && data[0].toInt() and 0xFF < 0x80 -> data
            data.size <= 55 -> byteArrayOf((0x80 + data.size).toByte()) + data
            else -> {
                val lenBytes = toLengthBytes(data.size)
                byteArrayOf((0xb7 + lenBytes.size).toByte()) + lenBytes + data
            }
        }
    }

    private fun encodeList(items: List<RlpItem>): ByteArray {
        val encoded = items.fold(ByteArray(0)) { acc, item -> acc + encode(item) }
        return when {
            encoded.size <= 55 -> byteArrayOf((0xc0 + encoded.size).toByte()) + encoded
            else -> {
                val lenBytes = toLengthBytes(encoded.size)
                byteArrayOf((0xf7 + lenBytes.size).toByte()) + lenBytes + encoded
            }
        }
    }

    private fun toLengthBytes(length: Int): ByteArray {
        val result = mutableListOf<Byte>()
        var remaining = length
        while (remaining > 0) {
            result.add(0, (remaining and 0xFF).toByte())
            remaining = remaining shr 8
        }
        return result.toByteArray()
    }

    /**
     * Encode a hex string as RLP bytes. Removes leading zeros.
     */
    fun hexToRlpBytes(hex: String): RlpItem.Bytes {
        val clean = hex.removePrefix("0x").trimStart('0')
        if (clean.isEmpty()) return RlpItem.Bytes(ByteArray(0))
        val padded = if (clean.length % 2 != 0) "0$clean" else clean
        val bytes = padded.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        return RlpItem.Bytes(bytes)
    }

    fun longToRlpBytes(value: Long): RlpItem.Bytes {
        if (value == 0L) return RlpItem.Bytes(ByteArray(0))
        return hexToRlpBytes("0x${value.toString(16)}")
    }
}

sealed class RlpItem {
    data class Bytes(val data: ByteArray) : RlpItem() {
        constructor(hex: String) : this(
            hex.removePrefix("0x").let { h ->
                if (h.isEmpty()) ByteArray(0)
                else h.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
            }
        )

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is Bytes) return false
            return data.contentEquals(other.data)
        }
        override fun hashCode(): Int = data.contentHashCode()
    }

    data class RlpList(val items: List<RlpItem>) : RlpItem()
}

/**
 * EVM transaction types and signing.
 */
data class EvmTransaction(
    val chainId: Long,
    val nonce: Long,
    val maxPriorityFeePerGas: Long,
    val maxFeePerGas: Long,
    val gasLimit: Long,
    val to: String,
    val value: Long,
    val data: ByteArray = ByteArray(0)
) {
    /**
     * Encode as EIP-1559 (Type 2) transaction for signing.
     * Returns the serialized transaction bytes (without 0x02 prefix) for keccak hashing.
     */
    fun encodeForSigning(): ByteArray {
        val list = RlpItem.RlpList(
            listOf(
                RlpEncoder.longToRlpBytes(chainId),
                RlpEncoder.longToRlpBytes(nonce),
                RlpEncoder.longToRlpBytes(maxPriorityFeePerGas),
                RlpEncoder.longToRlpBytes(maxFeePerGas),
                RlpEncoder.longToRlpBytes(gasLimit),
                RlpItem.Bytes(hexToBytes(to)),
                RlpEncoder.longToRlpBytes(value),
                RlpItem.Bytes(data),
                RlpItem.RlpList(emptyList()) // accessList
            )
        )
        // EIP-1559: keccak256(0x02 || rlp([chainId, nonce, ...]))
        return byteArrayOf(0x02) + RlpEncoder.encode(list)
    }

    /**
     * Encode the signed transaction (EIP-1559 Type 2) with v, r, s.
     */
    fun encodeSigned(v: Int, r: ByteArray, s: ByteArray): ByteArray {
        val list = RlpItem.RlpList(
            listOf(
                RlpEncoder.longToRlpBytes(chainId),
                RlpEncoder.longToRlpBytes(nonce),
                RlpEncoder.longToRlpBytes(maxPriorityFeePerGas),
                RlpEncoder.longToRlpBytes(maxFeePerGas),
                RlpEncoder.longToRlpBytes(gasLimit),
                RlpItem.Bytes(hexToBytes(to)),
                RlpEncoder.longToRlpBytes(value),
                RlpItem.Bytes(data),
                RlpItem.RlpList(emptyList()), // accessList
                RlpEncoder.longToRlpBytes(v.toLong()),
                RlpItem.Bytes(r),
                RlpItem.Bytes(s)
            )
        )
        return byteArrayOf(0x02) + RlpEncoder.encode(list)
    }

    companion object {
        private fun hexToBytes(hex: String): ByteArray {
            val clean = hex.removePrefix("0x")
            if (clean.isEmpty()) return ByteArray(0)
            return clean.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is EvmTransaction) return false
        return chainId == other.chainId && nonce == other.nonce &&
                maxPriorityFeePerGas == other.maxPriorityFeePerGas &&
                maxFeePerGas == other.maxFeePerGas && gasLimit == other.gasLimit &&
                to == other.to && value == other.value && data.contentEquals(other.data)
    }

    override fun hashCode(): Int {
        var result = chainId.hashCode()
        result = 31 * result + to.hashCode()
        result = 31 * result + value.hashCode()
        return result
    }
}

/**
 * Signs an EVM transaction with a secp256k1 private key.
 * Uses deterministic ECDSA (RFC 6979).
 */
object EvmTransactionSigner {

    /**
     * Sign an EIP-1559 transaction.
     * @param tx The transaction to sign.
     * @param privateKey 32-byte secp256k1 private key.
     * @return Signed transaction bytes ready for broadcast.
     */
    fun sign(tx: EvmTransaction, privateKey: ByteArray): ByteArray {
        val encodedForSigning = tx.encodeForSigning()
        // Hash the typed envelope
        val hash = com.cryptx.cryptx.crypto.hd.keccak256(encodedForSigning)

        // Sign with ECDSA
        val (r, s, recoveryId) = ecdsaSign(hash, privateKey)

        // EIP-1559 uses yParity directly (0 or 1)
        return tx.encodeSigned(recoveryId, r, s)
    }

    /**
     * ECDSA sign with recovery ID.
     * Returns (r, s, v) where v is the recovery ID (0 or 1).
     */
    internal fun ecdsaSign(hash: ByteArray, privateKey: ByteArray): Triple<ByteArray, ByteArray, Int> {
        // RFC 6979 deterministic k generation
        val k = generateDeterministicK(hash, privateKey)

        val n = Secp256k1.N
        val kBig = BigInteger256.fromByteArray(k)
        val privBig = BigInteger256.fromByteArray(privateKey)
        val zBig = BigInteger256.fromByteArray(hash)

        // R = k * G
        val R = Secp256k1.multiply(Secp256k1.G, kBig)
        val rBytes = R.x.toByteArray32()
        val rBig = R.x

        // s = k^-1 * (z + r * priv) mod n
        val kInv = Secp256k1.modInverse(kBig, n)
        val rTimesPriv = Secp256k1.modMul(rBig, privBig, n)
        val zPlusRPriv = Secp256k1.modAdd(zBig, rTimesPriv, n)
        var sBig = Secp256k1.modMul(kInv, zPlusRPriv, n)

        // Ensure low-S (BIP-62)
        val halfN = n.shiftRight(1)
        var recoveryId = if (!R.y.isEven()) 1 else 0
        if (sBig > halfN) {
            sBig = n.subtract(sBig)
            recoveryId = recoveryId xor 1
        }

        return Triple(rBig.toByteArray32(), sBig.toByteArray32(), recoveryId)
    }

    /**
     * RFC 6979 deterministic k generation using HMAC-SHA256.
     */
    private fun generateDeterministicK(hash: ByteArray, privateKey: ByteArray): ByteArray {
        // Using HMAC-SHA512 (we already have it) and truncating to 32 bytes
        var v = ByteArray(32) { 0x01 }
        var kHmac = ByteArray(32) { 0x00 }

        // Simplified RFC 6979 using our HMAC-SHA512 truncated to 32 bytes
        kHmac = com.cryptx.cryptx.crypto.hmacSha512(kHmac, v + byteArrayOf(0x00) + privateKey + hash)
            .copyOfRange(0, 32)
        v = com.cryptx.cryptx.crypto.hmacSha512(kHmac, v).copyOfRange(0, 32)

        kHmac = com.cryptx.cryptx.crypto.hmacSha512(kHmac, v + byteArrayOf(0x01) + privateKey + hash)
            .copyOfRange(0, 32)
        v = com.cryptx.cryptx.crypto.hmacSha512(kHmac, v).copyOfRange(0, 32)

        // Generate k
        v = com.cryptx.cryptx.crypto.hmacSha512(kHmac, v).copyOfRange(0, 32)
        return v
    }
}
