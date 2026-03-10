package com.cryptx.cryptx.di.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cryptx.cryptx.data.blockchain.BlockchainRepositoryFactory
import com.cryptx.cryptx.domain.model.PriceInfo
import com.cryptx.cryptx.domain.repository.PriceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MarketAsset(
    val symbol: String,
    val name: String,
    val usdPrice: Double,
    val change24h: Double
)

data class MarketState(
    val assets: List<MarketAsset> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

/**
 * ViewModel for the Market/Charts screen.
 * Fetches live prices for top tokens from CoinGecko.
 */
@HiltViewModel
class MarketViewModel @Inject constructor(
    private val priceRepository: PriceRepository
) : ViewModel() {

    private val _state = MutableStateFlow(MarketState())
    val state: StateFlow<MarketState> = _state

    private val topSymbols = listOf("BTC", "ETH", "SOL", "MATIC", "BNB", "USDT", "USDC", "DAI")
    private val symbolNames = mapOf(
        "BTC" to "Bitcoin",
        "ETH" to "Ethereum",
        "SOL" to "Solana",
        "MATIC" to "Polygon",
        "BNB" to "BNB Chain",
        "USDT" to "Tether",
        "USDC" to "USD Coin",
        "DAI" to "Dai"
    )

    fun loadMarket() {
        _state.value = _state.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            try {
                val prices = priceRepository.getPrices(topSymbols)
                val assets = topSymbols.mapNotNull { symbol ->
                    val price = prices[symbol] ?: return@mapNotNull null
                    MarketAsset(
                        symbol = symbol,
                        name = symbolNames[symbol] ?: symbol,
                        usdPrice = price.usdPrice.toDoubleOrNull() ?: 0.0,
                        change24h = price.change24h?.toDoubleOrNull() ?: 0.0
                    )
                }
                if (assets.isEmpty()) {
                    _state.value = MarketState(
                        isLoading = false,
                        error = "No market data available. Tap Retry to try again."
                    )
                } else {
                    _state.value = MarketState(assets = assets, isLoading = false)
                }
            } catch (e: Exception) {
                val message = when {
                    e.message?.contains("SSL", ignoreCase = true) == true ||
                    e.message?.contains("certificate", ignoreCase = true) == true ->
                        "Network security error. Please update the app."
                    e.message?.contains("timeout", ignoreCase = true) == true ->
                        "Connection timed out. Please check your internet."
                    e.message?.contains("UnknownHost", ignoreCase = true) == true ||
                    e.message?.contains("Unable to resolve", ignoreCase = true) == true ->
                        "No internet connection. Please check your network."
                    else -> e.message ?: "Failed to load market data"
                }
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = message
                )
            }
        }
    }

    fun refresh() = loadMarket()
}
