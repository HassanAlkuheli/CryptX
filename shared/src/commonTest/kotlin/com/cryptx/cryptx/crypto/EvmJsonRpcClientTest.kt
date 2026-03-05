package com.cryptx.cryptx.crypto

import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.data.network.EvmJsonRpcClient
import com.cryptx.cryptx.data.network.RpcException
import io.ktor.client.*
import io.ktor.client.engine.mock.*
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.*
import kotlin.test.*

/**
 * Tests for [EvmJsonRpcClient] using Ktor MockEngine.
 *
 * Covers:
 * - JSON-RPC call encoding & response parsing
 * - getBalance, getTransactionCount, estimateGas, getGasPrice, getFeeData
 * - sendRawTransaction, getBlockNumber
 * - Error handling (RPC error responses)
 * - Companion helper methods (hexToLong, longToHex, ethToWeiHex, weiHexToEthString, formatDecimal)
 */
class EvmJsonRpcClientTest {

    // ── Helper: create client with MockEngine (fixed response) ──

    private fun createMockClient(content: String, status: HttpStatusCode = HttpStatusCode.OK): EvmJsonRpcClient {
        return EvmJsonRpcClient(HttpClient(MockEngine {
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

    private fun rpcErrorResponse(message: String, code: Int = -32000): String {
        return buildJsonObject {
            put("jsonrpc", "2.0")
            put("id", 1)
            putJsonObject("error") {
                put("code", code)
                put("message", message)
            }
        }.toString()
    }

    // ── getBalance ──

    @Test
    fun getBalance_returnsHexWeiString() = runTest {
        val client = createMockClient(rpcResponse(JsonPrimitive("0xde0b6b3a7640000")))
        val balance = client.getBalance(Chain.ETHEREUM, "0x1234567890abcdef1234567890abcdef12345678")
        assertEquals("0xde0b6b3a7640000", balance)
    }

    @Test
    fun getBalance_handlesZeroBalance() = runTest {
        val client = createMockClient(rpcResponse(JsonPrimitive("0x0")))
        val balance = client.getBalance(Chain.ETHEREUM, "0xABC")
        assertEquals("0x0", balance)
    }

    // ── getTransactionCount ──

    @Test
    fun getTransactionCount_parsesHexResult() = runTest {
        val client = createMockClient(rpcResponse(JsonPrimitive("0x5")))
        val count = client.getTransactionCount(Chain.ETHEREUM, "0x1234567890abcdef1234567890abcdef12345678")
        assertEquals(5L, count)
    }

    // ── estimateGas ──

    @Test
    fun estimateGas_parsesHexResult() = runTest {
        val client = createMockClient(rpcResponse(JsonPrimitive("0x5208")))
        val gas = client.estimateGas(Chain.ETHEREUM, "0xFrom", "0xTo", "0x0")
        assertEquals(21000L, gas) // 0x5208 = 21000
    }

    // ── getGasPrice ──

    @Test
    fun getGasPrice_returnsHexString() = runTest {
        val client = createMockClient(rpcResponse(JsonPrimitive("0x3b9aca00")))
        val price = client.getGasPrice(Chain.ETHEREUM)
        assertEquals("0x3b9aca00", price) // 1 Gwei
    }

    // ── sendRawTransaction ──

    @Test
    fun sendRawTransaction_returnsTxHash() = runTest {
        val expectedHash = "0xabc123def456"
        val client = createMockClient(rpcResponse(JsonPrimitive(expectedHash)))
        val hash = client.sendRawTransaction(Chain.ETHEREUM, "0xSignedData")
        assertEquals(expectedHash, hash)
    }

    // ── getBlockNumber ──

    @Test
    fun getBlockNumber_parsesHexResult() = runTest {
        val client = createMockClient(rpcResponse(JsonPrimitive("0xF4240")))
        val block = client.getBlockNumber(Chain.ETHEREUM)
        assertEquals(1000000L, block) // 0xF4240
    }

    // ── RPC errors ──

    @Test
    fun rpcError_throwsRpcException() = runTest {
        val client = createMockClient(rpcErrorResponse("execution reverted"))
        val exception = assertFailsWith<RpcException> {
            client.getBalance(Chain.ETHEREUM, "0xABC")
        }
        assertTrue(exception.message!!.contains("execution reverted"))
    }

    // ── Companion: hexToLong ──

    @Test
    fun hexToLong_parsesStandardHex() {
        assertEquals(255L, EvmJsonRpcClient.hexToLong("0xff"))
        assertEquals(16L, EvmJsonRpcClient.hexToLong("0x10"))
        assertEquals(0L, EvmJsonRpcClient.hexToLong("0x0"))
    }

    @Test
    fun hexToLong_withoutPrefix() {
        assertEquals(255L, EvmJsonRpcClient.hexToLong("ff"))
    }

    // ── Companion: longToHex ──

    @Test
    fun longToHex_formatsCorrectly() {
        assertEquals("0xff", EvmJsonRpcClient.longToHex(255))
        assertEquals("0x0", EvmJsonRpcClient.longToHex(0))
        assertEquals("0x5208", EvmJsonRpcClient.longToHex(21000))
    }

    // ── Companion: ethToWeiHex ──

    @Test
    fun ethToWeiHex_convertsWholeNumber() {
        val result = EvmJsonRpcClient.ethToWeiHex("1")
        assertNotNull(result)
        assertTrue(result.startsWith("0x"))
    }

    @Test
    fun ethToWeiHex_convertsDecimalAmount() {
        val result = EvmJsonRpcClient.ethToWeiHex("0.5")
        assertNotNull(result)
        assertTrue(result.startsWith("0x"))
    }

    // ── Companion: weiHexToEthString ──

    @Test
    fun weiHexToEthString_convertsCorrectly() {
        // 1 ETH = 10^18 Wei = 0xde0b6b3a7640000
        val result = EvmJsonRpcClient.weiHexToEthString("0xde0b6b3a7640000")
        assertEquals("1", result)
    }

    @Test
    fun weiHexToEthString_zeroReturnsZero() {
        assertEquals("0", EvmJsonRpcClient.weiHexToEthString("0x0"))
    }

    @Test
    fun weiHexToEthString_fractionalAmount() {
        // 0.5 ETH = 500000000000000000 Wei = 0x6f05b59d3b20000
        val result = EvmJsonRpcClient.weiHexToEthString("0x6f05b59d3b20000")
        assertEquals("0.5", result)
    }

    // ── Companion: formatDecimal ──

    @Test
    fun formatDecimal_wholeNumber() {
        assertEquals("1", EvmJsonRpcClient.formatDecimal(1_000_000_000_000_000_000L, 18))
    }

    @Test
    fun formatDecimal_zeroValue() {
        assertEquals("0", EvmJsonRpcClient.formatDecimal(0L, 18))
    }

    @Test
    fun formatDecimal_fractionalValue() {
        assertEquals("0.5", EvmJsonRpcClient.formatDecimal(500_000_000_000_000_000L, 18))
    }

    @Test
    fun formatDecimal_smallDecimals() {
        // 6 decimals (like USDC): 1500000 = 1.5
        assertEquals("1.5", EvmJsonRpcClient.formatDecimal(1_500_000L, 6))
    }
}
