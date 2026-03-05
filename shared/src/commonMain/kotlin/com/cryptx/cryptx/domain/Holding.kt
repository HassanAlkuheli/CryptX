package com.cryptx.cryptx.domain

import com.cryptx.cryptx.core.util.BigDecimalString

/**
 * Represents a holding for a symbol combining balance and price information
 */
data class Holding(
    val symbol: String,
    val name: String,
    val amount: BigDecimalString,
    val currentPrice: BigDecimalString,
    val eqToUsdt: BigDecimalString,
    val priceHistory: PriceHistory?
)
