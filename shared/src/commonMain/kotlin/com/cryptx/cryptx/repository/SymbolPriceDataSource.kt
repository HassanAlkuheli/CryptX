package com.cryptx.cryptx.repository

import com.cryptx.cryptx.domain.PriceCandle
import com.cryptx.cryptx.domain.PriceHistory
import com.cryptx.cryptx.domain.SymbolPrice

/**
 * DataSource providing mock symbol price and price history data
 */
object SymbolPriceDataSource {

    private val symbolPrices = listOf(
        SymbolPrice(symbol = "BTC", price = "42000", timestamp = 1704931200000L),
        SymbolPrice(symbol = "ETH", price = "2200", timestamp = 1704931200000L),
        SymbolPrice(symbol = "SOL", price = "98", timestamp = 1704931200000L),
        SymbolPrice(symbol = "USDT", price = "1", timestamp = 1704931200000L),
        SymbolPrice(symbol = "ADA", price = "0.45", timestamp = 1704931200000L)
    )

    private val priceHistories = mapOf(
        "BTC" to PriceHistory(
            symbol = "BTC",
            candles = listOf(
                PriceCandle(timestamp = 1704844800000L, open = "41000", high = "42500", low = "40800", close = "42000", change = "2.44"),
                PriceCandle(timestamp = 1704758400000L, open = "40500", high = "41200", low = "40000", close = "41000", change = "1.23"),
                PriceCandle(timestamp = 1704672000000L, open = "40000", high = "40800", low = "39500", close = "40500", change = "1.25"),
                PriceCandle(timestamp = 1704585600000L, open = "39800", high = "40200", low = "39200", close = "40000", change = "0.50"),
                PriceCandle(timestamp = 1704499200000L, open = "39500", high = "40000", low = "39000", close = "39800", change = "0.76")
            )
        ),
        "ETH" to PriceHistory(
            symbol = "ETH",
            candles = listOf(
                PriceCandle(timestamp = 1704844800000L, open = "2150", high = "2250", low = "2100", close = "2200", change = "2.33"),
                PriceCandle(timestamp = 1704758400000L, open = "2100", high = "2180", low = "2050", close = "2150", change = "2.38"),
                PriceCandle(timestamp = 1704672000000L, open = "2080", high = "2120", low = "2000", close = "2100", change = "0.96"),
                PriceCandle(timestamp = 1704585600000L, open = "2050", high = "2100", low = "2020", close = "2080", change = "1.46"),
                PriceCandle(timestamp = 1704499200000L, open = "2000", high = "2060", low = "1980", close = "2050", change = "2.50")
            )
        ),
        "SOL" to PriceHistory(
            symbol = "SOL",
            candles = listOf(
                PriceCandle(timestamp = 1704844800000L, open = "95", high = "100", low = "93", close = "98", change = "3.16"),
                PriceCandle(timestamp = 1704758400000L, open = "92", high = "96", low = "90", close = "95", change = "3.26"),
                PriceCandle(timestamp = 1704672000000L, open = "90", high = "93", low = "88", close = "92", change = "2.22"),
                PriceCandle(timestamp = 1704585600000L, open = "88", high = "91", low = "86", close = "90", change = "2.27"),
                PriceCandle(timestamp = 1704499200000L, open = "85", high = "89", low = "84", close = "88", change = "3.53")
            )
        )
    )

    fun getAllPrices(): List<SymbolPrice> = symbolPrices

    fun getPriceBySymbol(symbol: String): SymbolPrice? =
        symbolPrices.find { it.symbol == symbol }

    fun getPriceHistory(symbol: String): PriceHistory? =
        priceHistories[symbol]
}
