package com.cryptx.cryptx.core.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Creates a configured Ktor HttpClient with:
 * - JSON content negotiation
 * - Timeout (connect=10s, request=30s, socket=30s)
 * - Retry (3 attempts, exponential backoff)
 * - Certificate pinning (platform-specific via engine config)
 * - Logging (headers only by default)
 *
 * Uses platform-specific engine via expect/actual.
 */
object HttpClientFactory {

    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        prettyPrint = false
        coerceInputValues = true
    }

    fun create(enableLogging: Boolean = false): HttpClient {
        return HttpClient(httpClientEngine()) {
            // Certificate pinning is configured via platform engine config
            configurePlatformPinning(this)

            install(ContentNegotiation) {
                json(json)
            }

            install(HttpTimeout) {
                connectTimeoutMillis = 10_000
                requestTimeoutMillis = 30_000
                socketTimeoutMillis = 30_000
            }

            install(HttpRequestRetry) {
                retryOnServerErrors(maxRetries = 3)
                exponentialDelay()
            }

            if (enableLogging) {
                install(Logging) {
                    level = LogLevel.HEADERS
                }
            }
        }
    }
}
