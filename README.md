# CryptX — Kotlin Multiplatform Crypto Wallet

> **This is a publicly shareable version of CryptX.** All API keys and secrets have been removed. To run the project, supply your own keys in `local.properties` (see [Configuration](#configuration)).

> A production-grade, security-first cryptocurrency wallet built with **Kotlin Multiplatform** targeting Android and iOS. Features pure-Kotlin cryptography, ERC-20 token support, WalletConnect v2 dApp integration, and a glassmorphism UI.

---

## Features

| Feature | Details |
|---|---|
| **Multi-chain support** | Ethereum, Polygon, BNB Chain, Solana, Bitcoin (+ testnets) |
| **ERC-20 tokens** | Auto-discovery via Alchemy batch API, ABI-encoded transfers, token selector |
| **WalletConnect v2** | QR scan → session management → personal_sign request approval |
| **Pure-Kotlin crypto** | Secp256k1, Keccak-256, RIPEMD-160, SHA-256/512, BIP-39/44, RLP, EIP-1559 |
| **HD wallet** | BIP-39 mnemonic generation, BIP-44 multi-account derivation |
| **Secure storage** | AES-256-GCM key encryption, PBKDF2-SHA512 (10 000 iter), SQLCipher DB |
| **Glassmorphism UI** | Translucent glass cards, gradient borders, emerald glow orbs |
| **Offline-first** | SQLDelight local cache with background sync |

---

## Architecture

```
┌──────────────────────────────────────────────────────┐
│                     Android App                       │
│  Jetpack Compose · Hilt DI · Navigation Compose       │
│  ┌────────────┐ ┌──────────────┐ ┌────────────────┐  │
│  │ Screens    │ │  ViewModels  │ │  WalletConnect │  │
│  │ Components │ │  (StateFlow) │ │  SDK Bridge    │  │
│  └────────────┘ └──────┬───────┘ └────────────────┘  │
│                        │                              │
├────────────────────────┼──────────────────────────────┤
│                  Shared KMP Module                     │
│  ┌─────────────────────┴─────────────────────────┐    │
│  │               Use Cases                       │    │
│  │  TransactionUseCase · WCRequestHandler        │    │
│  └──────────────────┬────────────────────────────┘    │
│  ┌──────────────────┴────────────────────────────┐    │
│  │            Domain / Repository                │    │
│  │  WalletCore · Portfolio · EvmBlockchain       │    │
│  └──────────────────┬────────────────────────────┘    │
│  ┌──────────────────┴────────────────────────────┐    │
│  │           Crypto Primitives (pure Kotlin)     │    │
│  │  Secp256k1 · Keccak · AES-GCM · ERC-20 ABI   │    │
│  │  BIP-39/44 · RLP · EIP-1559 · EIP-191         │    │
│  └──────────────────┬────────────────────────────┘    │
│  ┌──────────────────┴────────────────────────────┐    │
│  │                Data Layer                     │    │
│  │  Ktor HTTP · SQLDelight · CoinGecko · Alchemy │    │
│  └───────────────────────────────────────────────┘    │
└──────────────────────────────────────────────────────┘
```

### Module Layout

```
crypto_wallet/
├── shared/                           # KMP shared module (Android + iOS)
│   └── src/commonMain/kotlin/
│       ├── crypto/                   # Pure-Kotlin cryptography
│       │   ├── abi/                  # ERC-20 ABI encoder
│       │   ├── ec/                   # Secp256k1 ECDSA, RFC 6979
│       │   ├── encryption/           # AES-256-GCM, PBKDF2
│       │   ├── hd/                   # BIP-44 HD key derivation
│       │   ├── mnemonic/             # BIP-39 mnemonic words
│       │   └── transaction/          # RLP, EIP-1559 Type 2 signing
│       ├── data/                     # Ktor clients, SQLDelight DAOs
│       ├── domain/                   # Models, WalletConnect domain
│       ├── usecase/                  # Business logic orchestration
│       └── viewmodel/                # Shared ViewModel (PortfolioState)
│
├── androidApp/                       # Android target
│   └── app/src/main/java/
│       ├── di/                       # Hilt modules + ViewModels
│       ├── navigation/               # Compose Navigation routes
│       ├── ui/
│       │   ├── components/           # GlassCard, BalanceCard, AssetItem, etc.
│       │   ├── screens/              # Dashboard, Send, Receive, AssetDetail, etc.
│       │   └── theme/                # Color, Theme, Background, Typography
│       └── walletconnect/            # WC SDK bridge (Android-only)
│
└── iosApp/                           # iOS target (Swift UI entry point)
```

---

## Tech Stack

| Layer | Technology |
|---|---|
| **UI** | Jetpack Compose, Material 3, Glassmorphism components |
| **DI** | Hilt 2.52 |
| **Networking** | Ktor 3.0.3 (OkHttp engine Android, Darwin engine iOS) |
| **Local DB** | SQLDelight 2.0.2 + SQLCipher |
| **WalletConnect** | WC v2 SDK BOM 1.31.2 (android-core + web3wallet) |
| **QR Scanning** | ZXing Android Embedded 4.3.0 |
| **APIs** | Alchemy (token balances, gas), CoinGecko (prices) |
| **Build** | Gradle 9.2, KMP plugin, Kotlin 2.1 |

---

## Cryptography

All signing and key management is implemented in **pure Kotlin** with no JNI or native library dependencies:

- **Secp256k1 ECDSA** — full curve arithmetic, deterministic `k` via RFC 6979
- **Keccak-256** — Ethereum address derivation, transaction hashing
- **SHA-256 / SHA-512** — BIP-39 checksum, PBKDF2
- **RIPEMD-160** — Bitcoin P2PKH address derivation
- **BIP-39** — 12/24-word mnemonic generation with entropy + checksum
- **BIP-44** — `m/44'/60'/0'/0/n` (ETH), `m/44'/501'/0'/0'` (SOL), `m/44'/0'/0'/0/n` (BTC)
- **RLP encoding** — Recursive Length Prefix for EVM transaction serialization
- **EIP-1559** — Type 2 transaction envelope (maxFeePerGas, maxPriorityFeePerGas)
- **EIP-191** — `personal_sign` message prefix for WalletConnect requests
- **ERC-20 ABI** — `transfer`, `balanceOf`, `approve`, `allowance` function encoding
- **AES-256-GCM** — Private key encryption at rest
- **PBKDF2-SHA512** — PIN-to-key derivation (10 000 iterations)

---

## State Management

Every ViewModel follows a consistent **unidirectional data flow** pattern:

```kotlin
data class SomeState(
    val data: T = default,
    val isLoading: Boolean = false,
    val error: String? = null
)

class SomeViewModel : ViewModel() {
    private val _state = MutableStateFlow(SomeState())
    val state: StateFlow<SomeState> = _state.asStateFlow()
}
```

ViewModels: `WalletViewModel` (shared), `DashboardViewModel`, `TransactionFlowViewModel`, `ReceiveViewModel`, `MarketViewModel`, `WalletSetupViewModel`, `WalletConnectViewModel`

---

## Building

```bash
# Android debug APK
./gradlew :androidApp:app:assembleDebug

# Run shared module unit tests
./gradlew :shared:testDebugUnitTest

# iOS framework (requires macOS)
./gradlew :iosApp:linkDebugFrameworkIosSimulatorArm64
```

### Prerequisites

- JDK 17+
- Android SDK 34
- Kotlin 2.1+

### Configuration

1. Set your Alchemy API key in `local.properties` or the relevant client file
2. Replace `YOUR_WALLETCONNECT_PROJECT_ID` in `AppModule.kt` with a real project ID from [WalletConnect Cloud](https://cloud.walletconnect.com)

---

## Testing

Unit tests live in `shared/src/commonTest/`:

```bash
./gradlew :shared:testDebugUnitTest
```

| Test Suite | Tests | Coverage |
|---|---|---|
| `Erc20AbiTest` | 13 | `encodeTransfer`, `encodeBalanceOf`, `encodeApprove`, `encodeAllowance`, `toRawAmount`, `padLeft32`, `hexToBytes` |
| `TransactionUseCaseTest` | fee estimation, native + ERC-20 routing |
| `CoinGeckoClientTest` | price API, error handling |

---

## License

MIT License — see [LICENSE](LICENSE) for details.

This project is a personal portfolio piece by **Hassan Alkuheli**, publicly shared for educational and demonstration purposes.
