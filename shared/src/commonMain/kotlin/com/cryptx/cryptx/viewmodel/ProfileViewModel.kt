package com.cryptx.cryptx.viewmodel

import com.cryptx.cryptx.domain.model.AccountInfo
import com.cryptx.cryptx.domain.model.WalletInfo
import com.cryptx.cryptx.domain.repository.WalletCoreRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * State for profile screen backed by real wallet data.
 */
data class RealProfileState(
    val walletInfo: WalletInfo? = null,
    val accounts: List<AccountInfo> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

/**
 * ProfileViewModel backed by real WalletCoreRepository.
 * Shows actual wallet name, addresses, and accounts.
 */
class ProfileViewModel(
    private val walletCoreRepository: WalletCoreRepository,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) {

    private val _state = MutableStateFlow(RealProfileState())
    val state: StateFlow<RealProfileState> = _state

    private val scope = CoroutineScope(dispatcher)

    fun loadProfile() {
        _state.value = _state.value.copy(isLoading = true, error = null)
        scope.launch {
            try {
                val wallet = walletCoreRepository.getActiveWallet()
                if (wallet != null) {
                    val accounts = walletCoreRepository.getAccounts(wallet.id)
                    _state.value = RealProfileState(
                        walletInfo = wallet,
                        accounts = accounts,
                        isLoading = false
                    )
                } else {
                    _state.value = RealProfileState(isLoading = false)
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = e.message ?: "Failed to load profile"
                )
            }
        }
    }

    /**
     * Delete the active wallet and clear all data.
     */
    fun signOut(onComplete: () -> Unit) {
        scope.launch {
            try {
                val wallet = walletCoreRepository.getActiveWallet()
                if (wallet != null) {
                    walletCoreRepository.deleteWallet(wallet.id)
                }
                onComplete()
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message)
            }
        }
    }
}
