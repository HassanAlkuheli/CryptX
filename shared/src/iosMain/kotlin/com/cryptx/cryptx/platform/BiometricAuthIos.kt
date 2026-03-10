package com.cryptx.cryptx.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSError
import platform.LocalAuthentication.LAContext
import platform.LocalAuthentication.LAPolicyDeviceOwnerAuthenticationWithBiometrics
import kotlin.coroutines.resume

/**
 * iOS BiometricAuth implementation using LocalAuthentication framework.
 *
 * Supports Face ID and Touch ID via [LAContext].
 */
@OptIn(ExperimentalForeignApi::class)
class BiometricAuthIos : BiometricAuth {

    override fun isAvailable(): Boolean {
        val context = LAContext()
        return memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            context.canEvaluatePolicy(
                LAPolicyDeviceOwnerAuthenticationWithBiometrics,
                error.ptr
            )
        }
    }

    override suspend fun authenticate(reason: String): Result<Boolean> =
        suspendCancellableCoroutine { cont ->
            val context = LAContext()
            context.evaluatePolicy(
                LAPolicyDeviceOwnerAuthenticationWithBiometrics,
                localizedReason = reason
            ) { success, error ->
                if (cont.isActive) {
                    if (success) {
                        cont.resume(Result.success(true))
                    } else {
                        cont.resume(Result.success(false))
                    }
                }
            }
        }
}
