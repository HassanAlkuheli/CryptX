package com.cryptx.cryptx.usecase

import com.cryptx.cryptx.repository.FakeNetworkRepository
import com.cryptx.cryptx.repository.FakeWalletRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class SendTransactionUseCaseTest {

    private val walletRepository = FakeWalletRepository()
    private val networkRepository = FakeNetworkRepository()
    private val validateAddressUseCase = ValidateAddressUseCase()
    private val useCase = SendTransactionUseCase(walletRepository, networkRepository, validateAddressUseCase)

    // Valid 42-char EVM address for tests
    private val validEvmAddress = "0x1234567890abcdef1234567890abcdef12345678"

    @Test
    fun execute_returns_success_for_valid_transaction() = runTest {
        val result = useCase.execute(validEvmAddress, "0.5", "BTC")
        assertTrue(result.isSuccess)
        val transaction = result.getOrNull()!!
        assertEquals("0xFakeAddress1234567890", transaction.from)
        assertEquals(validEvmAddress, transaction.to)
        assertEquals("0.5", transaction.amount)
    }

    @Test
    fun execute_returns_failure_for_invalid_address() = runTest {
        val result = useCase.execute("InvalidAddress", "10", "BTC")
        assertTrue(result.isFailure)
        assertEquals("Invalid address", result.exceptionOrNull()?.message)
    }

    @Test
    fun execute_returns_failure_for_insufficient_balance() = runTest {
        val result = useCase.execute(validEvmAddress, "200", "BTC")
        assertTrue(result.isFailure)
        assertEquals("Insufficient balance for BTC", result.exceptionOrNull()?.message)
    }

    @Test
    fun execute_returns_failure_when_network_unavailable() = runTest {
        networkRepository.networkAvailable = false
        val result = useCase.execute(validEvmAddress, "0.5", "BTC")
        assertTrue(result.isFailure)
        assertEquals("No network", result.exceptionOrNull()?.message)
        networkRepository.networkAvailable = true
    }

    @Test
    fun execute_returns_failure_for_unknown_symbol() = runTest {
        val result = useCase.execute(validEvmAddress, "1", "DOGE")
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()?.message?.contains("not found") == true)
    }

    @Test
    fun execute_throws_when_repository_fails() = runTest {
        walletRepository.shouldFail = true
        assertFailsWith<Exception> {
            useCase.execute(validEvmAddress, "0.5", "BTC")
        }
        walletRepository.shouldFail = false
    }
}