package com.cryptx.cryptx.domain

import com.cryptx.cryptx.core.util.BigDecimalString

/** Simple latest price for a symbol using BigDecimalString for precision */
data class SymbolPrice(
    val symbol: String,
    val price: BigDecimalString,
    val timestamp: Long = 0L
)

/** Price history candle using BigDecimalString for precise values */
data class PriceCandle(
    val timestamp: Long,
    val open: BigDecimalString,
    val high: BigDecimalString,
    val low: BigDecimalString,
    val close: BigDecimalString,
    val change: BigDecimalString
)

/** Historical price series for a symbol */
data class PriceHistory(
    val symbol: String,
    val candles: List<PriceCandle>
)
