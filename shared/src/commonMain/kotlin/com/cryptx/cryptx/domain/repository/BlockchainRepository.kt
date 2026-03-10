package com.cryptx.cryptx.domain.repository

import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.domain.model.ChainTransaction
import com.cryptx.cryptx.domain.model.FeeEstimate
import com.cryptx.cryptx.domain.model.TokenBalance

/**
 * Repository for interacting with a specific blockchain.
 * Each chain has its own implementation.
 */
interface BlockchainRepository {
    val chain: Chain

    /**
     * Fetch the native token balance for an address.
     * Returns the balance as a raw string (e.g., Wei for ETH, satoshi for BTC).
     */
    suspend fun getNativeBalance(address: String): String

    /**
     * Fetch all token balances (native + tokens) for an address.
     */
    suspend fun getTokenBalances(address: String): List<TokenBalance>

    /**
     * Fetch recent transaction history for an address.
     */
    suspend fun getTransactionHistory(address: String, limit: Int = 20): List<ChainTransaction>

    /**
     * Estimate the fee for a transaction.
     */
    suspend fun estimateFee(from: String, to: String, amount: String): FeeEstimate

    /**
     * Broadcast a signed transaction to the network.
     * Returns the transaction hash on success.
     */
    suspend fun broadcastTransaction(signedTx: ByteArray): Result<String>
}
