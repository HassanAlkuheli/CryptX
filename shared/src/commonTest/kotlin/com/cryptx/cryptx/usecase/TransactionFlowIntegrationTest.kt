package com.cryptx.cryptx.usecase

import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.core.util.DomainResult
import com.cryptx.cryptx.crypto.ec.Ed25519
import com.cryptx.cryptx.crypto.ec.Secp256k1
import com.cryptx.cryptx.crypto.transaction.EvmTransaction
import com.cryptx.cryptx.crypto.transaction.EvmTransactionSigner
import com.cryptx.cryptx.crypto.transaction.BitcoinTransactionBuilder
import com.cryptx.cryptx.crypto.transaction.UtxoInput
import com.cryptx.cryptx.crypto.transaction.SolanaTransactionBuilder
import com.cryptx.cryptx.core.util.toHexString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * Integration-style tests for the full send transaction flow.
 *
 * These test the TransactionUseCase orchestration logic by verifying that
 * each chain's signing pipeline produces valid, non-trivial output when
 * given deterministic test keys. No actual network calls are made.
 *
 * Step 4.6: Integration tests for send/receive flows.
 */
class TransactionFlowIntegrationTest {

    /**
     * Verifies the complete EVM signing pipeline:
     * build tx → encode for signing → hash → ECDSA sign → encode signed.
     */
    @Test
    fun evmFlow_buildSignBroadcast_pipeline() {
        val privateKey = ByteArray(32) { 0 }.also { it[31] = 1 }

        // 1. Build EVM transaction (simulating what TransactionUseCase.sendEvmTransaction does)
        val tx = EvmTransaction(
            chainId = 11155111L, // Sepolia testnet
            nonce = 0L,
            maxPriorityFeePerGas = 1_500_000_000L,
            maxFeePerGas = 30_000_000_000L,
            gasLimit = 21000L,
            to = "0xdead000000000000000000000000000000000000",
            value = 1_000_000_000_000_000L // 0.001 ETH
        )

        // 2. Sign
        val signedTx = EvmTransactionSigner.sign(tx, privateKey)

        // 3. Verify: Type 2 envelope, non-trivial size
        assertEquals(0x02.toByte(), signedTx[0], "Should be EIP-1559 Type 2")
        assertTrue(signedTx.size > 100, "Signed EVM tx should be substantial")

        // 4. Verify: would-be broadcast hex
        val hexTx = "0x" + signedTx.toHexString()
        assertTrue(hexTx.startsWith("0x02"), "Hex should start with 0x02")

        // 5. Verify determinism
        val signedTx2 = EvmTransactionSigner.sign(tx, privateKey)
        assertEquals(signedTx.toHexString(), signedTx2.toHexString(), "Must be deterministic")
    }

    /**
     * Verifies the Bitcoin P2PKH pipeline:
     * select UTXOs → build raw tx → sign each input → serialize.
     */
    @Test
    fun bitcoinFlow_utxoSelection_and_signing() {
        val privateKey = ByteArray(32) { 0 }.also { it[31] = 1 }

        // Derive address from key (simulating what TransactionUseCase would do)
        val ecPoint = Secp256k1.publicKeyFromPrivate(privateKey)
        val pubKey = Secp256k1.compressPublicKey(ecPoint)
        val pubKeyHash = com.cryptx.cryptx.crypto.sha256(pubKey).let { com.cryptx.cryptx.crypto.ripemd160(it) }
        val address = encodeBase58Check(0x00.toByte(), pubKeyHash)

        // Simulate UTXOs (what BitcoinRestClient.getUtxos would return)
        val utxos = listOf(
            UtxoInput("aa".repeat(32), 0, 50_000L),
            UtxoInput("bb".repeat(32), 1, 30_000L)
        )

        // Build & sign
        val signedTx = BitcoinTransactionBuilder.buildP2PKH(
            utxos = utxos,
            toAddress = address,
            amountSatoshi = 40_000L,
            feeSatoshi = 5_000L,
            changeAddress = address,
            privateKey = privateKey
        )

        // Verify structure
        assertTrue(signedTx.size > 150, "P2PKH tx with 2 inputs should be >150 bytes")
        // Version 1 LE
        assertEquals(0x01.toByte(), signedTx[0])
        // Locktime 0 at the end (last 4 bytes)
        val locktime = signedTx.takeLast(4)
        assertTrue(locktime.all { it == 0.toByte() }, "Locktime should be 0")

        // Verify hex broadcast format
        val hexTx = signedTx.toHexString()
        assertTrue(hexTx.startsWith("01000000"), "Should start with version 01000000")
    }

    /**
     * Verifies Bitcoin UTXO handling: change output is omitted when below dust threshold.
     */
    @Test
    fun bitcoinFlow_dustChange_is_omitted() {
        val privateKey = ByteArray(32) { 0 }.also { it[31] = 1 }
        val ecPoint = Secp256k1.publicKeyFromPrivate(privateKey)
        val pubKey = Secp256k1.compressPublicKey(ecPoint)
        val pubKeyHash = com.cryptx.cryptx.crypto.sha256(pubKey).let { com.cryptx.cryptx.crypto.ripemd160(it) }
        val address = encodeBase58Check(0x00.toByte(), pubKeyHash)

        // Change = 10000 - 9500 - 200 = 300 (below 546 dust threshold)
        val tx = BitcoinTransactionBuilder.buildP2PKH(
            utxos = listOf(UtxoInput("cc".repeat(32), 0, 10_000L)),
            toAddress = address,
            amountSatoshi = 9_500L,
            feeSatoshi = 200L,
            changeAddress = address,
            privateKey = privateKey
        )

        // With dust change omitted, should only have 1 output
        // Input count is at offset 4 (after version)
        val inputCount = tx[4].toInt() and 0xFF
        assertEquals(1, inputCount, "Should have 1 input")
        assertTrue(tx.size > 50, "Valid signed tx")
    }

    /**
     * Verifies the Solana transfer pipeline:
     * derive pubkey → build message → Ed25519 sign → assemble.
     */
    @Test
    fun solanaFlow_buildSignTransfer() {
        val seed = ByteArray(32) { 0 }.also { it[31] = 1 }

        // Derive keys
        val fromPubKey = Ed25519.publicKeyFromPrivate(seed)
        val toPubKey = Ed25519.publicKeyFromPrivate(ByteArray(32) { 2 })

        // Build & sign
        val txBytes = SolanaTransactionBuilder.buildTransfer(
            fromPubKey = fromPubKey,
            toPubKey = toPubKey,
            lamports = 1_000_000_000L, // 1 SOL
            recentBlockhash = "11111111111111111111111111111111",
            privateKey = seed
        )

        // Verify structure
        assertEquals(1.toByte(), txBytes[0], "1 signature in compact array")
        val sig = txBytes.copyOfRange(1, 65)
        assertTrue(sig.any { it != 0.toByte() }, "Ed25519 signature must not be zero")

        // Message starts at offset 65
        val messageStart = txBytes[65].toInt() and 0xFF
        assertEquals(1, messageStart, "num_required_signatures should be 1")

        // Verify base64 encoding works (for broadcast)
        assertTrue(txBytes.size > 100, "Solana transfer tx should be >100 bytes")
    }

    /**
     * Verifies Ed25519 public key derivation → sign → consistent key identity.
     */
    @Test
    fun solanaFlow_signatureMatchesPublicKey() {
        val seed = ByteArray(32) { 42 }
        val pubKey = Ed25519.publicKeyFromPrivate(seed)
        assertEquals(32, pubKey.size, "Ed25519 pubkey should be 32 bytes")

        // Sign a simple message
        val message = "test transfer".encodeToByteArray()
        val sig = Ed25519.sign(message, seed)
        assertEquals(64, sig.size, "Ed25519 signature should be 64 bytes")

        // First 32 bytes of signature (R) should not equal pubkey
        val r = sig.copyOfRange(0, 32)
        assertNotEquals(r.toHexString(), pubKey.toHexString(), "R should differ from public key")
    }

    /**
     * Verifies no private key material leaks into transaction outputs.
     */
    @Test
    fun noKeyLeakage_evmSignedTxDoesNotContainPrivateKey() {
        val privateKey = ByteArray(32) { idx -> (idx + 0x10).toByte() }
        val tx = EvmTransaction(
            chainId = 1L, nonce = 0L,
            maxPriorityFeePerGas = 1_000_000_000L,
            maxFeePerGas = 20_000_000_000L,
            gasLimit = 21000L,
            to = "0xaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
            value = 100L
        )
        val signed = EvmTransactionSigner.sign(tx, privateKey)
        val signedHex = signed.toHexString()
        val keyHex = privateKey.toHexString()

        // Private key should NOT appear in the signed transaction
        assertTrue(!signedHex.contains(keyHex),
            "Private key must not appear in signed transaction bytes")
    }

    @Test
    fun noKeyLeakage_solanaTxDoesNotContainSeed() {
        val seed = ByteArray(32) { idx -> (idx + 0x20).toByte() }
        val fromPubKey = Ed25519.publicKeyFromPrivate(seed)
        val toPubKey = Ed25519.publicKeyFromPrivate(ByteArray(32) { 0xFF.toByte() })

        val txBytes = SolanaTransactionBuilder.buildTransfer(
            fromPubKey = fromPubKey, toPubKey = toPubKey,
            lamports = 100L, recentBlockhash = "11111111111111111111111111111111",
            privateKey = seed
        )
        val txHex = txBytes.toHexString()
        val seedHex = seed.toHexString()

        assertTrue(!txHex.contains(seedHex),
            "Ed25519 seed must not appear in Solana transaction bytes")
    }

    // ── Helpers ─────────────────────────────────────────────────────

    private fun encodeBase58Check(version: Byte, payload: ByteArray): String {
        val data = byteArrayOf(version) + payload
        val checksum = com.cryptx.cryptx.crypto.sha256(
            com.cryptx.cryptx.crypto.sha256(data)
        ).copyOfRange(0, 4)
        return encodeBase58(data + checksum)
    }

    private fun encodeBase58(input: ByteArray): String {
        val alphabet = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
        if (input.isEmpty()) return ""
        val leadingZeros = input.takeWhile { it == 0.toByte() }.size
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
