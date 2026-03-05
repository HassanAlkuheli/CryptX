package com.cryptx.cryptx.crypto.hd

import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.crypto.ripemd160
import com.cryptx.cryptx.crypto.sha256
import com.cryptx.cryptx.crypto.ec.Ed25519
import com.cryptx.cryptx.crypto.ec.Secp256k1
import com.cryptx.cryptx.core.util.toHexString

/**
 * BIP-44 multi-account hierarchy path definitions.
 *
 * Path format: m / purpose' / coin_type' / account' / change / address_index
 *
 * Coin types:
 *   BTC: 0 (mainnet), 1 (testnet)
 *   ETH: 60
 *   Polygon: 60 (same as ETH)
 *   BNB: 60 (same as ETH)
 *   SOL: 501
 */
object Bip44 {

    /**
     * Get the BIP-44 derivation path for a given chain.
     *
     * @param chain the blockchain
     * @param account account index (default 0)
     * @param change 0 for external (receive), 1 for internal (change)
     * @param addressIndex address index (default 0)
     */
    fun pathFor(
        chain: Chain,
        account: Int = 0,
        change: Int = 0,
        addressIndex: Int = 0
    ): String {
        return when (chain) {
            Chain.BITCOIN -> "m/44'/0'/$account'/$change/$addressIndex"
            Chain.BITCOIN_TESTNET -> "m/44'/1'/$account'/$change/$addressIndex"
            Chain.ETHEREUM, Chain.ETHEREUM_SEPOLIA, Chain.POLYGON, Chain.BNB_CHAIN ->
                "m/44'/60'/$account'/$change/$addressIndex"
            Chain.SOLANA, Chain.SOLANA_DEVNET ->
                "m/44'/501'/$account'/0'"
        }
    }

    /**
     * Derive a private key for a given chain from a BIP-39 seed.
     */
    fun deriveKeyForChain(
        seed: ByteArray,
        chain: Chain,
        account: Int = 0,
        addressIndex: Int = 0
    ): DerivedKey {
        val path = pathFor(chain, account, addressIndex = addressIndex)

        return when (chain) {
            Chain.SOLANA, Chain.SOLANA_DEVNET -> {
                val master = Slip0010Ed25519.masterKeyFromSeed(seed)
                val derived = Slip0010Ed25519.derivePath(master, path)
                master.wipe()
                DerivedKey(
                    privateKey = derived.privateKey,
                    chain = chain,
                    path = path,
                    keyType = KeyType.ED25519
                )
            }
            else -> {
                val master = HDKeyDerivation.masterKeyFromSeed(seed)
                val derived = HDKeyDerivation.derivePath(master, path)
                master.wipe()
                DerivedKey(
                    privateKey = derived.privateKey,
                    chain = chain,
                    path = path,
                    keyType = KeyType.SECP256K1,
                    publicKey = derived.publicKey,
                    uncompressedPublicKey = derived.uncompressedPublicKey
                )
            }
        }
    }

    /**
     * Derive the blockchain address from a derived key.
     */
    fun addressFromKey(derivedKey: DerivedKey): String {
        return when (derivedKey.chain) {
            Chain.BITCOIN, Chain.BITCOIN_TESTNET -> {
                // P2PKH: Base58Check(version + RIPEMD160(SHA256(compressed_pubkey)))
                val pubKeyHash = ripemd160(sha256(derivedKey.publicKey!!))
                val version = if (derivedKey.chain == Chain.BITCOIN) 0x00.toByte() else 0x6F.toByte()
                base58CheckEncode(byteArrayOf(version) + pubKeyHash)
            }
            Chain.ETHEREUM, Chain.ETHEREUM_SEPOLIA, Chain.POLYGON, Chain.BNB_CHAIN -> {
                // Ethereum address: last 20 bytes of Keccak-256(uncompressed_pubkey_without_prefix)
                val pubKeyNoPrefix = derivedKey.uncompressedPublicKey!!.copyOfRange(1, 65)
                val hash = keccak256(pubKeyNoPrefix)
                val addr = hash.copyOfRange(12, 32)
                "0x" + addr.toHexString()
            }
            Chain.SOLANA, Chain.SOLANA_DEVNET -> {
                // Solana uses Ed25519 public key directly as address (Base58)
                val pubKey = Ed25519.publicKeyFromPrivate(derivedKey.privateKey)
                base58Encode(pubKey)
            }
        }
    }
}

/**
 * A derived key with metadata about its chain and derivation path.
 */
data class DerivedKey(
    val privateKey: ByteArray,
    val chain: Chain,
    val path: String,
    val keyType: KeyType,
    val publicKey: ByteArray? = null,
    val uncompressedPublicKey: ByteArray? = null
) {
    fun wipe() {
        privateKey.fill(0)
        publicKey?.fill(0)
        uncompressedPublicKey?.fill(0)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DerivedKey) return false
        return privateKey.contentEquals(other.privateKey) && chain == other.chain && path == other.path
    }

    override fun hashCode(): Int {
        var result = privateKey.contentHashCode()
        result = 31 * result + chain.hashCode()
        result = 31 * result + path.hashCode()
        return result
    }
}

enum class KeyType {
    SECP256K1,
    ED25519
}

// -- Base58 Encoding --

private const val BASE58_ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"

/**
 * Base58Check encode (used for Bitcoin addresses).
 */
fun base58CheckEncode(payload: ByteArray): String {
    val checksum = sha256(sha256(payload))
    val data = payload + checksum.copyOfRange(0, 4)
    return base58Encode(data)
}

/**
 * Base58 encode a byte array.
 */
fun base58Encode(input: ByteArray): String {
    if (input.isEmpty()) return ""

    // Count leading zeros
    var leadingZeros = 0
    for (b in input) {
        if (b == 0.toByte()) leadingZeros++ else break
    }

    // Convert to base58
    val encoded = mutableListOf<Char>()
    var num = input.map { it.toInt() and 0xFF }

    while (num.isNotEmpty() && !(num.size == 1 && num[0] == 0)) {
        var carry = 0
        val next = mutableListOf<Int>()
        for (digit in num) {
            carry = carry * 256 + digit
            if (next.isNotEmpty() || carry / 58 > 0) {
                next.add(carry / 58)
            }
            carry %= 58
        }
        encoded.add(BASE58_ALPHABET[carry])
        num = next
    }

    // Add leading '1's for leading zero bytes
    repeat(leadingZeros) { encoded.add('1') }

    return encoded.reversed().joinToString("")
}

/**
 * Base58 decode a string.
 */
fun base58Decode(input: String): ByteArray {
    if (input.isEmpty()) return ByteArray(0)

    var leadingOnes = 0
    for (c in input) {
        if (c == '1') leadingOnes++ else break
    }

    val bytes = mutableListOf<Int>()
    for (c in input) {
        val digit = BASE58_ALPHABET.indexOf(c)
        require(digit >= 0) { "Invalid Base58 character: $c" }

        var carry = digit
        for (i in bytes.indices) {
            carry += bytes[i] * 58
            bytes[i] = carry and 0xFF
            carry = carry shr 8
        }
        while (carry > 0) {
            bytes.add(carry and 0xFF)
            carry = carry shr 8
        }
    }

    val result = ByteArray(leadingOnes + bytes.size)
    // Leading zeros
    for (i in 0 until leadingOnes) result[i] = 0
    // Reversed bytes
    for (i in bytes.indices) {
        result[leadingOnes + i] = bytes[bytes.size - 1 - i].toByte()
    }

    return result
}

// -- Keccak-256 (needed for Ethereum addresses) --

/**
 * Keccak-256 hash function (NOT SHA-3; Ethereum uses original Keccak).
 */
fun keccak256(input: ByteArray): ByteArray {
    return Keccak.digest256(input)
}

/**
 * Minimal Keccak implementation for Ethereum address derivation.
 */
internal object Keccak {
    private const val RATE = 136 // Rate in bytes for Keccak-256 (1088 bits)
    private const val OUTPUT_LENGTH = 32

    private val RC = ulongArrayOf(
        0x0000000000000001uL, 0x0000000000008082uL, 0x800000000000808AuL,
        0x8000000080008000uL, 0x000000000000808BuL, 0x0000000080000001uL,
        0x8000000080008081uL, 0x8000000000008009uL, 0x000000000000008AuL,
        0x0000000000000088uL, 0x0000000080008009uL, 0x000000008000000AuL,
        0x000000008000808BuL, 0x800000000000008BuL, 0x8000000000008089uL,
        0x8000000000008003uL, 0x8000000000008002uL, 0x8000000000000080uL,
        0x000000000000800AuL, 0x800000008000000AuL, 0x8000000080008081uL,
        0x8000000000008080uL, 0x0000000080000001uL, 0x8000000080008008uL
    )

    private val ROTATION_OFFSETS = intArrayOf(
        0, 1, 62, 28, 27, 36, 44, 6, 55, 20, 3, 10, 43, 25, 39,
        41, 45, 15, 21, 8, 18, 2, 61, 56, 14
    )

    private val PI_LANE = intArrayOf(
        0, 10, 20, 5, 15, 16, 1, 11, 21, 6, 7, 17, 2, 12, 22,
        23, 8, 18, 3, 13, 14, 24, 9, 19, 4
    )

    fun digest256(input: ByteArray): ByteArray {
        val state = ULongArray(25)

        // Padding: Keccak uses 0x01 suffix (NOT SHA-3's 0x06)
        val padded = pad(input)

        // Absorb
        for (blockStart in padded.indices step RATE) {
            for (i in 0 until RATE / 8) {
                if (blockStart + i * 8 + 7 < padded.size) {
                    state[i] = state[i] xor bytesToLong(padded, blockStart + i * 8)
                }
            }
            keccakF(state)
        }

        // Squeeze
        val output = ByteArray(OUTPUT_LENGTH)
        for (i in 0 until OUTPUT_LENGTH / 8) {
            longToBytes(state[i], output, i * 8)
        }
        return output
    }

    private fun pad(input: ByteArray): ByteArray {
        val blockSize = RATE
        val padLen = blockSize - (input.size % blockSize)
        val padded = ByteArray(input.size + padLen)
        input.copyInto(padded)
        padded[input.size] = 0x01.toByte() // Keccak padding (NOT SHA-3)
        padded[padded.size - 1] = (padded[padded.size - 1].toInt() or 0x80).toByte()
        return padded
    }

    private fun keccakF(state: ULongArray) {
        for (round in 0 until 24) {
            // θ (theta)
            val c = ULongArray(5)
            for (x in 0 until 5) {
                c[x] = state[x] xor state[x + 5] xor state[x + 10] xor state[x + 15] xor state[x + 20]
            }
            val d = ULongArray(5)
            for (x in 0 until 5) {
                d[x] = c[(x + 4) % 5] xor rotl64(c[(x + 1) % 5], 1)
            }
            for (x in 0 until 5) {
                for (y in 0 until 5) {
                    state[x + 5 * y] = state[x + 5 * y] xor d[x]
                }
            }

            // ρ (rho) and π (pi)
            val temp = ULongArray(25)
            for (i in 0 until 25) {
                temp[PI_LANE[i]] = rotl64(state[i], ROTATION_OFFSETS[i])
            }

            // χ (chi)
            for (y in 0 until 5) {
                for (x in 0 until 5) {
                    state[x + 5 * y] = temp[x + 5 * y] xor
                            (temp[(x + 1) % 5 + 5 * y].inv() and temp[(x + 2) % 5 + 5 * y])
                }
            }

            // ι (iota)
            state[0] = state[0] xor RC[round]
        }
    }

    private fun rotl64(x: ULong, n: Int): ULong {
        return if (n == 0) x else (x shl n) or (x shr (64 - n))
    }

    private fun bytesToLong(bytes: ByteArray, offset: Int): ULong {
        var result = 0uL
        for (i in 0 until 8) {
            result = result or ((bytes[offset + i].toULong() and 0xFFuL) shl (i * 8))
        }
        return result
    }

    private fun longToBytes(value: ULong, bytes: ByteArray, offset: Int) {
        for (i in 0 until 8) {
            bytes[offset + i] = ((value shr (i * 8)) and 0xFFuL).toByte()
        }
    }
}
