# CryptX — Dependency Inventory

> Auto-generated for release **v1.0.0**.  
> All runtime dependencies use **Apache 2.0**, **MIT**, or **BSD** licences.  
> Test-only dependencies (JUnit, Espresso, etc.) are **not** shipped in the final binary.

---

## Build Toolchain

| Tool | Version | License |
|---|---|---|
| Kotlin Multiplatform | 2.1.20 | Apache 2.0 |
| Android Gradle Plugin | 8.7.3 | Apache 2.0 |
| Kotlin Serialization Plugin | 2.1.20 | Apache 2.0 |
| Kotlin Compose Compiler Plugin | 2.1.20 | Apache 2.0 |
| SQLDelight Gradle Plugin | 2.0.2 | Apache 2.0 |
| Dagger Hilt Gradle Plugin | 2.52 | Apache 2.0 |

---

## Shared Module — `commonMain`

| Dependency | Version | License | Purpose |
|---|---|---|---|
| `org.jetbrains.kotlinx:kotlinx-coroutines-core` | 1.9.0 | Apache 2.0 | Structured concurrency / async |
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | 1.7.3 | Apache 2.0 | JSON serialization / deserialization |
| `org.jetbrains.kotlinx:kotlinx-datetime` | 0.6.1 | Apache 2.0 | Multiplatform date/time utilities |
| `io.ktor:ktor-client-core` | 3.0.3 | Apache 2.0 | HTTP client core API |
| `io.ktor:ktor-client-content-negotiation` | 3.0.3 | Apache 2.0 | Automatic content-type handling |
| `io.ktor:ktor-serialization-kotlinx-json` | 3.0.3 | Apache 2.0 | Ktor ↔ kotlinx.serialization bridge |
| `io.ktor:ktor-client-logging` | 3.0.3 | Apache 2.0 | HTTP request/response logging |
| `app.cash.sqldelight:coroutines-extensions` | 2.0.2 | Apache 2.0 | Flow-based reactive queries |

## Shared Module — `androidMain`

| Dependency | Version | License | Purpose |
|---|---|---|---|
| `io.ktor:ktor-client-okhttp` | 3.0.3 | Apache 2.0 | Ktor HTTP engine (OkHttp) for Android |
| `app.cash.sqldelight:android-driver` | 2.0.2 | Apache 2.0 | SQLDelight driver for Android SQLite |
| `net.zetetic:sqlcipher-android` | 4.5.7 | BSD-3-Clause | AES-256 encrypted SQLite database |
| `androidx.sqlite:sqlite-ktx` | 2.3.1 | Apache 2.0 | AndroidX SQLite KTX extensions |
| `androidx.security:security-crypto` | 1.1.0-alpha06 | Apache 2.0 | EncryptedSharedPreferences (key storage) |
| `androidx.biometric:biometric` | 1.1.0 | Apache 2.0 | Fingerprint / face-unlock integration |

## Shared Module — `iosMain`

| Dependency | Version | License | Purpose |
|---|---|---|---|
| `io.ktor:ktor-client-darwin` | 3.0.3 | Apache 2.0 | Ktor HTTP engine (URLSession) for iOS |
| `app.cash.sqldelight:native-driver` | 2.0.2 | Apache 2.0 | SQLDelight driver for iOS (SQLite) |

## Shared Module — `commonTest`

| Dependency | Version | License | Purpose |
|---|---|---|---|
| `org.jetbrains.kotlin:kotlin-test` | 2.1.20 | Apache 2.0 | Multiplatform test assertions |
| `org.jetbrains.kotlinx:kotlinx-coroutines-test` | 1.9.0 | Apache 2.0 | Test dispatchers / `runTest` |
| `io.ktor:ktor-client-mock` | 3.0.3 | Apache 2.0 | Mock HTTP engine for unit tests |

---

## Android App Module

### Core & Compose

| Dependency | Version | License | Purpose |
|---|---|---|---|
| `androidx.core:core-ktx` | 1.12.0 | Apache 2.0 | Kotlin extensions for Android core |
| `androidx.lifecycle:lifecycle-runtime-ktx` | 2.7.0 | Apache 2.0 | Lifecycle-aware coroutine scopes |
| `androidx.activity:activity-compose` | 1.8.2 | Apache 2.0 | Compose Activity integration |
| `androidx.compose:compose-bom` | 2024.02.02 | Apache 2.0 | Compose version alignment (BOM) |
| `androidx.compose.ui:ui` | BOM-managed | Apache 2.0 | Compose UI toolkit |
| `androidx.compose.ui:ui-graphics` | BOM-managed | Apache 2.0 | Compose graphics primitives |
| `androidx.compose.ui:ui-tooling-preview` | BOM-managed | Apache 2.0 | @Preview support |
| `androidx.compose.material3:material3` | BOM-managed | Apache 2.0 | Material Design 3 components |
| `androidx.compose.material:material-icons-extended` | BOM-managed | Apache 2.0 | Extended Material icon set |
| `androidx.lifecycle:lifecycle-viewmodel-compose` | 2.7.0 | Apache 2.0 | ViewModel integration for Compose |
| `androidx.navigation:navigation-compose` | 2.7.7 | Apache 2.0 | Compose Navigation component |

### Dependency Injection

| Dependency | Version | License | Purpose |
|---|---|---|---|
| `com.google.dagger:hilt-android` | 2.52 | Apache 2.0 | Dependency injection framework |
| `com.google.dagger:hilt-compiler` | 2.52 | Apache 2.0 | Hilt annotation processor (kapt) |
| `androidx.hilt:hilt-navigation-compose` | 1.2.0 | Apache 2.0 | Hilt ↔ Navigation Compose bridge |

### Platform Features

| Dependency | Version | License | Purpose |
|---|---|---|---|
| `androidx.biometric:biometric` | 1.1.0 | Apache 2.0 | Biometric authentication prompts |
| `com.journeyapps:zxing-android-embedded` | 4.3.0 | Apache 2.0 | QR code scanning & generation |
| `io.coil-kt:coil-compose` | 2.6.0 | Apache 2.0 | Async image loading for Compose |

### Testing (not shipped)

| Dependency | Version | License | Purpose |
|---|---|---|---|
| `junit:junit` | 4.13.2 | EPL 1.0 | Unit test framework |
| `androidx.test.ext:junit` | 1.1.5 | Apache 2.0 | AndroidX JUnit extensions |
| `androidx.test.espresso:espresso-core` | 3.5.1 | Apache 2.0 | UI interaction testing |
| `androidx.compose.ui:ui-test-junit4` | BOM-managed | Apache 2.0 | Compose UI tests |
| `com.google.dagger:hilt-android-testing` | 2.52 | Apache 2.0 | Hilt test utilities |
| `androidx.compose.ui:ui-tooling` | BOM-managed | Apache 2.0 | Compose debug tooling |
| `androidx.compose.ui:ui-test-manifest` | BOM-managed | Apache 2.0 | Test activity manifest |

---

## External API Services

All external services use **free tiers** or **public endpoints** — no paid subscriptions required.

| Service | Endpoint | Auth | Free Tier Limit | Purpose |
|---|---|---|---|---|
| Alchemy | `*.alchemy.com/v2/{key}` | API key (local.properties) | 300 M compute units / month | EVM JSON-RPC (ETH, Polygon, BNB) |
| Infura | `*.infura.io` (declared, not active) | API key (local.properties) | 100 K requests / day | Backup EVM RPC (not currently routed) |
| BlockCypher | `api.blockcypher.com/v1/btc/*` | Optional token | 200 requests / hour (no token) | Bitcoin REST API |
| CoinGecko | `api.coingecko.com/api/v3` | None (public) | 10-30 calls / min | Price data & token info |
| Solana Public RPC | `api.mainnet-beta.solana.com` | None (public) | Unlimited (best-effort) | Solana JSON-RPC |
| Solana Devnet RPC | `api.devnet.solana.com` | None (public) | Unlimited (best-effort) | Solana testnet |

---

## License Summary

| License | Count | Runtime / Test |
|---|---|---|
| Apache 2.0 | 38 | Runtime + Test |
| BSD-3-Clause | 1 | Runtime (`sqlcipher-android`) |
| EPL 1.0 | 1 | Test-only (`junit`) |

**Verdict:** All runtime dependencies are Apache 2.0 or BSD-3-Clause — fully permissive and compatible.  
No GPL, LGPL, AGPL, or proprietary licences present.
