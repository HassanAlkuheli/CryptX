package com.cryptx.cryptx.crypto.hd

import com.cryptx.cryptx.crypto.ec.Secp256k1
import com.cryptx.cryptx.crypto.hmacSha512

/**
 * BIP-32 Hierarchical Deterministic Key Derivation.
 *
 * Reference: https://github.com/bitcoin/bips/blob/master/bip-0032.mediawiki
 */
object HDKeyDerivation {

    private const val HARDENED_OFFSET = 0x80000000.toInt()

    /**
     * Derive a BIP-32 master key from a seed.
     *
     * @param seed 64-byte seed (from BIP-39 mnemonic)
     * @param hmacKey HMAC key, default "Bitcoin seed" per BIP-32
     * @return ExtendedKey containing the master private key and chain code
     */
    fun masterKeyFromSeed(seed: ByteArray, hmacKey: String = "Bitcoin seed"): ExtendedKey {
        require(seed.size in 16..64) { "Seed must be 16-64 bytes, got ${seed.size}" }

        val i = hmacSha512(hmacKey.encodeToByteArray(), seed)
        val privateKey = i.copyOfRange(0, 32)
        val chainCode = i.copyOfRange(32, 64)

        require(Secp256k1.isValidPrivateKey(privateKey)) {
            "Derived master key is invalid (extremely unlikely)"
        }

        return ExtendedKey(
            privateKey = privateKey,
            chainCode = chainCode,
            depth = 0,
            parentFingerprint = 0,
            childIndex = 0
        )
    }

    /**
     * Derive a child key from a parent key.
     *
     * @param parent the parent extended key
     * @param index child index (use [hardened] for hardened derivation)
     * @return the child extended key
     */
    fun deriveChild(parent: ExtendedKey, index: Int): ExtendedKey {
        val isHardened = index < 0 // Hardened indices are represented as negative (bit 31 set)
        val rawIndex = if (isHardened) index else index

        val data: ByteArray = if (isHardened || (rawIndex.toLong() and 0xFFFFFFFFL) >= 0x80000000L) {
            // Hardened: 0x00 + ser256(key) + ser32(index)
            ByteArray(1) + parent.privateKey + intToBytes(rawIndex)
        } else {
            // Normal: serP(point(key)) + ser32(index)
            val pubKey = Secp256k1.compressPublicKey(
                Secp256k1.publicKeyFromPrivate(parent.privateKey)
            )
            pubKey + intToBytes(rawIndex)
        }

        val i = hmacSha512(parent.chainCode, data)
        val il = i.copyOfRange(0, 32)
        val ir = i.copyOfRange(32, 64)

        val childKey = Secp256k1.addPrivateKeys(il, parent.privateKey)

        require(Secp256k1.isValidPrivateKey(childKey)) {
            "Derived child key is invalid - try next index"
        }

        // Parent fingerprint = first 4 bytes of HASH160(parent public key)
        val parentPubKey = Secp256k1.compressPublicKey(
            Secp256k1.publicKeyFromPrivate(parent.privateKey)
        )
        val fingerprint = hash160Fingerprint(parentPubKey)

        return ExtendedKey(
            privateKey = childKey,
            chainCode = ir,
            depth = parent.depth + 1,
            parentFingerprint = fingerprint,
            childIndex = rawIndex
        )
    }

    /**
     * Derive a key along a BIP-44 path.
     *
     * @param master the master extended key
     * @param path derivation path string like "m/44'/0'/0'/0/0"
     * @return the derived extended key
     */
    fun derivePath(master: ExtendedKey, path: String): ExtendedKey {
        val components = parsePath(path)
        var current = master
        for (index in components) {
            current = deriveChild(current, index)
        }
        return current
    }

    /**
     * Parse a BIP-32 derivation path string.
     *
     * @param path e.g., "m/44'/0'/0'/0/0"
     * @return list of child indices (hardened indices have bit 31 set)
     */
    fun parsePath(path: String): List<Int> {
        val parts = path.trim().split("/")
        val start = if (parts[0] == "m" || parts[0] == "M") 1 else 0

        return parts.subList(start, parts.size).map { component ->
            val isHardened = component.endsWith("'") || component.endsWith("H")
            val value = component.removeSuffix("'").removeSuffix("H").toInt()
            if (isHardened) {
                (value.toLong() or 0x80000000L).toInt()
            } else {
                value
            }
        }
    }

    /**
     * Convenience: hardened index value.
     */
    fun hardened(index: Int): Int = (index.toLong() or 0x80000000L).toInt()

    private fun intToBytes(value: Int): ByteArray {
        return byteArrayOf(
            (value ushr 24).toByte(),
            (value ushr 16).toByte(),
            (value ushr 8).toByte(),
            value.toByte()
        )
    }

    private fun hash160Fingerprint(pubKey: ByteArray): Int {
        val hash = com.cryptx.cryptx.crypto.ripemd160(
            com.cryptx.cryptx.crypto.sha256(pubKey)
        )
        return ((hash[0].toInt() and 0xFF) shl 24) or
                ((hash[1].toInt() and 0xFF) shl 16) or
                ((hash[2].toInt() and 0xFF) shl 8) or
                (hash[3].toInt() and 0xFF)
    }
}

/**
 * BIP-32 extended key containing a private key and chain code.
 */
data class ExtendedKey(
    val privateKey: ByteArray,
    val chainCode: ByteArray,
    val depth: Int,
    val parentFingerprint: Int,
    val childIndex: Int
) {
    /**
     * Get the compressed public key corresponding to this private key.
     */
    val publicKey: ByteArray
        get() = Secp256k1.compressPublicKey(Secp256k1.publicKeyFromPrivate(privateKey))

    /**
     * Get the uncompressed public key (65 bytes, 0x04 prefix).
     */
    val uncompressedPublicKey: ByteArray
        get() = Secp256k1.uncompressPublicKey(Secp256k1.publicKeyFromPrivate(privateKey))

    /**
     * Securely wipe the private key from memory.
     */
    fun wipe() {
        privateKey.fill(0)
        chainCode.fill(0)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ExtendedKey) return false
        return privateKey.contentEquals(other.privateKey) &&
                chainCode.contentEquals(other.chainCode) &&
                depth == other.depth &&
                parentFingerprint == other.parentFingerprint &&
                childIndex == other.childIndex
    }

    override fun hashCode(): Int {
        var result = privateKey.contentHashCode()
        result = 31 * result + chainCode.contentHashCode()
        result = 31 * result + depth
        result = 31 * result + parentFingerprint
        result = 31 * result + childIndex
        return result
    }
}
