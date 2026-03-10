package com.cryptx.cryptx.di.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cryptx.cryptx.domain.repository.WalletCoreRepository
import com.cryptx.cryptx.domain.walletconnect.*
import com.cryptx.cryptx.usecase.WCRequestHandler
import com.cryptx.cryptx.core.util.DomainResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WCState(
    val sessions: List<WCSession> = emptyList(),
    val pendingProposal: WCProposal? = null,
    val pendingRequest: WCRequest? = null,
    val isConnecting: Boolean = false,
    val error: String? = null,
    val showPinDialog: Boolean = false,
)

@HiltViewModel
class WalletConnectViewModel @Inject constructor(
    private val wcSessionManager: WCSessionManager,
    private val walletCoreRepository: WalletCoreRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(WCState())
    val state: StateFlow<WCState> = _state.asStateFlow()

    init {
        refreshSessions()
        collectEvents()
    }

    private fun collectEvents() {
        viewModelScope.launch {
            wcSessionManager.events.collect { event ->
                when (event) {
                    is WCEvent.ProposalReceived ->
                        _state.update { it.copy(pendingProposal = event.proposal) }
                    is WCEvent.RequestReceived ->
                        _state.update { it.copy(pendingRequest = event.request, showPinDialog = true) }
                    is WCEvent.SessionEstablished -> {
                        _state.update { it.copy(isConnecting = false, pendingProposal = null) }
                        refreshSessions()
                    }
                    is WCEvent.SessionDeleted -> refreshSessions()
                    is WCEvent.Error ->
                        _state.update { it.copy(error = event.message, isConnecting = false) }
                }
            }
        }
    }

    fun onQrScanned(uri: String) {
        _state.update { it.copy(isConnecting = true, error = null) }
        viewModelScope.launch {
            wcSessionManager.pair(uri)
        }
    }

    fun approveSession() {
        val proposal = _state.value.pendingProposal ?: return
        viewModelScope.launch {
            val wallet = walletCoreRepository.getActiveWallet()
            if (wallet == null) {
                _state.update { it.copy(error = "No active wallet") }
                return@launch
            }
            // Build accounts list: "eip155:<chainId>:<address>" for each supported chain
            val accounts = buildAccountsList(proposal.requiredChains, wallet.accounts.map { it.address })
            wcSessionManager.approveProposal(proposal, accounts)
        }
    }

    fun rejectSession() {
        val proposal = _state.value.pendingProposal ?: return
        viewModelScope.launch {
            wcSessionManager.rejectProposal(proposal)
            _state.update { it.copy(pendingProposal = null) }
        }
    }

    fun approveRequest(pin: String) {
        val request = _state.value.pendingRequest ?: return
        _state.update { it.copy(showPinDialog = false) }

        viewModelScope.launch {
            val walletInfo = walletCoreRepository.getActiveWallet()
            if (walletInfo == null) {
                rejectCurrentRequest("No active wallet")
                return@launch
            }

            val unlockResult = walletCoreRepository.unlockWallet(walletInfo.id, pin)
            if (unlockResult !is DomainResult.Success) {
                _state.update { it.copy(error = "Invalid PIN", pendingRequest = null) }
                return@launch
            }

            val wallet = unlockResult.data
            try {
                val resultHex = handleSigningRequest(request, wallet)
                if (resultHex != null) {
                    wcSessionManager.approveRequest(request, resultHex)
                } else {
                    rejectCurrentRequest("Unsupported method or account not found")
                }
            } finally {
                wallet.clear()
                _state.update { it.copy(pendingRequest = null) }
            }
        }
    }

    fun rejectRequest() {
        val request = _state.value.pendingRequest ?: return
        viewModelScope.launch {
            wcSessionManager.rejectRequest(request)
            _state.update { it.copy(pendingRequest = null, showPinDialog = false) }
        }
    }

    fun disconnectSession(topic: String) {
        viewModelScope.launch {
            wcSessionManager.disconnect(topic)
            refreshSessions()
        }
    }

    fun dismissError() {
        _state.update { it.copy(error = null) }
    }

    fun dismissProposal() {
        _state.update { it.copy(pendingProposal = null) }
    }

    private fun refreshSessions() {
        _state.update { it.copy(sessions = wcSessionManager.getActiveSessions()) }
    }

    private suspend fun rejectCurrentRequest(reason: String) {
        val request = _state.value.pendingRequest ?: return
        wcSessionManager.rejectRequest(request, reason)
        _state.update { it.copy(pendingRequest = null, error = reason) }
    }

    private fun handleSigningRequest(
        request: WCRequest,
        wallet: com.cryptx.cryptx.domain.model.UnlockedWallet,
    ): String? {
        return when (request) {
            is WCRequest.PersonalSign -> {
                val privateKey = WCRequestHandler.findPrivateKey(wallet, request.address) ?: return null
                WCRequestHandler.personalSign(request.message, privateKey)
            }
            is WCRequest.EthSignTypedData -> {
                // TODO: full EIP-712 implementation — reject for now
                null
            }
            is WCRequest.EthSendTransaction -> {
                // TODO: build + sign + broadcast EVM transaction via TransactionUseCase
                null
            }
            is WCRequest.Unknown -> null
        }
    }

    private fun buildAccountsList(requiredChains: List<String>, addresses: List<String>): List<String> {
        // For each required chain, add all wallet addresses
        // Format: "eip155:1:0xABC..."
        val ethAddress = addresses.firstOrNull() ?: return emptyList()
        return requiredChains.map { chain -> "$chain:$ethAddress" }
    }
}
