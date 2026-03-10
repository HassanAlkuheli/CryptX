package com.cryptx.cryptx.crypto

import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.data.network.SolanaRpcClient
import com.cryptx.cryptx.data.network.RpcException
import io.ktor.client.*
import io.ktor.client.engine.mock.*
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.*
import kotlin.test.*

/**
 * Tests for [SolanaRpcClient] using Ktor MockEngine.
 *
 * Covers:
 * - getBalance — lamport parsing
 * - getLatestBlockhash — blockhash + lastValidBlockHeight
 * - sendTransaction — signature return
 * - getSignaturesForAddress — signature list parsing
 * - getSlot — slot number
 * - RPC error handling
 * - Companion helpers: lamportsToSolString, solToLamports
 */
class SolanaRpcClientTest {

    private fun createMockClient(content: String, status: HttpStatusCode = HttpStatusCode.OK): SolanaRpcClient {
        return SolanaRpcClient(HttpClient(MockEngine {
            respond(content, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }))
    }

    private fun rpcResponse(result: JsonElement): String {
        return buildJsonObject {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("result", result)
        }.toString()
    }

    private fun rpcErrorResponse(message: String): String {
        return buildJsonObject {
            put("jsonrpc", "2.0")
            put("id", 1)
            putJsonObject("error") {
                put("code", -32000)
                put("message", message)
            }
        }.toString()
    }

    // ── getBalance ──

    @Test
    fun getBalance_parsesLamports() = runTest {
        val result = buildJsonObject { put("value", 5_000_000_000L) }
        val client = createMockClient(rpcResponse(result))
        val balance = client.getBalance(Chain.SOLANA, "SomePubKey123")
        assertEquals(5_000_000_000L, balance) // 5 SOL
    }

    @Test
    fun getBalance_zeroBalance() = runTest {
        val result = buildJsonObject { put("value", 0L) }
        val client = createMockClient(rpcResponse(result))
        val balance = client.getBalance(Chain.SOLANA, "EmptyWallet123")
        assertEquals(0L, balance)
    }

    // ── getLatestBlockhash ──

    @Test
    fun getLatestBlockhash_parsesBlockhashAndHeight() = runTest {
        val result = buildJsonObject {
            putJsonObject("value") {
                put("blockhash", "EkSnNWid2cvwEVnVx9aBqawnmiCNiDgLFHSDjT1N8diZ")
                put("lastValidBlockHeight", 200_000_000L)
            }
        }
        val client = createMockClient(rpcResponse(result))
        val blockhash = client.getLatestBlockhash(Chain.SOLANA)
        assertEquals("EkSnNWid2cvwEVnVx9aBqawnmiCNiDgLFHSDjT1N8diZ", blockhash.blockhash)
        assertEquals(200_000_000L, blockhash.lastValidBlockHeight)
    }

    // ── sendTransaction ──

    @Test
    fun sendTransaction_returnsSignature() = runTest {
        val expectedSig = "5VERv8NMhRpcYk1dXN7PJDFUo9wxf3jp14teWd6esMvAjn44oGWnZz6P2TkdABUFwK1xjR9PfHRZu"
        val client = createMockClient(rpcResponse(JsonPrimitive(expectedSig)))
        val sig = client.sendTransaction(Chain.SOLANA, "Base64EncodedTx==")
        assertEquals(expectedSig, sig)
    }

    // ── getSlot ──

    @Test
    fun getSlot_returnsSlotNumber() = runTest {
        val client = createMockClient(rpcResponse(JsonPrimitive(250_000_000L)))
        val slot = client.getSlot(Chain.SOLANA)
        assertEquals(250_000_000L, slot)
    }

    // ── getSignaturesForAddress ──

    @Test
    fun getSignaturesForAddress_parsesSignatureList() = runTest {
        val result = buildJsonArray {
            addJsonObject {
                put("signature", "sig1abc")
                put("slot", 100L)
                put("blockTime", 1700000000L)
                put("err", JsonNull)
                put("memo", JsonNull)
            }
            addJsonObject {
                put("signature", "sig2def")
                put("slot", 101L)
                put("blockTime", 1700000001L)
                put("err", JsonNull)
                put("memo", JsonNull)
            }
        }
        val client = createMockClient(rpcResponse(result))
        val sigs = client.getSignaturesForAddress(Chain.SOLANA, "SomePubKey", limit = 5)
        assertEquals(2, sigs.size)
        assertEquals("sig1abc", sigs[0].signature)
        assertEquals(100L, sigs[0].slot)
        assertEquals("sig2def", sigs[1].signature)
    }

    @Test
    fun getSignaturesForAddress_emptyReturnsEmptyList() = runTest {
        val client = createMockClient(rpcResponse(buildJsonArray {}))
        val sigs = client.getSignaturesForAddress(Chain.SOLANA, "NewWallet")
        assertTrue(sigs.isEmpty())
    }

    // ── RPC errors ──

    @Test
    fun rpcError_throwsException() = runTest {
        val client = createMockClient(rpcErrorResponse("Account not found"))
        assertFailsWith<RpcException> {
            client.getBalance(Chain.SOLANA, "BadAddress")
        }
    }

    // ── Companion: lamportsToSolString ──

    @Test
    fun lamportsToSolString_oneSol() {
        assertEquals("1", SolanaRpcClient.lamportsToSolString(1_000_000_000L))
    }

    @Test
    fun lamportsToSolString_zeroSol() {
        assertEquals("0", SolanaRpcClient.lamportsToSolString(0L))
    }

    @Test
    fun lamportsToSolString_fractionalSol() {
        assertEquals("0.5", SolanaRpcClient.lamportsToSolString(500_000_000L))
    }

    @Test
    fun lamportsToSolString_smallAmount() {
        assertEquals("0.000005", SolanaRpcClient.lamportsToSolString(5000L))
    }

    @Test
    fun lamportsToSolString_oneLamport() {
        assertEquals("0.000000001", SolanaRpcClient.lamportsToSolString(1L))
    }

    // ── Companion: solToLamports ──

    @Test
    fun solToLamports_wholeNumber() {
        assertEquals(1_000_000_000L, SolanaRpcClient.solToLamports("1"))
    }

    @Test
    fun solToLamports_fractional() {
        assertEquals(500_000_000L, SolanaRpcClient.solToLamports("0.5"))
    }

    @Test
    fun solToLamports_smallFraction() {
        assertEquals(1L, SolanaRpcClient.solToLamports("0.000000001"))
    }

    @Test
    fun solToLamports_zero() {
        assertEquals(0L, SolanaRpcClient.solToLamports("0"))
    }

    @Test
    fun solToLamports_roundTrip() {
        val original = 1_234_567_890L
        val solStr = SolanaRpcClient.lamportsToSolString(original)
        val restored = SolanaRpcClient.solToLamports(solStr)
        assertEquals(original, restored)
    }

    @Test
    fun defaultFeeLamportsIsCorrect() {
        assertEquals(5000L, SolanaRpcClient.DEFAULT_FEE_LAMPORTS)
    }
}
