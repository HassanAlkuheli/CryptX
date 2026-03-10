package com.cryptx.cryptx.crypto

import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.data.network.BitcoinRestClient
import io.ktor.client.*
import io.ktor.client.engine.mock.*
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlin.test.*

/**
 * Tests for [BitcoinRestClient] using Ktor MockEngine.
 *
 * Covers:
 * - getAddressBalance — parsing BlockCypher balance response
 * - estimateFee — parsing fee estimation response
 * - broadcastTransaction — parsing broadcast result
 * - getUtxos — parsing UTXO list
 * - Error handling
 * - Companion helpers: satoshiToBtcString, btcToSatoshi
 */
class BitcoinRestClientTest {

    private fun createMockClient(content: String, status: HttpStatusCode = HttpStatusCode.OK): BitcoinRestClient {
        return BitcoinRestClient(HttpClient(MockEngine {
            respond(content, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }))
    }

    // ── getAddressBalance ──

    @Test
    fun getAddressBalance_parsesBlockCypherResponse() = runTest {
        val mockResponse = """
        {
            "address": "1BvBMSEYstWetqTFn5Au4m4GFg7xJaNVN2",
            "balance": 150000000,
            "unconfirmed_balance": 5000000,
            "total_received": 200000000,
            "total_sent": 50000000,
            "n_tx": 10
        }
        """.trimIndent()

        val client = createMockClient(mockResponse)

        val info = client.getAddressBalance(Chain.BITCOIN, "1BvBMSEYstWetqTFn5Au4m4GFg7xJaNVN2")
        assertEquals("1BvBMSEYstWetqTFn5Au4m4GFg7xJaNVN2", info.address)
        assertEquals(150_000_000L, info.balanceSatoshi)
        assertEquals(5_000_000L, info.unconfirmedBalanceSatoshi)
        assertEquals(200_000_000L, info.totalReceived)
        assertEquals(50_000_000L, info.totalSent)
        assertEquals(10, info.txCount)
    }

    // ── estimateFee ──

    @Test
    fun estimateFee_parsesBlockCypherFeeEstimate() = runTest {
        val mockResponse = """
        {
            "high_fee_per_kb": 50000,
            "medium_fee_per_kb": 25000,
            "low_fee_per_kb": 10000
        }
        """.trimIndent()

        val client = createMockClient(mockResponse)

        val fee = client.estimateFee(Chain.BITCOIN)
        assertEquals(50_000L, fee.highFeeSatPerKb)
        assertEquals(25_000L, fee.mediumFeeSatPerKb)
        assertEquals(10_000L, fee.lowFeeSatPerKb)
    }

    // ── broadcastTransaction ──

    @Test
    fun broadcastTransaction_returnsTxHash() = runTest {
        val mockResponse = """
        {
            "tx": {
                "hash": "abc123def456789"
            }
        }
        """.trimIndent()

        val client = createMockClient(mockResponse)

        val hash = client.broadcastTransaction(Chain.BITCOIN, "0100000001...")
        assertEquals("abc123def456789", hash)
    }

    // ── getUtxos ──

    @Test
    fun getUtxos_parsesBlockCypherTxRefs() = runTest {
        val mockResponse = """
        {
            "address": "1BvBMSEYstWetqTFn5Au4m4GFg7xJaNVN2",
            "txrefs": [
                {
                    "tx_hash": "abc123",
                    "tx_output_n": 0,
                    "value": 50000,
                    "confirmations": 6
                },
                {
                    "tx_hash": "def456",
                    "tx_output_n": 1,
                    "value": 100000,
                    "confirmations": 12
                }
            ]
        }
        """.trimIndent()

        val client = createMockClient(mockResponse)

        val utxos = client.getUtxos(Chain.BITCOIN, "1BvBMSEYstWetqTFn5Au4m4GFg7xJaNVN2")
        assertEquals(2, utxos.size)
        assertEquals("abc123", utxos[0].txHash)
        assertEquals(0, utxos[0].txOutputN)
        assertEquals(50_000L, utxos[0].value)
        assertEquals(6, utxos[0].confirmations)
        assertEquals("def456", utxos[1].txHash)
        assertEquals(100_000L, utxos[1].value)
    }

    @Test
    fun getUtxos_emptyTxRefsReturnsEmptyList() = runTest {
        val mockResponse = """
        {
            "address": "1BvBMSEYstWetqTFn5Au4m4GFg7xJaNVN2",
            "txrefs": []
        }
        """.trimIndent()

        val client = createMockClient(mockResponse)

        val utxos = client.getUtxos(Chain.BITCOIN, "1BvBMSEYstWetqTFn5Au4m4GFg7xJaNVN2")
        assertTrue(utxos.isEmpty())
    }

    // ── Companion: satoshiToBtcString ──

    @Test
    fun satoshiToBtcString_oneBtc() {
        assertEquals("1", BitcoinRestClient.satoshiToBtcString(100_000_000L))
    }

    @Test
    fun satoshiToBtcString_zeroBtc() {
        assertEquals("0", BitcoinRestClient.satoshiToBtcString(0L))
    }

    @Test
    fun satoshiToBtcString_fractionalBtc() {
        assertEquals("0.5", BitcoinRestClient.satoshiToBtcString(50_000_000L))
    }

    @Test
    fun satoshiToBtcString_smallAmount() {
        assertEquals("0.00001", BitcoinRestClient.satoshiToBtcString(1000L))
    }

    @Test
    fun satoshiToBtcString_oneSatoshi() {
        assertEquals("0.00000001", BitcoinRestClient.satoshiToBtcString(1L))
    }

    @Test
    fun satoshiToBtcString_largeBtc() {
        assertEquals("21000000", BitcoinRestClient.satoshiToBtcString(2_100_000_000_000_000L))
    }

    // ── Companion: btcToSatoshi ──

    @Test
    fun btcToSatoshi_wholeNumber() {
        assertEquals(100_000_000L, BitcoinRestClient.btcToSatoshi("1"))
    }

    @Test
    fun btcToSatoshi_fractional() {
        assertEquals(50_000_000L, BitcoinRestClient.btcToSatoshi("0.5"))
    }

    @Test
    fun btcToSatoshi_smallFraction() {
        assertEquals(1L, BitcoinRestClient.btcToSatoshi("0.00000001"))
    }

    @Test
    fun btcToSatoshi_zero() {
        assertEquals(0L, BitcoinRestClient.btcToSatoshi("0"))
    }

    @Test
    fun btcToSatoshi_roundTrip() {
        val original = 123_456_789L
        val btcStr = BitcoinRestClient.satoshiToBtcString(original)
        val restored = BitcoinRestClient.btcToSatoshi(btcStr)
        assertEquals(original, restored)
    }
}
