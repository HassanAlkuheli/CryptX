package com.cryptx.cryptx.viewmodel

import com.cryptx.cryptx.domain.Holding
import com.cryptx.cryptx.domain.PriceHistory
import com.cryptx.cryptx.domain.SymbolPrice
import com.cryptx.cryptx.repository.SymbolPriceRepository
import com.cryptx.cryptx.repository.SymbolPriceRepositoryImpl
import com.cryptx.cryptx.repository.WalletRepositoryImpl
import com.cryptx.cryptx.usecase.GetHoldingUseCase
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class HoldingViewModelTest {

    @Test
    fun loadHolding_existingSymbol_setsHolding() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val usecase = GetHoldingUseCase(WalletRepositoryImpl(), SymbolPriceRepositoryImpl())
        val vm = HoldingViewModel(usecase, dispatcher)

        vm.loadHolding("BTC")
        testScheduler.advanceUntilIdle()

        val state = vm.state.value
        assertNotNull(state.holding)
        assertEquals("BTC", state.holding?.symbol)
    }

    @Test
    fun loadHolding_missingSymbol_setsNull() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val usecase = GetHoldingUseCase(WalletRepositoryImpl(), SymbolPriceRepositoryImpl())
        val vm = HoldingViewModel(usecase, dispatcher)

        vm.loadHolding("UNKNOWN")
        testScheduler.advanceUntilIdle()

        val state = vm.state.value
        assertNull(state.holding)
    }

    @Test
    fun loadHolding_setsIsLoadingFalseAfterComplete() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val usecase = GetHoldingUseCase(WalletRepositoryImpl(), SymbolPriceRepositoryImpl())
        val vm = HoldingViewModel(usecase, dispatcher)

        vm.loadHolding("BTC")
        testScheduler.advanceUntilIdle()

        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun loadHolding_setsErrorOnFailure() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val failingPriceRepo = object : SymbolPriceRepository {
            override suspend fun getAllPrices(): List<com.cryptx.cryptx.domain.SymbolPrice> = throw Exception("Price fetch failed")
            override suspend fun getPriceBySymbol(symbol: String): com.cryptx.cryptx.domain.SymbolPrice? = throw Exception("Price fetch failed")
            override suspend fun getPriceHistory(symbol: String): com.cryptx.cryptx.domain.PriceHistory? = throw Exception("Price fetch failed")
        }
        val usecase = GetHoldingUseCase(WalletRepositoryImpl(), failingPriceRepo)
        val vm = HoldingViewModel(usecase, dispatcher)

        vm.loadHolding("BTC")
        testScheduler.advanceUntilIdle()

        val state = vm.state.value
        assertFalse(state.isLoading)
        assertNotNull(state.error)
    }
}
