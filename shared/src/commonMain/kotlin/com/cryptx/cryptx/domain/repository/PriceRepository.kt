package com.cryptx.cryptx.domain.repository

import com.cryptx.cryptx.domain.model.PriceInfo

/**
 * Repository for fetching cryptocurrency prices.
 */
interface PriceRepository {
    /**
     * Get the current USD price for a single symbol.
     */
    suspend fun getPrice(symbol: String): PriceInfo?

    /**
     * Get current USD prices for multiple symbols.
     */
    suspend fun getPrices(symbols: List<String>): Map<String, PriceInfo>

    /**
     * Get cached price if available and not expired.
     */
    suspend fun getCachedPrice(symbol: String): PriceInfo?
}
