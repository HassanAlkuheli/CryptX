package com.cryptx.cryptx.crypto

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import com.cryptx.cryptx.crypto.hd.HDKeyDerivation
import com.cryptx.cryptx.crypto.hd.Bip44
import com.cryptx.cryptx.crypto.hd.Slip0010Ed25519
import com.cryptx.cryptx.crypto.mnemonic.Mnemonic
import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.core.util.toHexString
import com.cryptx.cryptx.crypto.ec.Secp256k1

class HDKeyDerivationTest {

    // BIP-39 test vector: all-zero entropy
    private val testMnemonic = "abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about"

    @Test
    fun masterKeyFromSeedProducesValidKey() {
        val seed = Mnemonic.toSeed(testMnemonic)
        val master = HDKeyDerivation.masterKeyFromSeed(seed)

        assertEquals(32, master.privateKey.size, "Master private key should be 32 bytes")
        assertEquals(32, master.chainCode.size, "Chain code should be 32 bytes")
        assertEquals(0, master.depth, "Master key depth should be 0")
        assertTrue(Secp256k1.isValidPrivateKey(master.privateKey), "Master key should be valid")
    }

    @Test
    fun childKeyDerivationWorks() {
        val seed = Mnemonic.toSeed(testMnemonic)
        val master = HDKeyDerivation.masterKeyFromSeed(seed)
        val child = HDKeyDerivation.deriveChild(master, HDKeyDerivation.hardened(44))

        assertEquals(1, child.depth, "Child depth should be 1")
        assertEquals(32, child.privateKey.size, "Child key should be 32 bytes")
        assertTrue(
            !child.privateKey.contentEquals(master.privateKey),
            "Child key should differ from master"
        )
    }

    @Test
    fun pathDerivationProducesDeterministicKeys() {
        val seed = Mnemonic.toSeed(testMnemonic)
        val master = HDKeyDerivation.masterKeyFromSeed(seed)

        val key1 = HDKeyDerivation.derivePath(master, "m/44'/60'/0'/0/0")
        val key2 = HDKeyDerivation.derivePath(master, "m/44'/60'/0'/0/0")

        assertTrue(
            key1.privateKey.contentEquals(key2.privateKey),
            "Same path should produce same key"
        )
    }

    @Test
    fun differentPathsProduceDifferentKeys() {
        val seed = Mnemonic.toSeed(testMnemonic)
        val master = HDKeyDerivation.masterKeyFromSeed(seed)

        val ethKey = HDKeyDerivation.derivePath(master, "m/44'/60'/0'/0/0")
        val btcKey = HDKeyDerivation.derivePath(master, "m/44'/0'/0'/0/0")

        assertTrue(
            !ethKey.privateKey.contentEquals(btcKey.privateKey),
            "Different paths should produce different keys"
        )
    }

    @Test
    fun bip44DeriveEthereumKey() {
        val seed = Mnemonic.toSeed(testMnemonic)
        val key = Bip44.deriveKeyForChain(seed, Chain.ETHEREUM)

        assertEquals(32, key.privateKey.size, "ETH key should be 32 bytes")
        assertEquals(33, key.publicKey!!.size, "Compressed pubkey should be 33 bytes")
        assertEquals(65, key.uncompressedPublicKey!!.size, "Uncompressed pubkey should be 65 bytes")

        val address = Bip44.addressFromKey(key)
        assertTrue(address.startsWith("0x"), "ETH address should start with 0x")
        assertEquals(42, address.length, "ETH address should be 42 chars (0x + 40 hex)")
    }

    @Test
    fun bip44DeriveBitcoinKey() {
        val seed = Mnemonic.toSeed(testMnemonic)
        val key = Bip44.deriveKeyForChain(seed, Chain.BITCOIN)

        assertEquals(32, key.privateKey.size, "BTC key should be 32 bytes")
        val address = Bip44.addressFromKey(key)
        assertTrue(
            address.startsWith("1") || address.startsWith("3"),
            "BTC mainnet address should start with 1 or 3"
        )
    }

    @Test
    fun bip44DeriveBitcoinTestnetKey() {
        val seed = Mnemonic.toSeed(testMnemonic)
        val key = Bip44.deriveKeyForChain(seed, Chain.BITCOIN_TESTNET)
        val address = Bip44.addressFromKey(key)

        assertTrue(
            address.startsWith("m") || address.startsWith("n"),
            "BTC testnet address should start with m or n, got: $address"
        )
    }

    @Test
    fun slip0010Ed25519DeriveSolanaKey() {
        val seed = Mnemonic.toSeed(testMnemonic)
        val master = Slip0010Ed25519.masterKeyFromSeed(seed)

        assertEquals(32, master.privateKey.size, "Ed25519 seed key should be 32 bytes")
        assertEquals(32, master.chainCode.size, "Chain code should be 32 bytes")

        val derived = Slip0010Ed25519.derivePath(master, "m/44'/501'/0'/0'")
        assertEquals(32, derived.privateKey.size, "Derived key should be 32 bytes")
        assertEquals(4, derived.depth, "Derived depth should be 4")
    }

    @Test
    fun publicKeyDerivation() {
        val seed = Mnemonic.toSeed(testMnemonic)
        val master = HDKeyDerivation.masterKeyFromSeed(seed)
        val pubKey = master.publicKey

        assertEquals(33, pubKey.size, "Compressed public key should be 33 bytes")
        assertTrue(
            pubKey[0] == 0x02.toByte() || pubKey[0] == 0x03.toByte(),
            "Compressed pubkey should start with 02 or 03"
        )
    }

    @Test
    fun secp256k1ValidatePrivateKey() {
        val validKey = ByteArray(32) { 0x01 }
        assertTrue(Secp256k1.isValidPrivateKey(validKey))

        val zeroKey = ByteArray(32) { 0x00 }
        assertTrue(!Secp256k1.isValidPrivateKey(zeroKey), "Zero key should be invalid")

        val shortKey = ByteArray(16) { 0x01 }
        assertTrue(!Secp256k1.isValidPrivateKey(shortKey), "Short key should be invalid")
    }

    @Test
    fun deterministicAddressFromSameSeed() {
        val seed = Mnemonic.toSeed(testMnemonic)
        val address1 = Bip44.addressFromKey(Bip44.deriveKeyForChain(seed, Chain.ETHEREUM))
        val address2 = Bip44.addressFromKey(Bip44.deriveKeyForChain(seed, Chain.ETHEREUM))
        assertEquals(address1, address2, "Same seed should produce same address")
    }
}
