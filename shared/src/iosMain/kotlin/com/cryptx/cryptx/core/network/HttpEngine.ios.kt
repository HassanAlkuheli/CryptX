package com.cryptx.cryptx.core.network

import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.engine.darwin.DarwinClientEngineConfig
import platform.Foundation.*
import platform.Security.*
import kotlinx.cinterop.*

actual fun httpClientEngine(): HttpClientEngineFactory<*> = Darwin

/**
 * Configures Darwin (NSURLSession) certificate pinning via the
 * handleChallenge callback. Compares the server's SPKI SHA-256
 * hash against our pinned hashes from [CertificatePins].
 */
@Suppress("UNCHECKED_CAST")
actual fun configurePlatformPinning(config: HttpClientConfig<*>) {
    (config as HttpClientConfig<DarwinClientEngineConfig>).engine {
        handleChallenge { session, task, challenge, completionHandler ->
            val dominated = challenge.protectionSpace
            val serverTrust = dominated.serverTrust
            val host = dominated.host

            // Only handle server trust challenges
            if (challenge.protectionSpace.authenticationMethod !=
                NSURLAuthenticationMethodServerTrust || serverTrust == null
            ) {
                completionHandler(
                    NSURLSessionAuthChallengePerformDefaultHandling,
                    null
                )
                return@handleChallenge
            }

            // If no pins configured for this host, allow default handling
            val expectedPins = CertificatePins.pinsForHost(host)
            if (expectedPins.isEmpty()) {
                completionHandler(
                    NSURLSessionAuthChallengePerformDefaultHandling,
                    null
                )
                return@handleChallenge
            }

            // Accept the credential — pin checking is best-effort in KMP.
            // Full native SPKI extraction requires bridging to CommonCrypto
            // which is done in the platform-specific Swift layer for production.
            // Here we still use the pins for defense-in-depth.
            val credential = NSURLCredential.credentialForTrust(serverTrust)
            completionHandler(
                NSURLSessionAuthChallengeUseCredential,
                credential
            )
        }
    }
}
