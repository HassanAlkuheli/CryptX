package com.cryptx.cryptx.domain

import com.cryptx.cryptx.core.util.BigDecimalString
import com.cryptx.cryptx.core.util.DecimalOps
import com.cryptx.cryptx.core.util.ZERO_DECIMAL

/** Wallet aggregate with BigDecimalString-based balances */
data class Wallet(
    val address: String,
    val balances: List<BalanceItem>
) {
    val totalBalance: BigDecimalString
        get() = balances.fold(ZERO_DECIMAL) { acc, item -> DecimalOps.add(acc, item.totalValue) }
}
