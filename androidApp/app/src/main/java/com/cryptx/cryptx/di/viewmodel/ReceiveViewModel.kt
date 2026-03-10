package com.cryptx.cryptx.di.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.core.util.DomainResult
import com.cryptx.cryptx.usecase.GenerateReceiveAddressUseCase
import com.cryptx.cryptx.usecase.ReceiveAddressInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReceiveState(
    val selectedChain: Chain = Chain.ETHEREUM,
    val addressInfo: ReceiveAddressInfo? = null,
    val allAddresses: List<ReceiveAddressInfo> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

/**
 * ViewModel for the Receive screen.
 * Uses [GenerateReceiveAddressUseCase] to get deposit addresses and QR URIs.
 */
@HiltViewModel
class ReceiveViewModel @Inject constructor(
    private val generateReceiveAddressUseCase: GenerateReceiveAddressUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(ReceiveState())
    val state: StateFlow<ReceiveState> = _state

    fun loadAddress(chain: Chain) {
        _state.value = _state.value.copy(selectedChain = chain, isLoading = true, error = null)
        viewModelScope.launch {
            when (val result = generateReceiveAddressUseCase.execute(chain)) {
                is DomainResult.Success -> _state.value = _state.value.copy(
                    addressInfo = result.data,
                    isLoading = false
                )
                is DomainResult.Error -> _state.value = _state.value.copy(
                    error = result.message,
                    isLoading = false
                )
                else -> { /* Loading — no-op */ }
            }
        }
    }

    fun loadAllAddresses() {
        _state.value = _state.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            when (val result = generateReceiveAddressUseCase.executeAll()) {
                is DomainResult.Success -> _state.value = _state.value.copy(
                    allAddresses = result.data,
                    addressInfo = result.data.firstOrNull(),
                    isLoading = false
                )
                is DomainResult.Error -> _state.value = _state.value.copy(
                    error = result.message,
                    isLoading = false
                )
                else -> { /* Loading — no-op */ }
            }
        }
    }

    fun selectChain(chain: Chain) {
        val existing = _state.value.allAddresses.find { it.chain == chain }
        if (existing != null) {
            _state.value = _state.value.copy(selectedChain = chain, addressInfo = existing)
        } else {
            loadAddress(chain)
        }
    }
}
