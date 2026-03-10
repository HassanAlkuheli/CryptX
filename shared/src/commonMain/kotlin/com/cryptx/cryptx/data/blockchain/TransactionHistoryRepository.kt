package com.cryptx.cryptx.data.blockchain

import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.domain.model.ChainTransaction
import com.cryptx.cryptx.domain.repository.WalletCoreRepository

/**
 * Fetches real on-chain transaction history across all chains
 * for the active wallet's accounts.
 */
class TransactionHistoryRepository(
    private val walletCoreRepository: WalletCoreRepository
) {
    /**
     * Get merged transaction history across all mainnet chains,
     * sorted by timestamp descending (newest first).
     */
    suspend fun getTransactionHistory(limit: Int = 20): List<ChainTransaction> {
        val wallet = walletCoreRepository.getActiveWallet() ?: return emptyList()
        val accounts = walletCoreRepository.getAccounts(wallet.id)
        val mainnetAccounts = accounts.filter { !it.chain.isTestnet }
        if (mainnetAccounts.isEmpty()) return emptyList()

        val allTransactions = mutableListOf<ChainTransaction>()

        for (account in mainnetAccounts) {
            try {
                val repo = BlockchainRepositoryFactory.getRepository(account.chain)
                val txs = repo.getTransactionHistory(account.address, limit)
                allTransactions.addAll(txs)
            } catch (e: Exception) {
                // Skip chains that fail — don't break the whole list
            }
        }

        return allTransactions.sortedByDescending { it.timestamp }.take(limit)
    }

    /**
     * Get transaction history for a specific chain only.
     */
    suspend fun getTransactionHistoryForChain(chain: Chain, limit: Int = 20): List<ChainTransaction> {
        val wallet = walletCoreRepository.getActiveWallet() ?: return emptyList()
        val accounts = walletCoreRepository.getAccounts(wallet.id)
        val account = accounts.find { it.chain == chain } ?: return emptyList()

        return try {
            val repo = BlockchainRepositoryFactory.getRepository(chain)
            repo.getTransactionHistory(account.address, limit)
        } catch (e: Exception) {
            emptyList()
        }
    }
}
