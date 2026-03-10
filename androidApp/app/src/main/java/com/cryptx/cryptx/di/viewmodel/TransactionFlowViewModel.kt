package com.cryptx.cryptx.di.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.core.util.DomainResult
import com.cryptx.cryptx.data.blockchain.PortfolioAsset
import com.cryptx.cryptx.data.blockchain.PortfolioRepository
import com.cryptx.cryptx.domain.model.FeeEstimate
import com.cryptx.cryptx.usecase.EstimateFeeUseCase
import com.cryptx.cryptx.usecase.TransactionUseCase
import com.cryptx.cryptx.usecase.ValidateAddressUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * State for the multi-chain send flow.
 */
data class SendFlowState(
    val selectedChain: Chain = Chain.ETHEREUM,
    val selectedToken: PortfolioAsset? = null,  // null = native token
    val availableTokens: List<PortfolioAsset> = emptyList(),
    val toAddress: String = "",
    val amount: String = "",
    val pin: String = "",
    val isAddressValid: Boolean = false,
    val feeEstimate: FeeEstimate? = null,
    val isFeeLoading: Boolean = false,
    val isSending: Boolean = false,
    val txHash: String? = null,
    val error: String? = null,
    val step: SendStep = SendStep.INPUT
)

enum class SendStep { INPUT, CONFIRM, SENDING, SUCCESS, ERROR }

/**
 * ViewModel for the enhanced multi-chain send flow.
 * Wraps [TransactionUseCase], [EstimateFeeUseCase], and [ValidateAddressUseCase].
 */
@HiltViewModel
class TransactionFlowViewModel @Inject constructor(
    private val transactionUseCase: TransactionUseCase,
    private val estimateFeeUseCase: EstimateFeeUseCase,
    private val validateAddressUseCase: ValidateAddressUseCase,
    private val portfolioRepository: PortfolioRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SendFlowState())
    val state: StateFlow<SendFlowState> = _state

    fun selectChain(chain: Chain) {
        _state.value = _state.value.copy(
            selectedChain = chain,
            selectedToken = null,
            availableTokens = emptyList(),
            feeEstimate = estimateFeeUseCase.getDefaultFee(chain),
            isAddressValid = false,
            toAddress = "",
            amount = "",
            txHash = null,
            error = null,
            step = SendStep.INPUT
        )
        // Load available tokens for this chain
        loadTokensForChain(chain)
    }

    fun selectToken(token: PortfolioAsset?) {
        _state.value = _state.value.copy(selectedToken = token, error = null)
    }

    private fun loadTokensForChain(chain: Chain) {
        viewModelScope.launch {
            try {
                val portfolio = portfolioRepository.getPortfolio()
                val tokensForChain = portfolio.filter { it.chain == chain }
                _state.value = _state.value.copy(availableTokens = tokensForChain)
            } catch (_: Exception) { /* tokens unavailable */ }
        }
    }

    fun updateAddress(address: String) {
        val chain = _state.value.selectedChain
        val valid = validateAddressUseCase.execute(address, chain)
        _state.value = _state.value.copy(toAddress = address, isAddressValid = valid, error = null)
    }

    fun updateAmount(amount: String) {
        _state.value = _state.value.copy(amount = amount, error = null)
    }

    fun updatePin(pin: String) {
        _state.value = _state.value.copy(pin = pin, error = null)
    }

    fun estimateFee() {
        val s = _state.value
        if (s.toAddress.isBlank() || s.amount.isBlank()) return

        _state.value = s.copy(isFeeLoading = true)
        viewModelScope.launch {
            when (val result = estimateFeeUseCase.execute(
                chain = s.selectedChain,
                fromAddress = "", // will be resolved by use case
                toAddress = s.toAddress,
                amount = s.amount
            )) {
                is DomainResult.Success -> _state.value = _state.value.copy(
                    feeEstimate = result.data,
                    isFeeLoading = false
                )
                is DomainResult.Error -> _state.value = _state.value.copy(
                    feeEstimate = estimateFeeUseCase.getDefaultFee(s.selectedChain),
                    isFeeLoading = false
                )
                else -> { /* Loading — no-op */ }
            }
        }
    }

    fun proceedToConfirm() {
        _state.value = _state.value.copy(step = SendStep.CONFIRM, error = null)
    }

    fun goBack() {
        val s = _state.value
        _state.value = when (s.step) {
            SendStep.CONFIRM -> s.copy(step = SendStep.INPUT)
            SendStep.ERROR -> s.copy(step = SendStep.INPUT, error = null)
            SendStep.SUCCESS -> SendFlowState() // reset
            else -> s
        }
    }

    fun send() {
        val s = _state.value
        if (s.pin.isBlank()) {
            _state.value = s.copy(error = "PIN is required")
            return
        }

        _state.value = s.copy(step = SendStep.SENDING, isSending = true, error = null)
        viewModelScope.launch {
            val token = s.selectedToken
            val contract = token?.contractAddress
            val result = if (token != null && contract != null) {
                // ERC-20 token send
                transactionUseCase.sendErc20Token(
                    chain = s.selectedChain,
                    contractAddress = contract,
                    toAddress = s.toAddress,
                    amount = s.amount,
                    decimals = token.decimals,
                    pin = s.pin
                )
            } else {
                // Native token send
                transactionUseCase.sendNativeToken(
                    chain = s.selectedChain,
                    toAddress = s.toAddress,
                    amount = s.amount,
                    pin = s.pin
                )
            }
            when (result) {
                is DomainResult.Success -> _state.value = _state.value.copy(
                    step = SendStep.SUCCESS,
                    isSending = false,
                    txHash = result.data
                )
                is DomainResult.Error -> _state.value = _state.value.copy(
                    step = SendStep.ERROR,
                    isSending = false,
                    error = result.message
                )
                else -> { /* Loading — no-op */ }
            }
        }
    }

    fun reset() {
        _state.value = SendFlowState()
    }
}
