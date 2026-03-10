package com.cryptx.cryptx.di.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cryptx.cryptx.data.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SecurityState(
    val biometric: Boolean = false,
    val autoLockMinutes: Int = 5,
    val hideBalances: Boolean = false
)

/**
 * ViewModel for Security screen. Persists preferences via DataStore.
 */
@HiltViewModel
class SecurityViewModel @Inject constructor(
    private val prefs: UserPreferencesRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SecurityState())
    val state: StateFlow<SecurityState> = _state

    init {
        viewModelScope.launch {
            combine(
                prefs.biometric,
                prefs.autoLockMinutes,
                prefs.hideBalances
            ) { biometric, autoLock, hideBalances ->
                SecurityState(biometric, autoLock, hideBalances)
            }.collect { _state.value = it }
        }
    }

    fun setBiometric(value: Boolean) {
        viewModelScope.launch { prefs.setBiometric(value) }
    }

    fun setAutoLockMinutes(value: Int) {
        viewModelScope.launch { prefs.setAutoLockMinutes(value) }
    }

    fun setHideBalances(value: Boolean) {
        viewModelScope.launch { prefs.setHideBalances(value) }
    }
}
