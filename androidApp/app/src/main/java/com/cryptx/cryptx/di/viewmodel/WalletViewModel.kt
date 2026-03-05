package com.cryptx.cryptx.di.viewmodel

import androidx.lifecycle.ViewModel
import com.cryptx.cryptx.usecase.GetWalletUseCase
import com.cryptx.cryptx.viewmodel.WalletViewModel as SharedWalletViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/**
 * Android ViewModel wrapper for the shared [SharedWalletViewModel].
 * Hilt injects use cases; delegates are forwarded to the shared implementation.
 */
@HiltViewModel
class WalletViewModel @Inject constructor(
    getWalletUseCase: GetWalletUseCase
) : ViewModel() {

    private val delegate = SharedWalletViewModel(getWalletUseCase)

    val state = delegate.state

    fun loadWallet() = delegate.loadWallet()
}
