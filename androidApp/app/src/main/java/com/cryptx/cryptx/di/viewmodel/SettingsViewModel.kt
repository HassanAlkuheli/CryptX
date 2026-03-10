package com.cryptx.cryptx.di.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cryptx.cryptx.data.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsState(
    val currency: String = "USD",
    val darkMode: Boolean = true,
    val notifications: Boolean = true
)

/**
 * ViewModel for Settings screen. Persists preferences via DataStore.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val prefs: UserPreferencesRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state

    init {
        viewModelScope.launch {
            combine(
                prefs.currency,
                prefs.darkMode,
                prefs.notifications
            ) { currency, darkMode, notifications ->
                SettingsState(currency, darkMode, notifications)
            }.collect { _state.value = it }
        }
    }

    fun setCurrency(value: String) {
        viewModelScope.launch { prefs.setCurrency(value) }
    }

    fun setDarkMode(value: Boolean) {
        viewModelScope.launch { prefs.setDarkMode(value) }
    }

    fun setNotifications(value: Boolean) {
        viewModelScope.launch { prefs.setNotifications(value) }
    }
}
