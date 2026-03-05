package com.cryptx.cryptx.usecase

import com.cryptx.cryptx.repository.FakeWalletRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class GetWalletUseCaseTest {

    private val walletRepository = FakeWalletRepository()
    private val useCase = GetWalletUseCase(walletRepository)

    @Test
    fun execute_returns_wallet_with_correct_address_and_balance() = runTest {
        val wallet = useCase.execute()
        assertEquals("0xFakeAddress1234567890", wallet.address)
        assertEquals("100", wallet.totalBalance)
    }

    @Test
    fun execute_returns_wallet_with_balances_list() = runTest {
        val wallet = useCase.execute()
        assertTrue(wallet.balances.isNotEmpty())
        assertEquals("BTC", wallet.balances.first().symbol)
        assertEquals("1", wallet.balances.first().quantity)
    }

    @Test
    fun execute_throws_when_repository_fails() = runTest {
        walletRepository.shouldFail = true
        assertFailsWith<Exception> {
            useCase.execute()
        }
        walletRepository.shouldFail = false
    }

    @Test
    fun getPriceHistory_returns_history_for_symbol() = runTest {
        val history = useCase.getPriceHistory("BTC")
        assertEquals("BTC", history.symbol)
    }
}