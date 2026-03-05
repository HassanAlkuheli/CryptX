package com.cryptx.cryptx.di.viewmodel

import androidx.lifecycle.ViewModel
import com.cryptx.cryptx.usecase.GetProfileUseCase
import com.cryptx.cryptx.viewmodel.ProfileViewModel as SharedProfileViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/**
 * Android ViewModel wrapper for the shared [SharedProfileViewModel].
 */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    getProfileUseCase: GetProfileUseCase
) : ViewModel() {

    private val delegate = SharedProfileViewModel(getProfileUseCase)

    val state = delegate.state

    fun loadProfile() = delegate.loadProfile()
}
