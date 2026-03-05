package com.cryptx.cryptx.crypto

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertFalse
import com.cryptx.cryptx.crypto.mnemonic.Mnemonic
import com.cryptx.cryptx.crypto.mnemonic.Bip39Wordlist
import com.cryptx.cryptx.core.util.toHexString

class MnemonicTest {

    @Test
    fun generateProduces12WordMnemonic() {
        val mnemonic = Mnemonic.generate(12)
        val words = mnemonic.split(" ")
        assertEquals(12, words.size, "Should generate 12 words")
        words.forEach { word ->
            assertTrue(Bip39Wordlist.isValidWord(word), "Word '$word' should be in wordlist")
        }
    }

    @Test
    fun generateProduces24WordMnemonic() {
        val mnemonic = Mnemonic.generate(24)
        val words = mnemonic.split(" ")
        assertEquals(24, words.size, "Should generate 24 words")
    }

    @Test
    fun generatedMnemonicIsValid() {
        repeat(5) {
            val mnemonic = Mnemonic.generate(12)
            assertTrue(Mnemonic.validate(mnemonic), "Generated mnemonic should be valid: $mnemonic")
        }
    }

    @Test
    fun mnemonicRoundTrip() {
        val mnemonic = Mnemonic.generate(12)
        val entropy = Mnemonic.mnemonicToEntropy(mnemonic)
        val recovered = Mnemonic.entropyToMnemonic(entropy)
        assertEquals(mnemonic, recovered, "Round-trip should produce same mnemonic")
    }

    @Test
    fun invalidMnemonicDetected() {
        assertFalse(Mnemonic.validate("invalid words that are not a mnemonic"))
        assertFalse(Mnemonic.validate("abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon"))
        // Wrong length
        assertFalse(Mnemonic.validate("abandon abandon"))
    }

    @Test
    fun knownTestVectorMnemonicToSeed() {
        // BIP-39 test vector #1 (all-zero 128-bit entropy)
        val entropy = ByteArray(16) // all zeros
        val mnemonic = Mnemonic.entropyToMnemonic(entropy)
        assertEquals(
            "abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about",
            mnemonic,
            "All-zero entropy should produce specific mnemonic"
        )

        // Seed with empty passphrase
        val seed = Mnemonic.toSeed(mnemonic, "")
        assertEquals(64, seed.size, "Seed should be 64 bytes")
        // The exact seed hex for this known test vector
        assertEquals(
            "5eb00bbddcf069084889a8ab9155568165f5c453ccb85e70811aaed6f6da5fc19a5ac40b389cd370d086206dec8aa6c43daea6690f20ad3d8d48b2d2ce9e38e4",
            seed.toHexString(),
            "Seed should match BIP-39 test vector"
        )
    }

    @Test
    fun mnemonicToSeedWithPassphrase() {
        val entropy = ByteArray(16) // all zeros
        val mnemonic = Mnemonic.entropyToMnemonic(entropy)
        val seedNoPass = Mnemonic.toSeed(mnemonic)
        val seedWithPass = Mnemonic.toSeed(mnemonic, "TREZOR")
        assertFalse(
            seedNoPass.contentEquals(seedWithPass),
            "Different passphrases should produce different seeds"
        )
    }

    @Test
    fun secureRandomBytesProducesCorrectLength() {
        val bytes16 = secureRandomBytes(16)
        assertEquals(16, bytes16.size)
        val bytes32 = secureRandomBytes(32)
        assertEquals(32, bytes32.size)
    }

    @Test
    fun secureRandomBytesNotAllZeros() {
        // Very unlikely for 32 random bytes to be all zeros
        val bytes = secureRandomBytes(32)
        assertFalse(bytes.all { it == 0.toByte() }, "Random bytes should not be all zeros")
    }

    @Test
    fun sha256ProducesCorrectHash() {
        // SHA-256("") = e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
        val empty = sha256(ByteArray(0))
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            empty.toHexString()
        )
    }

    @Test
    fun sha512ProducesCorrectHash() {
        // SHA-512("") starts with cf83e1357...
        val empty = sha512(ByteArray(0))
        assertEquals(64, empty.size)
        assertTrue(
            empty.toHexString().startsWith("cf83e1357"),
            "SHA-512 of empty should start with cf83e1357"
        )
    }

    @Test
    fun hmacSha512ProducesCorrectOutput() {
        // Known test: HMAC-SHA512(key="key", data="The quick brown fox jumps over the lazy dog")
        val key = "key".encodeToByteArray()
        val data = "The quick brown fox jumps over the lazy dog".encodeToByteArray()
        val hmac = hmacSha512(key, data)
        assertEquals(64, hmac.size)
        assertEquals(
            "b42af09057bac1e2d41708e48a902e09b5ff7f12ab428a4fe86653c73dd248fb82f948a549f7b791a5b41915ee4d1ec3935357e4e2317250d0372afa2ebeeb3a",
            hmac.toHexString()
        )
    }
}
