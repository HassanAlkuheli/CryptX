package com.cryptx.cryptx.di.viewmodel

import androidx.lifecycle.ViewModel
import com.cryptx.cryptx.usecase.GetHoldingUseCase
import com.cryptx.cryptx.viewmodel.HoldingViewModel as SharedHoldingViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/**
 * Android ViewModel wrapper for the shared [SharedHoldingViewModel].
 */
@HiltViewModel
class HoldingViewModel @Inject constructor(
    getHoldingUseCase: GetHoldingUseCase
) : ViewModel() {

    private val delegate = SharedHoldingViewModel(getHoldingUseCase)

    val state = delegate.state

    fun loadHolding(symbol: String) = delegate.loadHolding(symbol)
}
