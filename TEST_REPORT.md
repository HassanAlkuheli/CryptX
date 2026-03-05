# CryptX Wallet — TEST REPORT

> **Date:** June 2025  
> **Platform:** Kotlin Multiplatform (Android + iOS)  
> **Kotlin:** 2.1.20 · **Ktor:** 3.0.3 · **Gradle:** 9.2.1  
> **Test runner:** `./gradlew :shared:testDebugUnitTest --rerun-tasks`

---

## 1. Shared Module Unit Tests — Summary

| Metric        | Value   |
|---------------|---------|
| **Total**     | **256** |
| **Passed**    | **256** |
| **Failed**    | **0**   |
| **Pass Rate** | **100 %** |

### 1.1 Results by Test Class (26 classes)

| # | Test Class | Tests | Status |
|---|-----------|-------|--------|
| 1 | `BitcoinRestClientTest` | 16 | ✅ |
| 2 | `CertificatePinTest` | 13 | ✅ |
| 3 | `CoinGeckoClientTest` | 11 | ✅ |
| 4 | `EncryptedKeyBlobTest` | 5 | ✅ |
| 5 | `EncryptionTest` | 8 | ✅ |
| 6 | `EvmJsonRpcClientTest` | 20 | ✅ |
| 7 | `HDKeyDerivationTest` | 11 | ✅ |
| 8 | `MnemonicTest` | 12 | ✅ |
| 9 | `PinLockoutTest` | 15 | ✅ |
| 10 | `SolanaRpcClientTest` | 19 | ✅ |
| 11 | `TransactionSigningTest` | 14 | ✅ |
| 12 | `WalletManagerTest` | 16 | ✅ |
| 13 | `BalanceItemRepositoryTest` | 5 | ✅ |
| 14 | `NetworkRepositoryTest` | 7 | ✅ |
| 15 | `SymbolPriceRepositoryTest` | 6 | ✅ |
| 16 | `TransactionRepositoryTest` | 7 | ✅ |
| 17 | `WalletRepositoryTest` | 9 | ✅ |
| 18 | `EstimateFeeUseCaseTest` | 9 | ✅ |
| 19 | `GenerateReceiveAddressUseCaseTest` | 10 | ✅ |
| 20 | `GetWalletUseCaseTest` | 4 | ✅ |
| 21 | `SendTransactionUseCaseTest` | 6 | ✅ |
| 22 | `TransactionFlowIntegrationTest` | 7 | ✅ |
| 23 | `ValidateAddressUseCaseTest` | 14 | ✅ |
| 24 | `HoldingViewModelTest` | 4 | ✅ |
| 25 | `ProfileViewModelTest` | 3 | ✅ |
| 26 | `WalletViewModelTest` | 5 | ✅ |

### 1.2 Coverage by Architectural Layer

| Layer | Classes Tested | Tests |
|-------|---------------|-------|
| **Crypto / Core** | Mnemonic, HDKeyDerivation, Encryption, WalletManager, TransactionSigning, CertificatePin, PinLockout, EncryptedKeyBlob | 94 |
| **Network Clients** (MockEngine) | EvmJsonRpcClient, BitcoinRestClient, SolanaRpcClient, CoinGeckoClient | 66 |
| **Repositories** | Wallet, Transaction, SymbolPrice, Network, BalanceItem | 34 |
| **Use Cases** | GetWallet, SendTransaction, ValidateAddress, GenerateReceiveAddress, EstimateFee, TransactionFlowIntegration | 50 |
| **ViewModels** | Wallet, Profile, Holding | 12 |

### 1.3 Test Doubles

| Double | Type | Used By |
|--------|------|---------|
| `FakeWalletRepository` | In-memory fake | GetWalletUseCaseTest, SendTransactionUseCaseTest, WalletViewModelTest |
| `FakeNetworkRepository` | In-memory fake | SendTransactionUseCaseTest, NetworkRepositoryTest |
| `FakeWalletCoreRepository` | In-memory fake | TransactionSigningTest |
| `FakeSecureStorage` | In-memory fake | WalletManagerTest, EncryptedKeyBlobTest |
| Ktor `MockEngine` | HTTP mock | EvmJsonRpc, BitcoinRest, SolanaRpc, CoinGecko client tests |

---

## 2. Tests Added in Phase 8

80 new tests were added during Phase 8 (from 176 → 256):

### New Test Files (66 tests)
- **EvmJsonRpcClientTest** (20 tests) — MockEngine JSON-RPC: getBalance, getTransactionCount, estimateGas, getGasPrice, sendRawTransaction, getBlockNumber, RPC error handling; companion helpers: hexToLong, longToHex, ethToWeiHex, weiHexToEthString, formatDecimal
- **BitcoinRestClientTest** (16 tests) — MockEngine REST: getAddressBalance, estimateFee, broadcastTransaction, getUtxos; companion: satoshiToBtcString, btcToSatoshi, round-trip
- **SolanaRpcClientTest** (19 tests) — MockEngine JSON-RPC: getBalance, getLatestBlockhash, sendTransaction, getSlot, getSignaturesForAddress, RPC errors; companion: lamportsToSolString, solToLamports, DEFAULT_FEE_LAMPORTS
- **CoinGeckoClientTest** (11 tests) — MockEngine REST: getPrice, getPrices, getCachedPrice, getTokenInfo, cache hit, unknown symbol, network error

### Expanded Existing Tests (14 tests)
- **GetWalletUseCaseTest** +3 → 4: balances list, error propagation, getPriceHistory
- **SendTransactionUseCaseTest** +3 → 6: no network, unknown symbol, repository failure
- **WalletViewModelTest** +4 → 5: isLoading, error state, error clear on retry, refresh
- **ProfileViewModelTest** +2 → 3: isLoading, error state (anonymous failing repo)
- **HoldingViewModelTest** +2 → 4: isLoading, error state (failing price repository)

---

## 3. Step 8.4 — Android Instrumented Tests (Manual)

> Requires: Android emulator or device, `./gradlew :androidApp:app:connectedDebugAndroidTest`

### Checklist

- [ ] App launches without crash
- [ ] `FLAG_SECURE` prevents screenshots (adb screencap should be blank)
- [ ] Root detection dialog shows on rooted device/emulator
- [ ] Clipboard auto-clear after 30 seconds (copy address → wait → paste)
- [ ] PIN lockout: 3 wrong PINs → 30s lockout message
- [ ] Navigation between Wallet / Send / Receive / Profile screens
- [ ] Balance & holdings display correctly
- [ ] KeyStore-based encryption works (data persists across restarts)

---

## 4. Step 8.5 — iOS UI Tests (Manual)

> Requires: macOS with Xcode 16+, `xcodebuild test -scheme iosApp -destination 'platform=iOS Simulator'`

### Checklist

- [ ] App launches without crash on iOS Simulator
- [ ] Blur overlay appears when app goes to background (scenePhase)
- [ ] Jailbreak detection triggers on jailbroken device
- [ ] Clipboard auto-clear after 30 seconds
- [ ] Keychain-backed secure storage persists data
- [ ] SwiftUI screens render correctly (Wallet, Send, Receive, Profile)
- [ ] iOS KMP shared library links and runs correctly

---

## 5. Step 8.6 — E2E Testnet Validation Checklist

> **Network:** Use testnet/devnet for all chains (Sepolia, Bitcoin testnet3, Solana devnet)

### Wallet Creation & Recovery
- [ ] Generate new 12-word mnemonic
- [ ] Derive HD keys for ETH, BTC, SOL (BIP44 paths)
- [ ] Export mnemonic → re-import → same addresses derived
- [ ] Encrypted mnemonic stored in platform secure storage

### Balance & Price
- [ ] Fetch testnet ETH balance via EVM JSON-RPC
- [ ] Fetch testnet BTC balance via BlockCypher
- [ ] Fetch devnet SOL balance via Solana RPC
- [ ] CoinGecko price fetch and 60s caching works

### Transaction Signing & Sending
- [ ] Estimate gas on EVM testnet
- [ ] Sign and broadcast EVM transaction → tx hash returned
- [ ] Estimate fee on BTC testnet
- [ ] Sign and broadcast BTC transaction → tx hash returned
- [ ] Get latest blockhash on Solana devnet
- [ ] Sign and broadcast SOL transaction → signature returned

### Address Validation
- [ ] Valid EVM address accepted (42-char hex)
- [ ] Valid BTC address accepted (P2PKH, P2SH, Bech32)
- [ ] Valid SOL address accepted (Base58, 32-44 chars)
- [ ] Invalid addresses rejected with clear error message

---

## 6. Step 8.7 — Security Checklist

### Cryptographic Security
- [x] BIP39 mnemonic generation with CSPRNG (256-bit entropy)
- [x] BIP44 HD key derivation with hardened paths
- [x] AES-256-GCM encryption for mnemonic storage
- [x] Platform-native secure storage (Android KeyStore / iOS Keychain)
- [x] No plaintext secrets in logs or storage

### Network Security
- [x] SSL certificate pinning configured for:
  - Ethereum RPC endpoints
  - BlockCypher API
  - Solana RPC endpoints
  - CoinGecko API
- [x] Certificate pin validation in `CertificatePinTest` (13 tests)

### Device Security
- [x] Root/jailbreak detection (`DeviceSecurityChecker`)
  - Android: su binary, test-keys build props, root management apps
  - iOS: Cydia paths, sandbox escape, symlink checks
- [x] Screenshot prevention (Android `FLAG_SECURE`, iOS blur overlay)
- [x] Clipboard auto-clear after 30 seconds
  - Android: `ClipboardManager.setPrimaryClip` with Handler.postDelayed
  - iOS: `UIPasteboard.general.string = ""` with dispatch_after

### Authentication Security
- [x] PIN lockout with progressive delays (30s → 5min → 15min)
- [x] Data wipe after 10 consecutive failed PIN attempts
- [x] PinLockoutManager tested (15 tests) with injectable clock
- [x] Encrypted key blob isolation (`EncryptedKeyBlobTest`, 5 tests)

---

## 7. Build Environment

```
OS:      Windows 11
JDK:     21
Kotlin:  2.1.20
Gradle:  9.2.1
AGP:     8.8.2
Ktor:    3.0.3
KMP targets: android, iosX64, iosArm64, iosSimulatorArm64
```

**Note:** iOS native compilation requires macOS. All Android JVM tests run on Windows.

---

## 8. Conclusion

All **256 shared unit tests pass at 100%** across 26 test classes covering:
- Core cryptographic operations (mnemonic, HD keys, encryption, signing)
- Network client communication (EVM, Bitcoin, Solana, CoinGecko) with Ktor MockEngine
- Repository layer data access
- Use case business logic with error handling
- ViewModel state management (success, loading, error flows)
- Security features (certificate pinning, PIN lockout, encrypted storage)

Manual testing checklists are provided for instrumented Android tests, iOS UI tests, end-to-end testnet validation, and security verification.
