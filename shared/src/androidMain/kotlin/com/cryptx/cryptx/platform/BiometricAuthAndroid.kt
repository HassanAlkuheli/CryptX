package com.cryptx.cryptx.platform

import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/**
 * Android BiometricAuth implementation using AndroidX BiometricPrompt.
 *
 * Requires a [FragmentActivity] to display the system biometric dialog.
 * The [authenticate] call dispatches to the Main thread since
 * BiometricPrompt must be shown from the UI thread.
 */
class BiometricAuthAndroid(
    private val activity: FragmentActivity
) : BiometricAuth {

    override fun isAvailable(): Boolean {
        val manager = BiometricManager.from(activity)
        return manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
                BiometricManager.BIOMETRIC_SUCCESS
    }

    override suspend fun authenticate(reason: String): Result<Boolean> =
        withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { cont ->
                val executor = ContextCompat.getMainExecutor(activity)

                val callback = object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        if (cont.isActive) cont.resume(Result.success(true))
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        if (cont.isActive) {
                            when (errorCode) {
                                BiometricPrompt.ERROR_USER_CANCELED,
                                BiometricPrompt.ERROR_NEGATIVE_BUTTON,
                                BiometricPrompt.ERROR_CANCELED ->
                                    cont.resume(Result.success(false))
                                else ->
                                    cont.resume(
                                        Result.failure(
                                            SecurityException("Biometric error [$errorCode]: $errString")
                                        )
                                    )
                            }
                        }
                    }

                    override fun onAuthenticationFailed() {
                        // Don't complete — user can retry via the system dialog
                    }
                }

                val prompt = BiometricPrompt(activity, executor, callback)
                val promptInfo = BiometricPrompt.PromptInfo.Builder()
                    .setTitle("Authentication Required")
                    .setSubtitle(reason)
                    .setNegativeButtonText("Cancel")
                    .build()

                prompt.authenticate(promptInfo)
            }
        }
}
