package com.cryptx.cryptx.data.blockchain

import com.cryptx.cryptx.data.local.CryptXDatabase
import com.cryptx.cryptx.data.network.CoinGeckoClient
import com.cryptx.cryptx.domain.model.PriceInfo
import com.cryptx.cryptx.domain.repository.PriceRepository
import kotlinx.datetime.Clock

/**
 * PriceRepository implementation using CoinGecko API with SQLDelight price_cache
 * for persistent caching with a 60-second TTL.
 */
class CoinGeckoPriceRepository(
    private val coinGeckoClient: CoinGeckoClient = CoinGeckoClient(),
    private val database: CryptXDatabase? = null
) : PriceRepository {

    private val cacheTtlMs = 60_000L // 60 seconds

    override suspend fun getPrice(symbol: String): PriceInfo? {
        // 1. Check SQLDelight cache first
        val cached = getFromDbCache(symbol.uppercase())
        if (cached != null) return cached

        // 2. Fetch from network
        val price = coinGeckoClient.getPrice(symbol) ?: return null

        // 3. Persist to SQLDelight
        saveToDbCache(price)
        return price
    }

    override suspend fun getPrices(symbols: List<String>): Map<String, PriceInfo> {
        val now = Clock.System.now().toEpochMilliseconds()
        val result = mutableMapOf<String, PriceInfo>()
        val needed = mutableListOf<String>()

        // 1. Check DB cache for each symbol
        for (symbol in symbols) {
            val cached = getFromDbCache(symbol.uppercase())
            if (cached != null) {
                result[symbol.uppercase()] = cached
            } else {
                needed.add(symbol)
            }
        }

        // 2. Fetch missing from network
        if (needed.isNotEmpty()) {
            val fetched = coinGeckoClient.getPrices(needed)
            for ((sym, price) in fetched) {
                result[sym] = price
                saveToDbCache(price)
            }
        }

        return result
    }

    override suspend fun getCachedPrice(symbol: String): PriceInfo? {
        // First try SQLDelight, then in-memory
        return getFromDbCache(symbol.uppercase())
            ?: coinGeckoClient.getCachedPrice(symbol)
    }

    // ── SQLDelight helpers ──────────────────────────────────────────

    private fun getFromDbCache(symbol: String): PriceInfo? {
        val db = database ?: return null
        val now = Clock.System.now().toEpochMilliseconds()

        return try {
            val row = db.cryptXDatabaseQueries.getCachedPrice(symbol).executeAsOneOrNull()
                ?: return null

            // Check TTL: if stale, return null
            if ((now - row.last_updated) > cacheTtlMs) return null

            PriceInfo(
                symbol = row.symbol,
                usdPrice = row.usd_price,
                change24h = row.change_24h,
                lastUpdated = row.last_updated
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun saveToDbCache(price: PriceInfo) {
        val db = database ?: return
        try {
            db.cryptXDatabaseQueries.upsertPrice(
                symbol = price.symbol,
                usd_price = price.usdPrice,
                change_24h = price.change24h,
                last_updated = price.lastUpdated
            )
        } catch (_: Exception) {
            // Non-critical: if DB write fails, in-memory cache still works
        }
    }
}
