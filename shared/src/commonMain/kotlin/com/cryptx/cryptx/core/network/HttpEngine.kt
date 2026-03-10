package com.cryptx.cryptx.core.network

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngineFactory

/**
 * Expect declaration for the platform-specific HTTP client engine.
 */
expect fun httpClientEngine(): HttpClientEngineFactory<*>

/**
 * Expect function to configure platform-specific certificate pinning
 * on the HttpClient engine. Called during [HttpClientFactory.create].
 */
expect fun configurePlatformPinning(config: HttpClientConfig<*>)
