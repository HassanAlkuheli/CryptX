package com.cryptx.cryptx.usecase

import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.core.util.DomainResult
import com.cryptx.cryptx.domain.model.AccountInfo
import com.cryptx.cryptx.domain.model.WalletCreationResult
import com.cryptx.cryptx.domain.model.WalletInfo
import com.cryptx.cryptx.domain.model.UnlockedAccount
import com.cryptx.cryptx.domain.model.UnlockedWallet
import com.cryptx.cryptx.domain.repository.WalletCoreRepository

/**
 * Fake WalletCoreRepository for testing GenerateReceiveAddressUseCase and TransactionUseCase.
 */
class FakeWalletCoreRepository(
    private val accounts: List<AccountInfo> = listOf(
        AccountInfo(
            chain = Chain.ETHEREUM,
            address = "0x1234567890abcdef1234567890abcdef12345678",
            derivationPath = "m/44'/60'/0'/0/0",
            publicKey = "04" + "aa".repeat(64)
        ),
        AccountInfo(
            chain = Chain.BITCOIN,
            address = "1A1zP1eP5QGefi2DMPTfTL5SLmv7DivfNa",
            derivationPath = "m/44'/0'/0'/0/0",
            publicKey = "02" + "bb".repeat(32)
        ),
        AccountInfo(
            chain = Chain.SOLANA,
            address = "9WzDXwBbmkg8ZTbNMqUxvQRAyrZzDsGYdLVL9zYtAWWM",
            derivationPath = "m/44'/501'/0'/0'",
            publicKey = "cc".repeat(32)
        )
    )
) : WalletCoreRepository {

    private val walletInfo = WalletInfo(
        id = "test-wallet-1",
        name = "Test Wallet",
        accounts = accounts,
        createdAt = 1700000000L
    )

    var shouldReturnNoWallet = false
    var unlockShouldFail = false

    override suspend fun createWallet(name: String, pin: String, wordCount: Int): DomainResult<WalletCreationResult> {
        return DomainResult.Success(WalletCreationResult(walletInfo, listOf("test", "mnemonic", "words", "here", "one", "two", "three", "four", "five", "six", "seven", "eight")))
    }

    override suspend fun importFromMnemonic(mnemonic: String, name: String, pin: String): DomainResult<WalletInfo> {
        return DomainResult.Success(walletInfo)
    }

    override suspend fun importFromPrivateKey(privateKey: String, chain: Chain, name: String, pin: String): DomainResult<WalletInfo> {
        return DomainResult.Success(walletInfo)
    }

    override suspend fun exportMnemonic(walletId: String, pin: String): DomainResult<String> {
        return DomainResult.Success("test mnemonic words here")
    }

    override suspend fun unlockWallet(walletId: String, pin: String): DomainResult<UnlockedWallet> {
        if (unlockShouldFail) return DomainResult.Error("Invalid PIN")
        val unlockedAccounts = accounts.map { acc ->
            UnlockedAccount(info = acc, privateKey = ByteArray(32) { 1 })
        }
        return DomainResult.Success(UnlockedWallet(info = walletInfo, accounts = unlockedAccounts))
    }

    override suspend fun deleteWallet(walletId: String): DomainResult<Unit> {
        return DomainResult.Success(Unit)
    }

    override suspend fun getActiveWallet(): WalletInfo? {
        return if (shouldReturnNoWallet) null else walletInfo
    }

    override suspend fun setActiveWallet(walletId: String) {}

    override suspend fun getAllWallets(): List<WalletInfo> = listOf(walletInfo)

    override suspend fun getAccounts(walletId: String): List<AccountInfo> = accounts

    override suspend fun upgradeWalletChains(walletId: String, pin: String): DomainResult<WalletInfo> {
        return DomainResult.Success(walletInfo)
    }

    override suspend fun verifyPin(walletId: String, pin: String): Boolean = pin == "1234"
}
