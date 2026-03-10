package com.cryptx.cryptx.di.viewmodel

import androidx.lifecycle.ViewModel
import com.cryptx.cryptx.data.blockchain.PortfolioRepository
import com.cryptx.cryptx.viewmodel.WalletViewModel as SharedWalletViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/**
 * Android ViewModel wrapper for the shared [SharedWalletViewModel].
 * Backed by real PortfolioRepository → on-chain balances + CoinGecko prices.
 */
@HiltViewModel
class WalletViewModel @Inject constructor(
    portfolioRepository: PortfolioRepository
) : ViewModel() {

    private val delegate = SharedWalletViewModel(portfolioRepository)

    val state = delegate.state

    fun loadWallet() = delegate.loadWallet()
    fun refresh() = delegate.refresh()
}
