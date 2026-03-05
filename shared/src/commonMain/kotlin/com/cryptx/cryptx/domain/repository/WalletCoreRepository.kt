package com.cryptx.cryptx.domain.repository

import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.core.util.DomainResult
import com.cryptx.cryptx.domain.model.AccountInfo
import com.cryptx.cryptx.domain.model.UnlockedWallet
import com.cryptx.cryptx.domain.model.WalletInfo

/**
 * Repository for wallet management — creation, import, export, and secure storage.
 * This is the core wallet interface for the non-custodial wallet.
 */
interface WalletCoreRepository {
    /**
     * Create a new wallet with a randomly generated mnemonic.
     * The private keys are encrypted with the given PIN before storage.
     */
    suspend fun createWallet(name: String, pin: String, wordCount: Int = 12): DomainResult<WalletInfo>

    /**
     * Import a wallet from a BIP-39 mnemonic phrase.
     */
    suspend fun importFromMnemonic(
        mnemonic: String,
        name: String,
        pin: String
    ): DomainResult<WalletInfo>

    /**
     * Import a single account from a private key for a specific chain.
     */
    suspend fun importFromPrivateKey(
        privateKey: String,
        chain: Chain,
        name: String,
        pin: String
    ): DomainResult<WalletInfo>

    /**
     * Export the mnemonic phrase for backup. Requires PIN verification.
     */
    suspend fun exportMnemonic(walletId: String, pin: String): DomainResult<String>

    /**
     * Unlock a wallet to get access to signing keys. Requires PIN.
     * The returned UnlockedWallet should be cleared from memory after use.
     */
    suspend fun unlockWallet(walletId: String, pin: String): DomainResult<UnlockedWallet>

    /**
     * Delete a wallet and all associated data.
     */
    suspend fun deleteWallet(walletId: String): DomainResult<Unit>

    /**
     * Get the currently active wallet (if any).
     */
    suspend fun getActiveWallet(): WalletInfo?

    /**
     * Set a wallet as the active wallet.
     */
    suspend fun setActiveWallet(walletId: String)

    /**
     * List all wallets on this device.
     */
    suspend fun getAllWallets(): List<WalletInfo>

    /**
     * Get all accounts for a wallet.
     */
    suspend fun getAccounts(walletId: String): List<AccountInfo>

    /**
     * Verify that a PIN is correct for a given wallet.
     */
    suspend fun verifyPin(walletId: String, pin: String): Boolean
}
