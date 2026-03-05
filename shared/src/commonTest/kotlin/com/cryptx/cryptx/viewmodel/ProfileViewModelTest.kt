package com.cryptx.cryptx.viewmodel

import com.cryptx.cryptx.domain.Profile
import com.cryptx.cryptx.repository.ProfileRepository
import com.cryptx.cryptx.repository.ProfileRepositoryImpl
import com.cryptx.cryptx.usecase.GetProfileUseCase
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ProfileViewModelTest {

    @Test
    fun loadProfile_populatesState() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val usecase = GetProfileUseCase(ProfileRepositoryImpl())
        val vm = ProfileViewModel(usecase, dispatcher)

        vm.loadProfile()
        testScheduler.advanceUntilIdle()

        val state = vm.state.value
        assertNotNull(state.profile)
        assertEquals("Hassan Alkuheli", state.profile?.name)
    }

    @Test
    fun loadProfile_setsIsLoadingFalseAfterComplete() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val usecase = GetProfileUseCase(ProfileRepositoryImpl())
        val vm = ProfileViewModel(usecase, dispatcher)

        vm.loadProfile()
        testScheduler.advanceUntilIdle()

        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun loadProfile_setsErrorOnFailure() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val failingRepo = object : ProfileRepository {
            override suspend fun getProfile(): Profile = throw Exception("Profile load failed")
        }
        val usecase = GetProfileUseCase(failingRepo)
        val vm = ProfileViewModel(usecase, dispatcher)

        vm.loadProfile()
        testScheduler.advanceUntilIdle()

        val state = vm.state.value
        assertFalse(state.isLoading)
        assertEquals("Profile load failed", state.error)
        assertNull(state.profile)
    }
}
