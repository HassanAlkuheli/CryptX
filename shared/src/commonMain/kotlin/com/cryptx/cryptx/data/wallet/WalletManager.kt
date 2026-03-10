package com.cryptx.cryptx.data.wallet

import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.core.util.DomainResult
import com.cryptx.cryptx.core.util.toHexString
import com.cryptx.cryptx.crypto.encryption.KeyEncryption
import com.cryptx.cryptx.crypto.hd.Bip44
import com.cryptx.cryptx.crypto.hd.DerivedKey
import com.cryptx.cryptx.crypto.mnemonic.Mnemonic
import com.cryptx.cryptx.crypto.sha256
import com.cryptx.cryptx.domain.model.AccountInfo
import com.cryptx.cryptx.domain.model.UnlockedAccount
import com.cryptx.cryptx.domain.model.UnlockedWallet
import com.cryptx.cryptx.domain.model.WalletCreationResult
import com.cryptx.cryptx.domain.model.WalletInfo
import com.cryptx.cryptx.domain.repository.WalletCoreRepository
import com.cryptx.cryptx.platform.SecureStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock

/**
 * Core wallet manager implementing [WalletCoreRepository].
 *
 * Orchestrates:
 * - Mnemonic generation/import (BIP-39)
 * - HD key derivation (BIP-44)
 * - Key encryption (AES-256-GCM with PBKDF2)
 * - Secure storage of encrypted keys
 *
 * Keys are encrypted at rest with the user's PIN plus a PBKDF2-derived key.
 * The manager never stores plaintext keys — they are only available in memory
 * as [UnlockedWallet] instances while in active use.
 */
class WalletManager(
    private val secureStorage: SecureStorage
) : WalletCoreRepository {

    companion object {
        private const val KEY_WALLET_LIST = "wallet_list"
        private const val KEY_ACTIVE_WALLET = "active_wallet_id"
        private const val PREFIX_ENCRYPTED_MNEMONIC = "enc_mnemonic_"
        private const val PREFIX_WALLET_INFO = "wallet_info_"
        private const val PREFIX_ACCOUNT = "account_"
        private const val DEFAULT_CHAINS = "ETH,BTC" // Default chains for new wallets
    }

    override suspend fun createWallet(
        name: String,
        pin: String,
        wordCount: Int
    ): DomainResult<WalletCreationResult> = withContext(Dispatchers.Default) {
        try {
            // 1. Generate mnemonic
            val mnemonic = Mnemonic.generate(wordCount)
            // Keep the words for the caller so they can show the backup screen
            // without a costly decrypt round-trip.
            val words = mnemonic.split(" ")

            // 2. Derive seed
            val seed = Mnemonic.toSeed(mnemonic)

            // 3. Create wallet ID from seed hash
            val walletId = sha256(seed).copyOfRange(0, 16).toHexString()

            // 4. Derive keys for default chains
            val accounts = deriveAccountsFromSeed(seed, walletId, defaultChains())

            // 5. Encrypt mnemonic with PIN
            val encryptedMnemonic = KeyEncryption.encryptWithPin(
                mnemonic.encodeToByteArray(),
                pin
            )

            // 6. Store encrypted mnemonic
            secureStorage.store(
                "$PREFIX_ENCRYPTED_MNEMONIC$walletId",
                encryptedMnemonic.toHexString()
            )

            // 7. Create WalletInfo
            val walletInfo = WalletInfo(
                id = walletId,
                name = name,
                createdAt = Clock.System.now().toEpochMilliseconds(),
                accounts = accounts.map { it.first }
            )

            // 8. Store wallet info and accounts
            storeWalletInfo(walletInfo)
            accounts.forEach { (accountInfo, _) ->
                storeAccountInfo(walletId, accountInfo)
            }

            // 9. Add to wallet list
            addToWalletList(walletId)

            // 10. Set as active if first wallet
            if (getActiveWallet() == null) {
                setActiveWallet(walletId)
            }

            // Clean up sensitive data
            seed.fill(0)

            DomainResult.Success(WalletCreationResult(walletInfo, words))
        } catch (e: Exception) {
            DomainResult.Error(e.message ?: "Failed to create wallet", e)
        }
    }

    override suspend fun importFromMnemonic(
        mnemonic: String,
        name: String,
        pin: String
    ): DomainResult<WalletInfo> = withContext(Dispatchers.Default) {
        try {
            // Validate mnemonic
            require(Mnemonic.validate(mnemonic)) { "Invalid mnemonic phrase" }

            // Derive seed
            val seed = Mnemonic.toSeed(mnemonic)
            val walletId = sha256(seed).copyOfRange(0, 16).toHexString()

            // Check if wallet already exists — if so, upgrade chains and activate
            val existingWallets = getWalletList()
            if (walletId in existingWallets) {
                // Upgrade: derive any missing mainnet chain accounts
                val existingInfo = loadWalletInfo(walletId)
                val existingChains = existingInfo?.accounts?.map { it.chain }?.toSet() ?: emptySet()
                val neededChains = defaultChains().filter { it !in existingChains }
                if (neededChains.isNotEmpty()) {
                    val newAccounts = deriveAccountsFromSeed(seed, walletId, neededChains)
                    // Update account count
                    val updatedAccounts = (existingInfo?.accounts ?: emptyList()) + newAccounts.map { it.first }
                    val updatedWalletInfo = existingInfo?.copy(accounts = updatedAccounts)
                        ?: return@withContext DomainResult.Error("Wallet data corrupted")
                    storeWalletInfo(updatedWalletInfo)
                    newAccounts.forEach { (accountInfo, _) ->
                        storeAccountInfo(walletId, accountInfo)
                    }
                }
                seed.fill(0)
                // Set the existing wallet as active and return it
                setActiveWallet(walletId)
                val finalInfo = loadWalletInfo(walletId)
                    ?: return@withContext DomainResult.Error("Wallet data corrupted")
                return@withContext DomainResult.Success(finalInfo)
            }

            // Derive accounts
            val accounts = deriveAccountsFromSeed(seed, walletId, defaultChains())

            // Encrypt and store
            val encryptedMnemonic = KeyEncryption.encryptWithPin(
                mnemonic.trim().encodeToByteArray(),
                pin
            )
            secureStorage.store(
                "$PREFIX_ENCRYPTED_MNEMONIC$walletId",
                encryptedMnemonic.toHexString()
            )

            val walletInfo = WalletInfo(
                id = walletId,
                name = name,
                createdAt = Clock.System.now().toEpochMilliseconds(),
                accounts = accounts.map { it.first }
            )
            storeWalletInfo(walletInfo)
            accounts.forEach { (accountInfo, _) ->
                storeAccountInfo(walletId, accountInfo)
            }
            addToWalletList(walletId)

            if (getActiveWallet() == null) {
                setActiveWallet(walletId)
            }

            seed.fill(0)
            DomainResult.Success(walletInfo)
        } catch (e: Exception) {
            DomainResult.Error(e.message ?: "Failed to import wallet", e)
        }
    }

    override suspend fun importFromPrivateKey(
        privateKey: String,
        chain: Chain,
        name: String,
        pin: String
    ): DomainResult<WalletInfo> = withContext(Dispatchers.Default) {
        try {
            val keyBytes = hexToByteArray(privateKey.removePrefix("0x"))
            val walletId = sha256(keyBytes).copyOfRange(0, 16).toHexString()

            // Create a single account from the private key
            val derivedKey = DerivedKey(
                privateKey = keyBytes,
                chain = chain,
                path = "imported",
                keyType = com.cryptx.cryptx.crypto.hd.KeyType.SECP256K1,
                publicKey = if (chain != Chain.SOLANA && chain != Chain.SOLANA_DEVNET) {
                    com.cryptx.cryptx.crypto.ec.Secp256k1.compressPublicKey(
                        com.cryptx.cryptx.crypto.ec.Secp256k1.publicKeyFromPrivate(keyBytes)
                    )
                } else null,
                uncompressedPublicKey = if (chain != Chain.SOLANA && chain != Chain.SOLANA_DEVNET) {
                    com.cryptx.cryptx.crypto.ec.Secp256k1.uncompressPublicKey(
                        com.cryptx.cryptx.crypto.ec.Secp256k1.publicKeyFromPrivate(keyBytes)
                    )
                } else null
            )

            val address = Bip44.addressFromKey(derivedKey)

            // Encrypt the private key
            val encrypted = KeyEncryption.encryptWithPin(keyBytes, pin)
            secureStorage.store(
                "$PREFIX_ENCRYPTED_MNEMONIC$walletId",
                encrypted.toHexString()
            )

            val accountInfo = AccountInfo(
                chain = chain,
                address = address,
                derivationPath = "imported",
                publicKey = derivedKey.publicKey?.toHexString() ?: ""
            )

            val walletInfo = WalletInfo(
                id = walletId,
                name = name,
                createdAt = Clock.System.now().toEpochMilliseconds(),
                accounts = listOf(accountInfo)
            )

            storeWalletInfo(walletInfo)
            storeAccountInfo(walletId, accountInfo)
            addToWalletList(walletId)

            if (getActiveWallet() == null) {
                setActiveWallet(walletId)
            }

            keyBytes.fill(0)
            DomainResult.Success(walletInfo)
        } catch (e: Exception) {
            DomainResult.Error(e.message ?: "Failed to import private key", e)
        }
    }

    override suspend fun exportMnemonic(
        walletId: String,
        pin: String
    ): DomainResult<String> = withContext(Dispatchers.Default) {
        try {
            val encryptedHex = secureStorage.retrieve("$PREFIX_ENCRYPTED_MNEMONIC$walletId")
                ?: return@withContext DomainResult.Error("Wallet not found")

            val encrypted = hexToByteArray(encryptedHex)
            val decrypted = KeyEncryption.decryptWithPin(encrypted, pin)
            DomainResult.Success(decrypted.decodeToString())
        } catch (e: Exception) {
            DomainResult.Error("Invalid PIN or corrupted data", e)
        }
    }

    override suspend fun unlockWallet(
        walletId: String,
        pin: String
    ): DomainResult<UnlockedWallet> = withContext(Dispatchers.Default) {
        try {
            // Decrypt mnemonic
            val encryptedHex = secureStorage.retrieve("$PREFIX_ENCRYPTED_MNEMONIC$walletId")
                ?: return@withContext DomainResult.Error("Wallet not found")

            val encrypted = hexToByteArray(encryptedHex)
            val mnemonicBytes = KeyEncryption.decryptWithPin(encrypted, pin)
            val mnemonic = mnemonicBytes.decodeToString()

            // Get wallet info
            val walletInfo = loadWalletInfo(walletId)
                ?: return@withContext DomainResult.Error("Wallet info not found")

            // Derive seed and keys
            val seed = Mnemonic.toSeed(mnemonic)
            val accounts = walletInfo.accounts.map { accountInfo ->
                val derivedKey = if (accountInfo.derivationPath == "imported") {
                    // For imported keys, the "mnemonic" is actually the private key
                    DerivedKey(
                        privateKey = mnemonicBytes,
                        chain = accountInfo.chain,
                        path = "imported",
                        keyType = com.cryptx.cryptx.crypto.hd.KeyType.SECP256K1
                    )
                } else {
                    Bip44.deriveKeyForChain(seed, accountInfo.chain)
                }

                UnlockedAccount(
                    info = accountInfo,
                    privateKey = derivedKey.privateKey.copyOf()
                )
            }

            seed.fill(0)
            mnemonicBytes.fill(0)

            DomainResult.Success(
                UnlockedWallet(
                    info = walletInfo,
                    accounts = accounts
                )
            )
        } catch (e: Exception) {
            DomainResult.Error("Failed to unlock wallet: ${e.message}", e)
        }
    }

    override suspend fun deleteWallet(walletId: String): DomainResult<Unit> {
        return try {
            secureStorage.delete("$PREFIX_ENCRYPTED_MNEMONIC$walletId")
            secureStorage.delete("$PREFIX_WALLET_INFO$walletId")

            // Remove accounts
            val walletInfo = loadWalletInfo(walletId)
            walletInfo?.accounts?.forEachIndexed { index, _ ->
                secureStorage.delete("${PREFIX_ACCOUNT}${walletId}_$index")
            }

            // Remove from list
            val list = getWalletList().toMutableList()
            list.remove(walletId)
            secureStorage.store(KEY_WALLET_LIST, list.joinToString(","))

            // Update active wallet
            val activeId = secureStorage.retrieve(KEY_ACTIVE_WALLET)
            if (activeId == walletId) {
                val newActive = list.firstOrNull() ?: ""
                secureStorage.store(KEY_ACTIVE_WALLET, newActive)
            }

            DomainResult.Success(Unit)
        } catch (e: Exception) {
            DomainResult.Error(e.message ?: "Failed to delete wallet", e)
        }
    }

    override suspend fun getActiveWallet(): WalletInfo? {
        val activeId = secureStorage.retrieve(KEY_ACTIVE_WALLET)
        return if (activeId.isNullOrEmpty()) null else loadWalletInfo(activeId)
    }

    override suspend fun setActiveWallet(walletId: String) {
        secureStorage.store(KEY_ACTIVE_WALLET, walletId)
    }

    override suspend fun getAllWallets(): List<WalletInfo> {
        return getWalletList().mapNotNull { loadWalletInfo(it) }
    }

    override suspend fun getAccounts(walletId: String): List<AccountInfo> {
        val walletInfo = loadWalletInfo(walletId)
        return walletInfo?.accounts ?: emptyList()
    }

    override suspend fun upgradeWalletChains(
        walletId: String,
        pin: String
    ): DomainResult<WalletInfo> = withContext(Dispatchers.Default) {
        try {
            val existingInfo = loadWalletInfo(walletId)
                ?: return@withContext DomainResult.Error("Wallet not found")

            val existingChains = existingInfo.accounts.map { it.chain }.toSet()
            val neededChains = defaultChains().filter { it !in existingChains }

            if (neededChains.isEmpty()) {
                return@withContext DomainResult.Success(existingInfo)
            }

            // Decrypt mnemonic to get seed
            val encryptedHex = secureStorage.retrieve("$PREFIX_ENCRYPTED_MNEMONIC$walletId")
                ?: return@withContext DomainResult.Error("Wallet data not found")
            val encrypted = hexToByteArray(encryptedHex)
            val mnemonicBytes = KeyEncryption.decryptWithPin(encrypted, pin)
            val mnemonic = mnemonicBytes.decodeToString()
            val seed = Mnemonic.toSeed(mnemonic)

            // Derive accounts for missing chains
            val newAccounts = deriveAccountsFromSeed(seed, walletId, neededChains)
            seed.fill(0)

            // Update stored wallet
            val updatedAccounts = existingInfo.accounts + newAccounts.map { it.first }
            val updatedWalletInfo = existingInfo.copy(accounts = updatedAccounts)
            storeWalletInfo(updatedWalletInfo)
            newAccounts.forEach { (accountInfo, _) ->
                storeAccountInfo(walletId, accountInfo)
            }

            DomainResult.Success(updatedWalletInfo)
        } catch (e: Exception) {
            DomainResult.Error(e.message ?: "Failed to upgrade wallet chains", e)
        }
    }

    override suspend fun verifyPin(walletId: String, pin: String): Boolean {
        return try {
            val encryptedHex = secureStorage.retrieve("$PREFIX_ENCRYPTED_MNEMONIC$walletId")
                ?: return false
            val encrypted = hexToByteArray(encryptedHex)
            KeyEncryption.decryptWithPin(encrypted, pin)
            true
        } catch (_: Exception) {
            false
        }
    }

    // -- Private Helpers --

    private fun defaultChains(): List<Chain> = Chain.mainnetChains()

    private fun deriveAccountsFromSeed(
        seed: ByteArray,
        walletId: String,
        chains: List<Chain>
    ): List<Pair<AccountInfo, DerivedKey>> {
        return chains.map { chain ->
            val derivedKey = Bip44.deriveKeyForChain(seed, chain)
            val address = Bip44.addressFromKey(derivedKey)
            val path = Bip44.pathFor(chain)

            val accountInfo = AccountInfo(
                chain = chain,
                address = address,
                derivationPath = path,
                publicKey = derivedKey.publicKey?.toHexString() ?: ""
            )
            Pair(accountInfo, derivedKey)
        }
    }

    private suspend fun storeWalletInfo(walletInfo: WalletInfo) {
        // Serialize wallet info as a simple key-value format
        val data = buildString {
            appendLine("id=${walletInfo.id}")
            appendLine("name=${walletInfo.name}")
            appendLine("createdAt=${walletInfo.createdAt}")
            appendLine("accountCount=${walletInfo.accounts.size}")
        }
        secureStorage.store("$PREFIX_WALLET_INFO${walletInfo.id}", data)
    }

    private suspend fun loadWalletInfo(walletId: String): WalletInfo? {
        val data = secureStorage.retrieve("$PREFIX_WALLET_INFO$walletId") ?: return null
        val props = parseKeyValueString(data)

        val accountCount = props["accountCount"]?.toIntOrNull() ?: 0
        val accounts = (0 until accountCount).mapNotNull { i ->
            loadAccountInfo(walletId, i)
        }

        return WalletInfo(
            id = props["id"] ?: walletId,
            name = props["name"] ?: "Wallet",
            createdAt = props["createdAt"]?.toLongOrNull() ?: 0L,
            accounts = accounts
        )
    }

    private suspend fun storeAccountInfo(walletId: String, accountInfo: AccountInfo) {
        val walletInfo = loadWalletInfo(walletId)
        val existingIndex = walletInfo?.accounts?.indexOfFirst { acc ->
            acc.chain == accountInfo.chain && acc.derivationPath == accountInfo.derivationPath
        } ?: -1
        val index = if (existingIndex >= 0) existingIndex else (walletInfo?.accounts?.size ?: 0)

        val data = buildString {
            appendLine("chain=${accountInfo.chain.name}")
            appendLine("address=${accountInfo.address}")
            appendLine("path=${accountInfo.derivationPath}")
            appendLine("pubKey=${accountInfo.publicKey}")
        }
        secureStorage.store("${PREFIX_ACCOUNT}${walletId}_$index", data)
    }

    private suspend fun loadAccountInfo(walletId: String, index: Int): AccountInfo? {
        val data = secureStorage.retrieve("${PREFIX_ACCOUNT}${walletId}_$index") ?: return null
        val props = parseKeyValueString(data)

        val chainName = props["chain"] ?: return null
        val chain = try {
            Chain.valueOf(chainName)
        } catch (_: Exception) {
            return null
        }

        return AccountInfo(
            chain = chain,
            address = props["address"] ?: "",
            derivationPath = props["path"] ?: "",
            publicKey = props["pubKey"] ?: ""
        )
    }

    private suspend fun getWalletList(): List<String> {
        val raw = secureStorage.retrieve(KEY_WALLET_LIST) ?: return emptyList()
        return raw.split(",").filter { it.isNotBlank() }
    }

    private suspend fun addToWalletList(walletId: String) {
        val list = getWalletList().toMutableList()
        if (walletId !in list) {
            list.add(walletId)
        }
        secureStorage.store(KEY_WALLET_LIST, list.joinToString(","))
    }

    private fun parseKeyValueString(data: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        for (line in data.lines()) {
            val eqIndex = line.indexOf('=')
            if (eqIndex > 0) {
                map[line.substring(0, eqIndex)] = line.substring(eqIndex + 1)
            }
        }
        return map
    }

    private fun hexToByteArray(hex: String): ByteArray {
        val clean = hex.removePrefix("0x")
        return ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }
}
