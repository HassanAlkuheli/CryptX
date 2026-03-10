package com.cryptx.cryptx.di.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cryptx.cryptx.core.util.DomainResult
import com.cryptx.cryptx.domain.repository.WalletCoreRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CreateWalletState(
    val walletName: String = "",
    val pin: String = "",
    val confirmPin: String = "",
    val mnemonic: List<String> = emptyList(),
    val isCreating: Boolean = false,
    val isCreated: Boolean = false,
    val error: String? = null,
    val step: CreateWalletStep = CreateWalletStep.NAME
)

enum class CreateWalletStep { NAME, PIN, MNEMONIC, CONFIRM, DONE }

data class ImportWalletState(
    val walletName: String = "",
    val pin: String = "",
    val confirmPin: String = "",
    val mnemonicInput: String = "",
    val isImporting: Boolean = false,
    val isImported: Boolean = false,
    val error: String? = null,
    val step: ImportWalletStep = ImportWalletStep.NAME
)

enum class ImportWalletStep { NAME, PIN, MNEMONIC, DONE }

/**
 * ViewModel for wallet creation and import flows.
 */
@HiltViewModel
class WalletSetupViewModel @Inject constructor(
    private val walletCoreRepository: WalletCoreRepository
) : ViewModel() {

    companion object {
        private const val TAG = "WalletSetupVM"
    }

    private val _createState = MutableStateFlow(CreateWalletState())
    val createState: StateFlow<CreateWalletState> = _createState

    private val _importState = MutableStateFlow(ImportWalletState())
    val importState: StateFlow<ImportWalletState> = _importState

    // ── Create Wallet Flow ────────────────────────────────────────────

    fun setCreateWalletName(name: String) {
        _createState.value = _createState.value.copy(walletName = name, error = null)
    }

    fun setCreatePin(pin: String) {
        _createState.value = _createState.value.copy(pin = pin, error = null)
    }

    fun setCreateConfirmPin(confirmPin: String) {
        _createState.value = _createState.value.copy(confirmPin = confirmPin, error = null)
    }

    fun proceedCreateStep() {
        val s = _createState.value
        when (s.step) {
            CreateWalletStep.NAME -> {
                if (s.walletName.isBlank()) {
                    _createState.value = s.copy(error = "Wallet name is required")
                    return
                }
                _createState.value = s.copy(step = CreateWalletStep.PIN, error = null)
            }
            CreateWalletStep.PIN -> {
                if (s.pin.length < 4) {
                    _createState.value = s.copy(error = "PIN must be at least 4 digits")
                    return
                }
                if (s.pin != s.confirmPin) {
                    _createState.value = s.copy(error = "PINs do not match")
                    return
                }
                createWallet()
            }
            CreateWalletStep.MNEMONIC -> {
                _createState.value = s.copy(step = CreateWalletStep.CONFIRM, error = null)
            }
            CreateWalletStep.CONFIRM -> {
                _createState.value = s.copy(step = CreateWalletStep.DONE, error = null)
            }
            CreateWalletStep.DONE -> { /* no-op */ }
        }
    }

    fun goBackCreateStep() {
        val s = _createState.value
        _createState.value = when (s.step) {
            CreateWalletStep.PIN -> s.copy(step = CreateWalletStep.NAME, error = null)
            CreateWalletStep.MNEMONIC -> s.copy(step = CreateWalletStep.PIN, error = null)
            CreateWalletStep.CONFIRM -> s.copy(step = CreateWalletStep.MNEMONIC, error = null)
            else -> s
        }
    }

    private fun createWallet() {
        val s = _createState.value
        _createState.value = s.copy(isCreating = true, error = null)
        Log.d(TAG, "createWallet: starting for name='${s.walletName}'")

        viewModelScope.launch {
            try {
                when (val result = walletCoreRepository.createWallet(s.walletName, s.pin)) {
                    is DomainResult.Success -> {
                        val creation = result.data
                        Log.d(TAG, "createWallet: wallet created id=${creation.walletInfo.id}, accounts=${creation.walletInfo.accounts.size}")
                        // Mnemonic is returned directly from createWallet — no decrypt needed
                        Log.d(TAG, "createWallet: mnemonic ready, ${creation.mnemonic.size} words")
                        _createState.value = _createState.value.copy(
                            mnemonic = creation.mnemonic,
                            isCreating = false,
                            step = CreateWalletStep.MNEMONIC
                        )
                    }
                    is DomainResult.Error -> {
                        Log.e(TAG, "createWallet: FAILED: ${result.message}", result.cause)
                        _createState.value = _createState.value.copy(
                            isCreating = false,
                            error = result.message
                        )
                    }
                    else -> { /* Loading — no-op */ }
                }
            } catch (e: Exception) {
                Log.e(TAG, "createWallet: unexpected exception", e)
                _createState.value = _createState.value.copy(
                    isCreating = false,
                    error = e.message ?: "Unexpected error"
                )
            }
        }
    }

    fun resetCreate() {
        _createState.value = CreateWalletState()
    }

    // ── Import Wallet Flow ────────────────────────────────────────────

    fun setImportWalletName(name: String) {
        _importState.value = _importState.value.copy(walletName = name, error = null)
    }

    fun setImportPin(pin: String) {
        _importState.value = _importState.value.copy(pin = pin, error = null)
    }

    fun setImportConfirmPin(confirmPin: String) {
        _importState.value = _importState.value.copy(confirmPin = confirmPin, error = null)
    }

    fun setMnemonicInput(mnemonic: String) {
        _importState.value = _importState.value.copy(mnemonicInput = mnemonic, error = null)
    }

    fun proceedImportStep() {
        val s = _importState.value
        when (s.step) {
            ImportWalletStep.NAME -> {
                if (s.walletName.isBlank()) {
                    _importState.value = s.copy(error = "Wallet name is required")
                    return
                }
                _importState.value = s.copy(step = ImportWalletStep.PIN, error = null)
            }
            ImportWalletStep.PIN -> {
                if (s.pin.length < 4) {
                    _importState.value = s.copy(error = "PIN must be at least 4 digits")
                    return
                }
                if (s.pin != s.confirmPin) {
                    _importState.value = s.copy(error = "PINs do not match")
                    return
                }
                _importState.value = s.copy(step = ImportWalletStep.MNEMONIC, error = null)
            }
            ImportWalletStep.MNEMONIC -> {
                importWallet()
            }
            ImportWalletStep.DONE -> { /* no-op */ }
        }
    }

    fun goBackImportStep() {
        val s = _importState.value
        _importState.value = when (s.step) {
            ImportWalletStep.PIN -> s.copy(step = ImportWalletStep.NAME, error = null)
            ImportWalletStep.MNEMONIC -> s.copy(step = ImportWalletStep.PIN, error = null)
            else -> s
        }
    }

    private fun importWallet() {
        val s = _importState.value
        val words = s.mnemonicInput.trim().split("\\s+".toRegex())
        if (words.size !in listOf(12, 24)) {
            _importState.value = s.copy(error = "Enter 12 or 24 mnemonic words")
            return
        }

        _importState.value = s.copy(isImporting = true, error = null)
        Log.d(TAG, "importWallet: starting for name='${s.walletName}', wordCount=${words.size}")

        viewModelScope.launch {
            try {
                when (val result = walletCoreRepository.importFromMnemonic(
                    mnemonic = s.mnemonicInput.trim(),
                    name = s.walletName,
                    pin = s.pin
                )) {
                    is DomainResult.Success -> {
                        Log.d(TAG, "importWallet: success id=${result.data.id}")
                        _importState.value = _importState.value.copy(
                            isImporting = false,
                            isImported = true,
                            step = ImportWalletStep.DONE
                        )
                    }
                    is DomainResult.Error -> {
                        Log.e(TAG, "importWallet: FAILED: ${result.message}", result.cause)
                        _importState.value = _importState.value.copy(
                            isImporting = false,
                            error = result.message
                        )
                    }
                    else -> { /* Loading — no-op */ }
                }
            } catch (e: Exception) {
                Log.e(TAG, "importWallet: unexpected exception", e)
                _importState.value = _importState.value.copy(
                    isImporting = false,
                    error = e.message ?: "Unexpected error"
                )
            }
        }
    }

    fun resetImport() {
        _importState.value = ImportWalletState()
    }
}
