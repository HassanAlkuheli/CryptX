package com.cryptx.cryptx.core.network

import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.engine.okhttp.OkHttpConfig
import okhttp3.CertificatePinner

actual fun httpClientEngine(): HttpClientEngineFactory<*> = OkHttp

/**
 * Configures OkHttp's [CertificatePinner] for certificate pinning on Android.
 */
@Suppress("UNCHECKED_CAST")
actual fun configurePlatformPinning(config: HttpClientConfig<*>) {
    (config as HttpClientConfig<OkHttpConfig>).engine {
        config {
            certificatePinner(buildOkHttpCertificatePinner())
        }
    }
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
