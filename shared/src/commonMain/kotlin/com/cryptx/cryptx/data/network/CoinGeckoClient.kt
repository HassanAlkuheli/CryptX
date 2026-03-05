package com.cryptx.cryptx.data.network

import com.cryptx.cryptx.core.config.ApiConfig
import com.cryptx.cryptx.core.network.HttpClientFactory
import com.cryptx.cryptx.domain.model.PriceInfo
import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import kotlinx.datetime.Clock
import kotlinx.serialization.json.*

/**
 * CoinGecko API client for fetching cryptocurrency prices.
 * Uses the free /api/v3 endpoints with rate-limiting-aware caching.
 */
class CoinGeckoClient(
    private val client: HttpClient = HttpClientFactory.create()
) {
    private val json = HttpClientFactory.json
    private val baseUrl = ApiConfig.coinGeckoApiBase()

    // Simple in-memory cache
    private val priceCache = mutableMapOf<String, CachedPrice>()
    private val cacheDurationMs = 60_000L // 1 minute

    /**
     * CoinGecko ID mapping from common symbol.
     */
    private val symbolToId = mapOf(
        "BTC" to "bitcoin",
        "ETH" to "ethereum",
        "MATIC" to "matic-network",
        "BNB" to "binancecoin",
        "SOL" to "solana",
        "USDT" to "tether",
        "USDC" to "usd-coin",
        "DAI" to "dai"
    )

    /**
     * Get price for a single symbol.
     */
    suspend fun getPrice(symbol: String): PriceInfo? {
        val cached = getCachedPrice(symbol)
        if (cached != null) return cached

        val id = symbolToId[symbol.uppercase()] ?: return null
        return fetchPrices(listOf(id))[symbol.uppercase()]
    }

    /**
     * Get prices for multiple symbols in a single API call.
     */
    suspend fun getPrices(symbols: List<String>): Map<String, PriceInfo> {
        val now = Clock.System.now().toEpochMilliseconds()
        val needed = mutableListOf<String>()
        val result = mutableMapOf<String, PriceInfo>()

        // Check cache first
        for (symbol in symbols) {
            val cached = priceCache[symbol.uppercase()]
            if (cached != null && (now - cached.fetchedAt) < cacheDurationMs) {
                result[symbol.uppercase()] = cached.priceInfo
            } else {
                needed.add(symbol.uppercase())
            }
        }

        if (needed.isNotEmpty()) {
            val ids = needed.mapNotNull { symbolToId[it] }
            if (ids.isNotEmpty()) {
                val fetched = fetchPrices(ids)
                result.putAll(fetched)
            }
        }

        return result
    }

    /**
     * Get cached price if available and fresh.
     */
    fun getCachedPrice(symbol: String): PriceInfo? {
        val cached = priceCache[symbol.uppercase()] ?: return null
        val now = Clock.System.now().toEpochMilliseconds()
        return if ((now - cached.fetchedAt) < cacheDurationMs) cached.priceInfo else null
    }

    // ── Internal ────────────────────────────────────────────────────

    private suspend fun fetchPrices(coinGeckoIds: List<String>): Map<String, PriceInfo> {
        val idsParam = coinGeckoIds.joinToString(",")
        val url = "$baseUrl/simple/price?ids=$idsParam&vs_currencies=usd&include_24hr_change=true"

        return try {
            val response = client.get(url)
            val body = json.parseToJsonElement(response.bodyAsText()).jsonObject
            val now = Clock.System.now().toEpochMilliseconds()
            val result = mutableMapOf<String, PriceInfo>()

            // Reverse lookup: coinGeckoId -> symbol
            val idToSymbol = symbolToId.entries.associate { (k, v) -> v to k }

            for ((geckoId, data) in body) {
                val symbol = idToSymbol[geckoId] ?: continue
                val obj = data.jsonObject
                val usdPrice = obj["usd"]?.jsonPrimitive?.content ?: continue
                val change24h = obj["usd_24h_change"]?.jsonPrimitive?.contentOrNull

                val priceInfo = PriceInfo(
                    symbol = symbol,
                    usdPrice = usdPrice,
                    change24h = change24h,
                    lastUpdated = now
                )
                result[symbol] = priceInfo
                priceCache[symbol] = CachedPrice(priceInfo, now)
            }

            result
        } catch (e: Exception) {
            // Return empty on failure — callers should handle gracefully
            emptyMap()
        }
    }

    /**
     * Search for token info by contract address on a specific platform.
     * Useful for ERC-20 tokens.
     */
    suspend fun getTokenInfo(platform: String, contractAddress: String): TokenInfo? {
        return try {
            val url = "$baseUrl/coins/$platform/contract/$contractAddress"
            val response = client.get(url)
            val body = json.parseToJsonElement(response.bodyAsText()).jsonObject

            TokenInfo(
                id = body["id"]?.jsonPrimitive?.content ?: "",
                symbol = body["symbol"]?.jsonPrimitive?.content?.uppercase() ?: "",
                name = body["name"]?.jsonPrimitive?.content ?: "",
                decimals = body["detail_platforms"]?.jsonObject
                    ?.values?.firstOrNull()?.jsonObject
                    ?.get("decimal_place")?.jsonPrimitive?.intOrNull ?: 18,
                currentPriceUsd = body["market_data"]?.jsonObject
                    ?.get("current_price")?.jsonObject
                    ?.get("usd")?.jsonPrimitive?.contentOrNull
            )
        } catch (_: Exception) {
            null
        }
    }

    private data class CachedPrice(
        val priceInfo: PriceInfo,
        val fetchedAt: Long
    )
}

data class TokenInfo(
    val id: String,
    val symbol: String,
    val name: String,
    val decimals: Int,
    val currentPriceUsd: String?
)
