package com.cryptx.cryptx.crypto.hd

import com.cryptx.cryptx.crypto.hmacSha512

/**
 * SLIP-0010 key derivation for Ed25519 curves (used by Solana).
 *
 * Unlike BIP-32 secp256k1 derivation, SLIP-0010 for Ed25519:
 * - Only supports hardened derivation
 * - Uses the private key directly (no curve point multiplication)
 * - Master key uses "ed25519 seed" as HMAC key
 *
 * Solana path: m/44'/501'/0'/0'
 *
 * Reference: https://github.com/satoshilabs/slips/blob/master/slip-0010.md
 */
object Slip0010Ed25519 {

    /**
     * Derive a master key from a BIP-39 seed for Ed25519.
     */
    fun masterKeyFromSeed(seed: ByteArray): Ed25519ExtendedKey {
        require(seed.size in 16..64) { "Seed must be 16-64 bytes" }
        val i = hmacSha512("ed25519 seed".encodeToByteArray(), seed)
        return Ed25519ExtendedKey(
            privateKey = i.copyOfRange(0, 32),
            chainCode = i.copyOfRange(32, 64),
            depth = 0
        )
    }

    /**
     * Derive a hardened child key. Ed25519 SLIP-0010 only supports hardened derivation.
     *
     * @param parent the parent key
     * @param index child index (will be OR'd with 0x80000000 for hardened)
     */
    fun deriveHardenedChild(parent: Ed25519ExtendedKey, index: Int): Ed25519ExtendedKey {
        val hardenedIndex = (index.toLong() or 0x80000000L).toInt()
        val data = ByteArray(1 + 32 + 4)
        data[0] = 0x00
        parent.privateKey.copyInto(data, 1)
        data[33] = (hardenedIndex ushr 24).toByte()
        data[34] = (hardenedIndex ushr 16).toByte()
        data[35] = (hardenedIndex ushr 8).toByte()
        data[36] = hardenedIndex.toByte()

        val i = hmacSha512(parent.chainCode, data)
        return Ed25519ExtendedKey(
            privateKey = i.copyOfRange(0, 32),
            chainCode = i.copyOfRange(32, 64),
            depth = parent.depth + 1
        )
    }

    /**
     * Derive a key along a path. All components must be hardened.
     *
     * @param master the master key
     * @param path e.g., "m/44'/501'/0'/0'"
     */
    fun derivePath(master: Ed25519ExtendedKey, path: String): Ed25519ExtendedKey {
        val parts = path.trim().split("/")
        val start = if (parts[0] == "m" || parts[0] == "M") 1 else 0

        var current = master
        for (i in start until parts.size) {
            val component = parts[i]
            require(component.endsWith("'") || component.endsWith("H")) {
                "Ed25519 SLIP-0010 only supports hardened derivation: $component"
            }
            val index = component.removeSuffix("'").removeSuffix("H").toInt()
            current = deriveHardenedChild(current, index)
        }
        return current
    }
}

/**
 * Extended key for Ed25519 (SLIP-0010).
 * The private key is the 32-byte Ed25519 seed.
 */
data class Ed25519ExtendedKey(
    val privateKey: ByteArray,
    val chainCode: ByteArray,
    val depth: Int
) {
    /**
     * Securely wipe key material.
     */
    fun wipe() {
        privateKey.fill(0)
        chainCode.fill(0)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Ed25519ExtendedKey) return false
        return privateKey.contentEquals(other.privateKey) &&
                chainCode.contentEquals(other.chainCode) &&
                depth == other.depth
    }

    override fun hashCode(): Int {
        var result = privateKey.contentHashCode()
        result = 31 * result + chainCode.contentHashCode()
        result = 31 * result + depth
        return result
    }
}
