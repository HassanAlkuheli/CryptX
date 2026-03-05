package com.cryptx.cryptx.viewmodel

import com.cryptx.cryptx.repository.FakeWalletRepository
import com.cryptx.cryptx.repository.WalletRepositoryImpl
import com.cryptx.cryptx.usecase.GetWalletUseCase
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WalletViewModelTest {

    @Test
    fun loadWallet_populatesState() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val usecase = GetWalletUseCase(WalletRepositoryImpl())
        val vm = WalletViewModel(usecase, dispatcher)

        vm.loadWallet()
        testScheduler.advanceUntilIdle()

        val state = vm.state.value
        assertTrue(state.holdings.isNotEmpty())
        assertTrue(state.address.startsWith("0x"))
    }

    @Test
    fun loadWallet_setsIsLoadingFalseAfterComplete() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val usecase = GetWalletUseCase(FakeWalletRepository())
        val vm = WalletViewModel(usecase, dispatcher)

        vm.loadWallet()
        testScheduler.advanceUntilIdle()

        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun loadWallet_setsErrorOnFailure() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val fakeRepo = FakeWalletRepository()
        fakeRepo.shouldFail = true
        val usecase = GetWalletUseCase(fakeRepo)
        val vm = WalletViewModel(usecase, dispatcher)

        vm.loadWallet()
        testScheduler.advanceUntilIdle()

        val state = vm.state.value
        assertFalse(state.isLoading)
        assertEquals("Fake wallet error", state.error)
    }

    @Test
    fun loadWallet_clearsErrorOnSuccess() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val fakeRepo = FakeWalletRepository()
        val usecase = GetWalletUseCase(fakeRepo)
        val vm = WalletViewModel(usecase, dispatcher)

        // First: trigger error
        fakeRepo.shouldFail = true
        vm.loadWallet()
        testScheduler.advanceUntilIdle()
        assertEquals("Fake wallet error", vm.state.value.error)

        // Second: succeed → error should clear
        fakeRepo.shouldFail = false
        vm.loadWallet()
        testScheduler.advanceUntilIdle()
        assertNull(vm.state.value.error)
        assertTrue(vm.state.value.holdings.isNotEmpty())
    }

    @Test
    fun refresh_reloadsWallet() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val usecase = GetWalletUseCase(FakeWalletRepository())
        val vm = WalletViewModel(usecase, dispatcher)

        vm.refresh()
        testScheduler.advanceUntilIdle()

        assertTrue(vm.state.value.holdings.isNotEmpty())
        assertEquals("0xFakeAddress1234567890", vm.state.value.address)
    }
}
