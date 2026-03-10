package com.cryptx.cryptx.di.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.data.blockchain.TransactionHistoryRepository
import com.cryptx.cryptx.domain.model.ChainTransaction
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TxHistoryState(
    val transactions: List<ChainTransaction> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

/**
 * ViewModel for transaction history screen.
 * Fetches real on-chain transactions across all chains.
 */
@HiltViewModel
class TxHistoryViewModel @Inject constructor(
    private val txHistoryRepository: TransactionHistoryRepository
) : ViewModel() {

    private val _state = MutableStateFlow(TxHistoryState())
    val state: StateFlow<TxHistoryState> = _state

    fun loadTransactions() {
        _state.value = _state.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            try {
                val txs = txHistoryRepository.getTransactionHistory(50)
                _state.value = TxHistoryState(transactions = txs, isLoading = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load transactions"
                )
            }
        }
    }

    fun loadForChain(chain: Chain) {
        _state.value = _state.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            try {
                val txs = txHistoryRepository.getTransactionHistoryForChain(chain)
                _state.value = TxHistoryState(transactions = txs, isLoading = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load transactions"
                )
            }
        }
    }

    fun refresh() = loadTransactions()
}
