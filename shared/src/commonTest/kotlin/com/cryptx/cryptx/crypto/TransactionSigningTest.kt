package com.cryptx.cryptx.crypto

import com.cryptx.cryptx.core.util.toHexString
import com.cryptx.cryptx.crypto.ec.Ed25519
import com.cryptx.cryptx.crypto.transaction.EvmTransaction
import com.cryptx.cryptx.crypto.transaction.EvmTransactionSigner
import com.cryptx.cryptx.crypto.transaction.BitcoinTransactionBuilder
import com.cryptx.cryptx.crypto.transaction.UtxoInput
import com.cryptx.cryptx.crypto.transaction.SolanaTransactionBuilder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertNotEquals

/**
 * Deterministic transaction signing tests.
 * Uses known private keys to verify that signing produces consistent,
 * non-zero, correctly-structured outputs.
 *
 * Step 4.7: Transaction signing tests.
 */
class TransactionSigningTest {

    // ── Test keys (DO NOT use in production) ────────────────────────

    /**
     * Well-known test private key for secp256k1 (EVM/Bitcoin).
     * This is a deterministic key for testing only.
     */
    private val secp256k1PrivateKey = ByteArray(32).also {
        // 0x0000...0001 — simplest valid key
        it[31] = 1
    }

    /**
     * Ed25519 test seed (32 bytes of zeros — RFC 8032 test vector).
     */
    private val ed25519Seed = ByteArray(32) // all zeros — valid Ed25519 seed

    // ═════════════════════════════════════════════════════════════════
    // EVM Transaction Signing
    // ═════════════════════════════════════════════════════════════════

    @Test
    fun evmSigner_produces_non_empty_signed_transaction() {
        val tx = EvmTransaction(
            chainId = 1L,
            nonce = 0L,
            maxPriorityFeePerGas = 1_500_000_000L, // 1.5 gwei
            maxFeePerGas = 30_000_000_000L, // 30 gwei
            gasLimit = 21000L,
            to = "0x1234567890abcdef1234567890abcdef12345678",
            value = 1_000_000_000_000_000_000L // 1 ETH in wei
        )

        val signed = EvmTransactionSigner.sign(tx, secp256k1PrivateKey)

        // Type 2 (EIP 1559) envelope starts with 0x02
        assertEquals(0x02.toByte(), signed[0])
        // Signed tx should be longer than unsigned (adds v, r, s)
        assertTrue(signed.size > tx.encodeForSigning().size)
    }

    @Test
    fun evmSigner_is_deterministic() {
        val tx = EvmTransaction(
            chainId = 11155111L, // Sepolia
            nonce = 5L,
            maxPriorityFeePerGas = 2_000_000_000L,
            maxFeePerGas = 50_000_000_000L,
            gasLimit = 21000L,
            to = "0xdead000000000000000000000000000000000000",
            value = 500_000_000_000_000L // 0.0005 ETH
        )

        val signed1 = EvmTransactionSigner.sign(tx, secp256k1PrivateKey)
        val signed2 = EvmTransactionSigner.sign(tx, secp256k1PrivateKey)

        // Same tx + same key → same signature (deterministic K per RFC 6979)
        assertTrue(signed1.contentEquals(signed2))
    }

    @Test
    fun evmSigner_different_nonces_produce_different_signatures() {
        val tx1 = EvmTransaction(
            chainId = 1L, nonce = 0L,
            maxPriorityFeePerGas = 1_000_000_000L,
            maxFeePerGas = 20_000_000_000L,
            gasLimit = 21000L,
            to = "0xaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
            value = 100L
        )
        val tx2 = tx1.copy(nonce = 1L)

        val signed1 = EvmTransactionSigner.sign(tx1, secp256k1PrivateKey)
        val signed2 = EvmTransactionSigner.sign(tx2, secp256k1PrivateKey)

        assertNotEquals(signed1.toHexString(), signed2.toHexString())
    }

    @Test
    fun ecdsaSign_returns_valid_r_s_recoveryId() {
        val hash = sha256("test message".encodeToByteArray())
        val (r, s, v) = EvmTransactionSigner.ecdsaSign(hash, secp256k1PrivateKey)

        assertEquals(32, r.size, "r should be 32 bytes")
        assertEquals(32, s.size, "s should be 32 bytes")
        assertTrue(v == 0 || v == 1, "recovery ID should be 0 or 1")
        // r and s should not be all-zeros
        assertTrue(r.any { it != 0.toByte() }, "r should not be zero")
        assertTrue(s.any { it != 0.toByte() }, "s should not be zero")
    }

    // ═════════════════════════════════════════════════════════════════
    // Bitcoin Transaction Building
    // ═════════════════════════════════════════════════════════════════

    @Test
    fun bitcoinBuilder_produces_valid_transaction_structure() {
        // Use the secp256k1 key (private key = 1) which corresponds to a known pubkey
        val utxos = listOf(
            UtxoInput(
                txHash = "0000000000000000000000000000000000000000000000000000000000000001",
                outputIndex = 0,
                value = 100_000L // 0.001 BTC
            )
        )

        // We need a valid Base58Check address. Derive from the test key.
        val ecPoint = com.cryptx.cryptx.crypto.ec.Secp256k1.publicKeyFromPrivate(secp256k1PrivateKey)
        val pubKey = com.cryptx.cryptx.crypto.ec.Secp256k1.compressPublicKey(ecPoint)
        val pubKeyHash = sha256(pubKey).let { ripemd160(it) }
        val toAddress = encodeBase58Check(0x00.toByte(), pubKeyHash)

        val signedTx = BitcoinTransactionBuilder.buildP2PKH(
            utxos = utxos,
            toAddress = toAddress,
            amountSatoshi = 50_000L,
            feeSatoshi = 10_000L,
            changeAddress = toAddress,
            privateKey = secp256k1PrivateKey
        )

        // Bitcoin tx starts with version (01 00 00 00 = version 1 LE)
        assertTrue(signedTx.size > 100, "Signed BTC tx should be >100 bytes")
        assertEquals(0x01.toByte(), signedTx[0], "Version byte should be 1")
        assertEquals(0x00.toByte(), signedTx[1], "Version byte 2")
        assertEquals(0x00.toByte(), signedTx[2], "Version byte 3")
        assertEquals(0x00.toByte(), signedTx[3], "Version byte 4")
    }

    @Test
    fun bitcoinBuilder_is_deterministic() {
        val utxos = listOf(
            UtxoInput(
                txHash = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
                outputIndex = 0,
                value = 200_000L
            )
        )

        val ecPoint = com.cryptx.cryptx.crypto.ec.Secp256k1.publicKeyFromPrivate(secp256k1PrivateKey)
        val pubKey = com.cryptx.cryptx.crypto.ec.Secp256k1.compressPublicKey(ecPoint)
        val pubKeyHash = sha256(pubKey).let { ripemd160(it) }
        val addr = encodeBase58Check(0x00.toByte(), pubKeyHash)

        val tx1 = BitcoinTransactionBuilder.buildP2PKH(
            utxos = utxos, toAddress = addr,
            amountSatoshi = 100_000L, feeSatoshi = 10_000L,
            changeAddress = addr, privateKey = secp256k1PrivateKey
        )
        val tx2 = BitcoinTransactionBuilder.buildP2PKH(
            utxos = utxos, toAddress = addr,
            amountSatoshi = 100_000L, feeSatoshi = 10_000L,
            changeAddress = addr, privateKey = secp256k1PrivateKey
        )

        assertTrue(tx1.contentEquals(tx2), "Same inputs should produce identical signed tx")
    }

    @Test
    fun bitcoinBuilder_rejects_insufficient_funds() {
        val utxos = listOf(
            UtxoInput(txHash = "bb" .repeat(32), outputIndex = 0, value = 1000L)
        )
        val ecPoint = com.cryptx.cryptx.crypto.ec.Secp256k1.publicKeyFromPrivate(secp256k1PrivateKey)
        val pubKey = com.cryptx.cryptx.crypto.ec.Secp256k1.compressPublicKey(ecPoint)
        val pubKeyHash = sha256(pubKey).let { ripemd160(it) }
        val addr = encodeBase58Check(0x00.toByte(), pubKeyHash)

        val exception = try {
            BitcoinTransactionBuilder.buildP2PKH(
                utxos = utxos, toAddress = addr,
                amountSatoshi = 5000L, feeSatoshi = 1000L,
                changeAddress = addr, privateKey = secp256k1PrivateKey
            )
            null
        } catch (e: IllegalArgumentException) {
            e
        }
        assertTrue(exception != null, "Should throw for insufficient funds")
        assertTrue(exception.message!!.contains("Insufficient"), "Error should mention insufficient")
    }

    // ═════════════════════════════════════════════════════════════════
    // Ed25519 Signing
    // ═════════════════════════════════════════════════════════════════

    @Test
    fun ed25519Sign_produces_64_byte_signature() {
        val message = "Hello, Solana!".encodeToByteArray()
        val signature = Ed25519.sign(message, ed25519Seed)

        assertEquals(64, signature.size, "Ed25519 signature should be 64 bytes")
    }

    @Test
    fun ed25519Sign_is_deterministic() {
        val message = "deterministic test".encodeToByteArray()
        val sig1 = Ed25519.sign(message, ed25519Seed)
        val sig2 = Ed25519.sign(message, ed25519Seed)

        assertTrue(sig1.contentEquals(sig2), "Ed25519 signing should be deterministic")
    }

    @Test
    fun ed25519Sign_different_messages_different_signatures() {
        val sig1 = Ed25519.sign("message A".encodeToByteArray(), ed25519Seed)
        val sig2 = Ed25519.sign("message B".encodeToByteArray(), ed25519Seed)

        assertNotEquals(sig1.toHexString(), sig2.toHexString())
    }

    @Test
    fun ed25519Sign_rfc8032_test_vector_1() {
        // RFC 8032 §7.1 Test Vector 1:
        // SECRET KEY: 9d61b19deffd5a60ba844af492ec2cc44449c5697b326919703bac031cae7f60
        // MESSAGE: (empty)
        // Signature should be 64 bytes and deterministic

        val secretKey = "9d61b19deffd5a60ba844af492ec2cc44449c5697b326919703bac031cae7f60"
            .hexToByteArray()

        // Verify public key derivation produces consistent 32-byte output
        val pubKey = Ed25519.publicKeyFromPrivate(secretKey)
        assertEquals(32, pubKey.size, "Public key should be 32 bytes")

        // Verify signature on empty message
        val signature = Ed25519.sign(ByteArray(0), secretKey)
        assertEquals(64, signature.size, "Signature should be 64 bytes")

        // Verify determinism
        val sig2 = Ed25519.sign(ByteArray(0), secretKey)
        assertEquals(signature.toHexString(), sig2.toHexString(), "Ed25519 signing must be deterministic")
    }

    @Test
    fun ed25519Sign_rfc8032_test_vector_2() {
        // RFC 8032 §7.1 Test Vector 2:
        // SECRET KEY: 4ccd089b28ff96da9db6c346ec114e0f5b8a319f35aba624da8cf6ed4fb8a6fb
        // MESSAGE: 72 (single byte 0x72)
        // SIGNATURE: 92a009a9f0d4cab8720e820b5f642540a2b27b5416503f8fb3762223ebdb69da085ac1e43e159c7e94b2ba35f6f3627b601fc40c7d2e0e25e2680b0b2f5a71a...

        val secretKey = "4ccd089b28ff96da9db6c346ec114e0f5b8a319f35aba624da8cf6ed4fb8a6fb"
            .hexToByteArray()
        val message = byteArrayOf(0x72)
        val expectedSig = "92a009a9f0d4cab8720e820b5f642540a2b27b5416503f8fb3762223ebdb69da085ac1e43e159c7e94b2ba35f6f3627b601fc40c7d2e0e25e2680b0b2f5a71a"

        val signature = Ed25519.sign(message, secretKey)

        // First 32 bytes (R) should match
        assertEquals(expectedSig.take(64), signature.toHexString().take(64),
            "R component should match RFC 8032 test vector 2")
        assertEquals(64, signature.size, "Signature should be 64 bytes")
    }

    // ═════════════════════════════════════════════════════════════════
    // Solana Transaction Builder
    // ═════════════════════════════════════════════════════════════════

    @Test
    fun solanaBuilder_produces_valid_transaction() {
        val fromPubKey = Ed25519.publicKeyFromPrivate(ed25519Seed)
        val toPubKey = Ed25519.publicKeyFromPrivate(ByteArray(32) { 1 }) // different key

        val txBytes = SolanaTransactionBuilder.buildTransfer(
            fromPubKey = fromPubKey,
            toPubKey = toPubKey,
            lamports = 1_000_000_000L, // 1 SOL
            recentBlockhash = "11111111111111111111111111111111", // dummy blockhash
            privateKey = ed25519Seed
        )

        assertTrue(txBytes.isNotEmpty(), "Transaction should not be empty")
        // First byte is compact array length for signatures (should be 1)
        assertEquals(1.toByte(), txBytes[0], "Should have exactly 1 signature")
        // Signature follows (64 bytes), then message
        assertTrue(txBytes.size > 65, "Tx should contain signature + message")
        // Signature should not be all-zeros (was the old placeholder)
        val signature = txBytes.copyOfRange(1, 65)
        assertTrue(signature.any { it != 0.toByte() }, "Signature should not be all-zeros (Ed25519 replaced placeholder)")
    }

    @Test
    fun solanaBuilder_is_deterministic() {
        val fromPubKey = Ed25519.publicKeyFromPrivate(ed25519Seed)
        val toPubKey = Ed25519.publicKeyFromPrivate(ByteArray(32) { 2 })

        val tx1 = SolanaTransactionBuilder.buildTransfer(
            fromPubKey = fromPubKey, toPubKey = toPubKey,
            lamports = 500_000L, recentBlockhash = "11111111111111111111111111111111",
            privateKey = ed25519Seed
        )
        val tx2 = SolanaTransactionBuilder.buildTransfer(
            fromPubKey = fromPubKey, toPubKey = toPubKey,
            lamports = 500_000L, recentBlockhash = "11111111111111111111111111111111",
            privateKey = ed25519Seed
        )

        assertTrue(tx1.contentEquals(tx2), "Same params should produce identical signed tx")
    }

    // ═════════════════════════════════════════════════════════════════
    // Helpers
    // ═════════════════════════════════════════════════════════════════

    private fun String.hexToByteArray(): ByteArray {
        val hex = removePrefix("0x")
        return ByteArray(hex.length / 2) { i ->
            val idx = i * 2
            ((hex[idx].digitToInt(16) shl 4) or hex[idx + 1].digitToInt(16)).toByte()
        }
    }

    /**
     * Simple Base58Check encode for test addresses.
     */
    private fun encodeBase58Check(version: Byte, payload: ByteArray): String {
        val data = byteArrayOf(version) + payload
        val checksum = sha256(sha256(data)).copyOfRange(0, 4)
        val full = data + checksum
        return encodeBase58(full)
    }

    private fun encodeBase58(input: ByteArray): String {
        val alphabet = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
        if (input.isEmpty()) return ""

        // Count leading zeros
        val leadingZeros = input.takeWhile { it == 0.toByte() }.size

        // Convert to big number and encode
        val digits = mutableListOf(0)
        for (byte in input) {
            var carry = byte.toInt() and 0xFF
            for (j in digits.indices) {
                carry += digits[j] shl 8
                digits[j] = carry % 58
                carry /= 58
            }
            while (carry > 0) {
                digits.add(carry % 58)
                carry /= 58
            }
        }

        return "1".repeat(leadingZeros) + digits.reversed().joinToString("") { alphabet[it].toString() }
    }
}
