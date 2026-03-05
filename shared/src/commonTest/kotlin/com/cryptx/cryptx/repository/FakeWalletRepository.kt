package com.cryptx.cryptx.repository

import com.cryptx.cryptx.core.util.BigDecimalString
import com.cryptx.cryptx.domain.BalanceItem
import com.cryptx.cryptx.domain.PriceHistory
import com.cryptx.cryptx.domain.Transaction
import com.cryptx.cryptx.domain.TransactionStatus
import com.cryptx.cryptx.domain.Wallet

/**
 * Fake WalletRepository for unit testing.
 */
class FakeWalletRepository : WalletRepository {

    private val fakeAddress = "0xFakeAddress1234567890"
    private val fakeBalances = listOf(
        BalanceItem(
            symbol = "BTC",
            name = "Bitcoin",
            quantity = "1",
            price = "100",
            totalValue = "100"
        )
    )
    private val fakeWallet = Wallet(
        address = fakeAddress,
        balances = fakeBalances
    )
    private val transactions = mutableListOf<Transaction>()
    private var txCounter = 1

    var shouldFail = false

    override suspend fun getAddress(): String = fakeAddress

    override suspend fun getWallet(): Wallet {
        if (shouldFail) throw Exception("Fake wallet error")
        return fakeWallet
    }

    override suspend fun getBalances(): List<BalanceItem> = fakeBalances

    override suspend fun getBalanceBySymbol(symbol: String): BalanceItem? =
        fakeBalances.find { it.symbol == symbol }

    override suspend fun getPriceHistory(symbol: String): PriceHistory =
        PriceHistory(symbol = symbol, candles = emptyList())

    override suspend fun sendTransaction(to: String, amount: BigDecimalString, symbol: String): Result<Transaction> {
        if (shouldFail) return Result.failure(Exception("Fake send error"))
        val tx = Transaction(
            id = "fake_tx_${txCounter++}",
            from = fakeAddress,
            to = to,
            amount = amount,
            symbol = symbol,
            status = TransactionStatus.PENDING
        )
        transactions.add(tx)
        return Result.success(tx)
    }
}
