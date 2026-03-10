package com.cryptx.cryptx.crypto.mnemonic

import com.cryptx.cryptx.crypto.pbkdf2Sha512
import com.cryptx.cryptx.crypto.secureRandomBytes
import com.cryptx.cryptx.crypto.sha256

/**
 * BIP-39 mnemonic generation and seed derivation.
 *
 * Supports 12-word (128-bit) and 24-word (256-bit) mnemonics
 * following the BIP-39 specification.
 *
 * Reference: https://github.com/bitcoin/bips/blob/master/bip-0039.mediawiki
 */
object Mnemonic {

    /**
     * Generate a BIP-39 mnemonic phrase.
     *
     * @param wordCount 12 for 128-bit entropy, 24 for 256-bit entropy
     * @return space-separated mnemonic words
     */
    fun generate(wordCount: Int = 12): String {
        require(wordCount == 12 || wordCount == 15 || wordCount == 18 || wordCount == 21 || wordCount == 24) {
            "Word count must be 12, 15, 18, 21, or 24"
        }
        val entropyBits = (wordCount * 11 * 32) / 33
        val entropyBytes = entropyBits / 8
        val entropy = secureRandomBytes(entropyBytes)
        return entropyToMnemonic(entropy)
    }

    /**
     * Convert raw entropy bytes to a BIP-39 mnemonic phrase.
     *
     * @param entropy must be 16, 20, 24, 28, or 32 bytes
     * @return space-separated mnemonic words
     */
    fun entropyToMnemonic(entropy: ByteArray): String {
        val entropyBitLen = entropy.size * 8
        require(entropyBitLen in setOf(128, 160, 192, 224, 256)) {
            "Entropy must be 128, 160, 192, 224, or 256 bits"
        }

        val checksumBits = entropyBitLen / 32
        val checksum = sha256(entropy)

        // Build bit string: entropy bits + checksum bits
        val totalBits = entropyBitLen + checksumBits
        val bits = BooleanArray(totalBits)

        // Copy entropy bits
        for (i in 0 until entropyBitLen) {
            val byteIdx = i / 8
            val bitIdx = 7 - (i % 8)
            bits[i] = ((entropy[byteIdx].toInt() ushr bitIdx) and 1) == 1
        }
        // Copy checksum bits
        for (i in 0 until checksumBits) {
            val byteIdx = i / 8
            val bitIdx = 7 - (i % 8)
            bits[entropyBitLen + i] = ((checksum[byteIdx].toInt() ushr bitIdx) and 1) == 1
        }

        // Split into 11-bit groups → word indices
        val wordCount = totalBits / 11
        val words = Array(wordCount) { idx ->
            var wordIndex = 0
            for (bit in 0 until 11) {
                wordIndex = (wordIndex shl 1) or if (bits[idx * 11 + bit]) 1 else 0
            }
            Bip39Wordlist.wordAt(wordIndex)
        }

        return words.joinToString(" ")
    }

    /**
     * Convert a mnemonic phrase back to its original entropy.
     *
     * @param mnemonic space-separated mnemonic words
     * @return original entropy bytes
     * @throws IllegalArgumentException if mnemonic is invalid
     */
    fun mnemonicToEntropy(mnemonic: String): ByteArray {
        val words = normalizeWords(mnemonic)
        require(words.size in setOf(12, 15, 18, 21, 24)) {
            "Invalid word count: ${words.size}"
        }

        // Convert words to 11-bit indices
        val totalBits = words.size * 11
        val bits = BooleanArray(totalBits)

        for ((wordIdx, word) in words.withIndex()) {
            val index = Bip39Wordlist.indexOf(word)
            require(index >= 0) { "Unknown word: $word" }
            for (bit in 0 until 11) {
                bits[wordIdx * 11 + bit] = ((index ushr (10 - bit)) and 1) == 1
            }
        }

        val checksumBits = totalBits / 33
        val entropyBits = totalBits - checksumBits
        val entropyBytes = entropyBits / 8

        // Extract entropy
        val entropy = ByteArray(entropyBytes)
        for (i in 0 until entropyBits) {
            if (bits[i]) {
                entropy[i / 8] = (entropy[i / 8].toInt() or (1 shl (7 - (i % 8)))).toByte()
            }
        }

        // Verify checksum
        val checksum = sha256(entropy)
        for (i in 0 until checksumBits) {
            val expected = ((checksum[i / 8].toInt() ushr (7 - (i % 8))) and 1) == 1
            require(bits[entropyBits + i] == expected) {
                "Invalid checksum"
            }
        }

        return entropy
    }

    /**
     * Validate a BIP-39 mnemonic phrase.
     *
     * Checks:
     * - Correct word count (12, 15, 18, 21, or 24)
     * - All words are in the BIP-39 wordlist
     * - Checksum is valid
     *
     * @return true if the mnemonic is valid
     */
    fun validate(mnemonic: String): Boolean {
        return try {
            mnemonicToEntropy(mnemonic)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Derive a 512-bit seed from a mnemonic phrase using PBKDF2-HMAC-SHA512.
     *
     * Per BIP-39 spec:
     * - Password = UTF-8 NFKD mnemonic
     * - Salt = "mnemonic" + passphrase (UTF-8 NFKD)
     * - Iterations = 2048
     * - Key length = 64 bytes (512 bits)
     *
     * @param mnemonic space-separated mnemonic words
     * @param passphrase optional passphrase (BIP-39 "25th word")
     * @return 64-byte seed
     */
    fun toSeed(mnemonic: String, passphrase: String = ""): ByteArray {
        val normalizedMnemonic = normalizeWords(mnemonic).joinToString(" ")
        val password = normalizedMnemonic.encodeToByteArray()
        val salt = ("mnemonic$passphrase").encodeToByteArray()
        return pbkdf2Sha512(
            password = password,
            salt = salt,
            iterations = 2048,
            keyLengthBytes = 64
        )
    }

    private fun normalizeWords(mnemonic: String): List<String> {
        return mnemonic.trim().lowercase().split("\\s+".toRegex())
    }
}
