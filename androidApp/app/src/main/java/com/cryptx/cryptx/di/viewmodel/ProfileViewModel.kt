package com.cryptx.cryptx.di.viewmodel

import androidx.lifecycle.ViewModel
import com.cryptx.cryptx.domain.repository.WalletCoreRepository
import com.cryptx.cryptx.viewmodel.ProfileViewModel as SharedProfileViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/**
 * Android ViewModel wrapper for the shared [SharedProfileViewModel].
 * Backed by real WalletCoreRepository for wallet name & addresses.
 */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    walletCoreRepository: WalletCoreRepository
) : ViewModel() {

    private val delegate = SharedProfileViewModel(walletCoreRepository)

    val state = delegate.state

    fun loadProfile() = delegate.loadProfile()
    fun signOut(onComplete: () -> Unit) = delegate.signOut(onComplete)
}
