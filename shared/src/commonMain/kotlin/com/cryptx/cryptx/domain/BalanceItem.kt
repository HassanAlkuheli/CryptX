package com.cryptx.cryptx.domain

import com.cryptx.cryptx.core.util.BigDecimalString
import com.cryptx.cryptx.core.util.DecimalOps

/** Represents an asset balance using BigDecimalString for precise arithmetic */
data class BalanceItem(
    val symbol: String,
    val name: String,
    val quantity: BigDecimalString,
    val price: BigDecimalString,
    val totalValue: BigDecimalString = DecimalOps.multiply(quantity, price)
)
