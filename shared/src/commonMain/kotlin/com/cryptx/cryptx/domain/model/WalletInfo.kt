package com.cryptx.cryptx.domain.model

import com.cryptx.cryptx.core.config.Chain

/**
 * Represents a wallet that holds accounts across multiple chains.
 */
data class WalletInfo(
    val id: String,
    val name: String,
    val accounts: List<AccountInfo> = emptyList(),
    val createdAt: Long = 0L
)

/**
 * Result from wallet creation — includes the mnemonic so the UI can display
 * it for backup without a second decrypt round-trip.
 */
data class WalletCreationResult(
    val walletInfo: WalletInfo,
    val mnemonic: List<String>
)

/**
 * Represents a single account (address + key) on a specific chain.
 */
data class AccountInfo(
    val chain: Chain,
    val address: String,
    val derivationPath: String,
    val publicKey: String = ""
)

/**
 * An unlocked wallet with access to decrypted key material for signing.
 * This should only exist in memory during transaction signing and then be cleared.
 */
data class UnlockedWallet(
    val info: WalletInfo,
    val accounts: List<UnlockedAccount>
) {
    /**
     * Securely clear sensitive data from memory.
     */
    fun clear() {
        accounts.forEach { it.clear() }
    }
}

data class UnlockedAccount(
    val info: AccountInfo,
    val privateKey: ByteArray
) {
    val chain: Chain get() = info.chain
    val address: String get() = info.address

    fun clear() {
        privateKey.fill(0)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is UnlockedAccount) return false
        return info == other.info
    }

    override fun hashCode(): Int = info.hashCode()
}
