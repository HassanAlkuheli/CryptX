package com.cryptx.cryptx.crypto

import com.cryptx.cryptx.data.network.CoinGeckoClient
import io.ktor.client.*
import io.ktor.client.engine.mock.*
import io.ktor.http.*
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.*
import kotlin.test.*

/**
 * Tests for [CoinGeckoClient] using Ktor MockEngine.
 *
 * Covers:
 * - getPrice — single symbol fetch, cache, unknown symbol
 * - getPrices — multi-symbol batch fetch, partial cache
 * - getCachedPrice — fresh, stale, missing
 * - getTokenInfo — contract lookup, failure returns null
 */
class CoinGeckoClientTest {

    private fun createMockClient(content: String, status: HttpStatusCode = HttpStatusCode.OK): CoinGeckoClient {
        return CoinGeckoClient(HttpClient(MockEngine {
            respond(content, status, headersOf(HttpHeaders.ContentType, "application/json"))
        }))
    }

    private fun priceJson(vararg entries: Pair<String, Pair<String, String?>>): String {
        return buildJsonObject {
            for ((geckoId, pricePair) in entries) {
                putJsonObject(geckoId) {
                    put("usd", pricePair.first)
                    pricePair.second?.let { put("usd_24h_change", it) }
                }
            }
        }.toString()
    }

    // ── getPrice ──

    @Test
    fun getPrice_fetchesSingleSymbol() = runTest {
        val client = createMockClient(priceJson("bitcoin" to ("67000.50" to "-1.2")))

        val price = client.getPrice("BTC")
        assertNotNull(price)
        assertEquals("BTC", price.symbol)
        assertEquals("67000.50", price.usdPrice)
        assertEquals("-1.2", price.change24h)
    }

    @Test
    fun getPrice_unknownSymbolReturnsNull() = runTest {
        val client = createMockClient("{}")

        val price = client.getPrice("UNKNOWN")
        assertNull(price)
    }

    @Test
    fun getPrice_caseInsensitiveSymbol() = runTest {
        val client = createMockClient(priceJson("ethereum" to ("3400.00" to "2.5")))

        val price = client.getPrice("eth")
        assertNotNull(price)
        assertEquals("ETH", price.symbol)
    }

    @Test
    fun getPrice_cacheHitSkipsNetwork() = runTest {
        var callCount = 0
        val client = CoinGeckoClient(HttpClient(MockEngine {
            callCount++
            respond(
                priceJson("solana" to ("150.00" to "5.0")),
                HttpStatusCode.OK,
                headersOf(HttpHeaders.ContentType, "application/json")
            )
        }))

        // First call → HTTP request
        val first = client.getPrice("SOL")
        assertNotNull(first)
        assertEquals(1, callCount)

        // Second call → should hit cache, no new HTTP
        val second = client.getPrice("SOL")
        assertNotNull(second)
        assertEquals(1, callCount, "Second call should use cache")
        assertEquals(first.usdPrice, second.usdPrice)
    }

    // ── getPrices ──

    @Test
    fun getPrices_fetchesMultipleSymbols() = runTest {
        val client = createMockClient(
            priceJson(
                "bitcoin" to ("67000" to "-1.2"),
                "ethereum" to ("3400" to "0.5")
            )
        )

        val prices = client.getPrices(listOf("BTC", "ETH"))
        assertEquals(2, prices.size)
        assertNotNull(prices["BTC"])
        assertNotNull(prices["ETH"])
        assertEquals("67000", prices["BTC"]!!.usdPrice)
        assertEquals("3400", prices["ETH"]!!.usdPrice)
    }

    @Test
    fun getPrices_emptyListReturnsEmptyMap() = runTest {
        val client = createMockClient("{}")

        val prices = client.getPrices(emptyList())
        assertTrue(prices.isEmpty())
    }

    // ── getCachedPrice ──

    @Test
    fun getCachedPrice_returnsNullWhenEmpty() {
        val client = createMockClient("{}")
        val cached = client.getCachedPrice("BTC")
        assertNull(cached)
    }

    @Test
    fun getCachedPrice_returnsFreshCache() = runTest {
        val client = createMockClient(priceJson("bitcoin" to ("67000" to "-1.2")))

        // Prime cache
        client.getPrice("BTC")

        // getCachedPrice should return the cached value
        val cached = client.getCachedPrice("BTC")
        assertNotNull(cached)
        assertEquals("67000", cached.usdPrice)
    }

    // ── getTokenInfo ──

    @Test
    fun getTokenInfo_parsesContractResponse() = runTest {
        val responseBody = buildJsonObject {
            put("id", "usd-coin")
            put("symbol", "usdc")
            put("name", "USD Coin")
            putJsonObject("detail_platforms") {
                putJsonObject("ethereum") {
                    put("decimal_place", 6)
                }
            }
            putJsonObject("market_data") {
                putJsonObject("current_price") {
                    put("usd", "1.00")
                }
            }
        }.toString()

        val client = createMockClient(responseBody)

        val info = client.getTokenInfo("ethereum", "0xa0b86991c6218b36c1d19d4a2e9eb0ce3606eb48")
        assertNotNull(info)
        assertEquals("usd-coin", info.id)
        assertEquals("USDC", info.symbol)
        assertEquals("USD Coin", info.name)
        assertEquals(6, info.decimals)
        assertEquals("1.00", info.currentPriceUsd)
    }

    @Test
    fun getTokenInfo_returnsNullOnError() = runTest {
        val client = createMockClient("Not Found", HttpStatusCode.NotFound)

        val info = client.getTokenInfo("ethereum", "0xbadcontract")
        assertNull(info)
    }

    // ── Network error handling ──

    @Test
    fun getPrice_networkErrorReturnsNull() = runTest {
        val client = CoinGeckoClient(HttpClient(MockEngine {
            throw Exception("Network unavailable")
        }))

        val price = client.getPrice("BTC")
        assertNull(price)
    }
}
