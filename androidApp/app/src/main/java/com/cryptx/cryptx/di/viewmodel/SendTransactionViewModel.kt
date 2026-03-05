package com.cryptx.cryptx.di.viewmodel

import androidx.lifecycle.ViewModel
import com.cryptx.cryptx.usecase.SendTransactionUseCase
import com.cryptx.cryptx.usecase.ValidateAddressUseCase
import com.cryptx.cryptx.viewmodel.SendTransactionViewModel as SharedSendTransactionViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/**
 * Android ViewModel wrapper for the shared [SharedSendTransactionViewModel].
 */
@HiltViewModel
class SendTransactionViewModel @Inject constructor(
    sendTransactionUseCase: SendTransactionUseCase,
    validateAddressUseCase: ValidateAddressUseCase
) : ViewModel() {

    private val delegate = SharedSendTransactionViewModel(sendTransactionUseCase, validateAddressUseCase)

    val state = delegate.state

    fun validateAddress(address: String) = delegate.validateAddress(address)

    fun send(to: String, amount: String, symbol: String) = delegate.send(to, amount, symbol)
}
