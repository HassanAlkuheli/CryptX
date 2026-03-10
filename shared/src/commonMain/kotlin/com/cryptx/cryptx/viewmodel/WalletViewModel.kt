package com.cryptx.cryptx.viewmodel

import com.cryptx.cryptx.data.blockchain.PortfolioAsset
import com.cryptx.cryptx.data.blockchain.PortfolioRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * State for the portfolio / dashboard screen backed by real on-chain data.
 */
data class PortfolioState(
    val walletName: String? = null,
    val hasWallet: Boolean = false,
    val assets: List<PortfolioAsset> = emptyList(),
    val totalBalance: Double = 0.0,
    val totalChange24h: Double = 0.0,
    val isLoading: Boolean = false,
    val error: String? = null
)

/**
 * ViewModel for the dashboard/portfolio screen.
 * Backed by PortfolioRepository → real on-chain balances + CoinGecko prices.
 */
class WalletViewModel(
    private val portfolioRepository: PortfolioRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) {

    private val _state = MutableStateFlow(PortfolioState())
    val state: StateFlow<PortfolioState> = _state

    private val scope = CoroutineScope(dispatcher)

    fun loadWallet() {
        _state.value = _state.value.copy(isLoading = true, error = null)
        scope.launch {
            try {
                val hasWallet = portfolioRepository.hasWallet()
                val walletName = portfolioRepository.getWalletName()

                if (!hasWallet) {
                    _state.value = PortfolioState(
                        hasWallet = false,
                        walletName = null,
                        isLoading = false
                    )
                    return@launch
                }

                val assets = portfolioRepository.getPortfolio()
                val totalBalance = assets.sumOf { it.usdValue }

                // Calculate weighted 24h change
                val totalChange24h = if (totalBalance > 0) {
                    assets.sumOf { it.usdValue * it.change24h / 100.0 } / totalBalance * 100.0
                } else 0.0

                _state.value = PortfolioState(
                    walletName = walletName,
                    hasWallet = true,
                    assets = assets,
                    totalBalance = totalBalance,
                    totalChange24h = totalChange24h,
                    isLoading = false
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load portfolio"
                )
            }
        }
    }

    fun refresh() = loadWallet()
}
