package com.cryptx.cryptx.repository

import com.cryptx.cryptx.domain.BalanceItem

/**
 * DataSource providing mock balance item data
 */
object BalanceItemDataSource {

    private val balanceItems = listOf(
        BalanceItem(
            symbol = "BTC",
            name = "Bitcoin",
            quantity = "1.5",
            price = "42000"
        ),
        BalanceItem(
            symbol = "ETH",
            name = "Ethereum",
            quantity = "10",
            price = "2200"
        ),
        BalanceItem(
            symbol = "SOL",
            name = "Solana",
            quantity = "50",
            price = "98"
        ),
        BalanceItem(
            symbol = "USDT",
            name = "Tether",
            quantity = "5000",
            price = "1"
        ),
        BalanceItem(
            symbol = "ADA",
            name = "Cardano",
            quantity = "2000",
            price = "0.45"
        )
    )

    fun getAll(): List<BalanceItem> = balanceItems

    fun getBySymbol(symbol: String): BalanceItem? =
        balanceItems.find { it.symbol == symbol }
}
