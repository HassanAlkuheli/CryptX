package com.cryptx.cryptx.platform

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Android SecureStorage implementation using EncryptedSharedPreferences
 * backed by Android Keystore.
 *
 * All values are encrypted with AES-256-GCM; keys use AES-256-SIV.
 * The master key is stored in Android Keystore and never leaves the TEE.
 */
class SecureStorageAndroid(context: Context) : SecureStorage {

    private val prefs: SharedPreferences

    init {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        prefs = EncryptedSharedPreferences.create(
            context,
            PREFS_FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    override suspend fun store(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    override suspend fun retrieve(key: String): String? {
        return prefs.getString(key, null)
    }

    override suspend fun delete(key: String) {
        prefs.edit().remove(key).apply()
    }

    override suspend fun contains(key: String): Boolean {
        return prefs.contains(key)
    }

    override suspend fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_FILE_NAME = "cryptx_secure_storage"
    }
}
