package com.cryptx.cryptx.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

/**
 * Persisted user preferences backed by DataStore.
 * Used by Settings, Security, and Dashboard (hide balance).
 */
class UserPreferencesRepository(private val context: Context) {

    companion object {
        private val CURRENCY = stringPreferencesKey("currency")
        private val DARK_MODE = booleanPreferencesKey("dark_mode")
        private val NOTIFICATIONS = booleanPreferencesKey("notifications")
        private val BIOMETRIC = booleanPreferencesKey("biometric")
        private val AUTO_LOCK_MINUTES = intPreferencesKey("auto_lock_minutes")
        private val HIDE_BALANCES = booleanPreferencesKey("hide_balances")
    }

    val currency: Flow<String> = context.dataStore.data.map { it[CURRENCY] ?: "USD" }
    val darkMode: Flow<Boolean> = context.dataStore.data.map { it[DARK_MODE] ?: true }
    val notifications: Flow<Boolean> = context.dataStore.data.map { it[NOTIFICATIONS] ?: true }
    val biometric: Flow<Boolean> = context.dataStore.data.map { it[BIOMETRIC] ?: false }
    val autoLockMinutes: Flow<Int> = context.dataStore.data.map { it[AUTO_LOCK_MINUTES] ?: 5 }
    val hideBalances: Flow<Boolean> = context.dataStore.data.map { it[HIDE_BALANCES] ?: false }

    suspend fun setCurrency(value: String) {
        context.dataStore.edit { it[CURRENCY] = value }
    }

    suspend fun setDarkMode(value: Boolean) {
        context.dataStore.edit { it[DARK_MODE] = value }
    }

    suspend fun setNotifications(value: Boolean) {
        context.dataStore.edit { it[NOTIFICATIONS] = value }
    }

    suspend fun setBiometric(value: Boolean) {
        context.dataStore.edit { it[BIOMETRIC] = value }
    }

    suspend fun setAutoLockMinutes(value: Int) {
        context.dataStore.edit { it[AUTO_LOCK_MINUTES] = value }
    }

    suspend fun setHideBalances(value: Boolean) {
        context.dataStore.edit { it[HIDE_BALANCES] = value }
    }
}
