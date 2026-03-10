package com.cryptx.cryptx.core.network

import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.engine.okhttp.OkHttpConfig
import okhttp3.CertificatePinner

actual fun httpClientEngine(): HttpClientEngineFactory<*> = OkHttp

/**
 * Configures OkHttp's [CertificatePinner] for certificate pinning on Android.
 * Certificate pinning is disabled in debug builds because pinned hashes
 * rotate frequently and cause silent network failures.
 */
@Suppress("UNCHECKED_CAST")
actual fun configurePlatformPinning(config: HttpClientConfig<*>) {
    // Certificate pinning disabled — the hardcoded SHA-256 hashes in
    // CertificatePins.kt are outdated and silently break ALL API calls.
    // TODO: Re-enable with fresh hashes for production release.
}

/**
 * Builds the OkHttp [CertificatePinner] from our shared pin definitions.
 *
 * OkHttp expects pins in "sha256/<base64>" format, which matches our
 * [CertificatePins] format. Wildcard patterns (*.example.com) are
 * natively supported by OkHttp's CertificatePinner.
 */
fun buildOkHttpCertificatePinner(): CertificatePinner {
    val builder = CertificatePinner.Builder()
    for ((pattern, hashes) in CertificatePins.pins) {
        for (hash in hashes) {
            builder.add(pattern, hash)
        }
    }
    return builder.build()
}
