package com.cryptx.cryptx.usecase

import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.core.util.DomainResult
import com.cryptx.cryptx.data.blockchain.BlockchainRepositoryFactory
import com.cryptx.cryptx.domain.model.FeeEstimate

/**
 * Standalone use case for fee estimation across all chains.
 *
 * Delegates to the appropriate chain's BlockchainRepository to get the current
 * fee estimate for a transaction of the specified parameters.
 *
 * Step 4.5: EstimateFeeUseCase.
 */
class EstimateFeeUseCase {

    /**
     * Estimate the fee for a transaction.
     *
     * @param chain Target blockchain.
     * @param fromAddress Sender address.
     * @param toAddress Recipient address.
     * @param amount Human-readable amount (e.g., "0.5" ETH).
     * @return FeeEstimate with chain, fee amount, unit, and optional gas details.
     */
    suspend fun execute(
        chain: Chain,
        fromAddress: String,
        toAddress: String,
        amount: String
    ): DomainResult<FeeEstimate> {
        return try {
            val repo = BlockchainRepositoryFactory.getRepository(chain)
            val fee = repo.estimateFee(fromAddress, toAddress, amount)
            DomainResult.Success(fee)
        } catch (e: Exception) {
            DomainResult.Error(e.message ?: "Fee estimation failed", e)
        }
    }

    /**
     * Get the default/minimum fee for a chain (no network call, static estimate).
     * Useful for showing an initial estimate while the real one loads.
     */
    fun getDefaultFee(chain: Chain): FeeEstimate {
        return when {
            chain.isEvmChain() -> FeeEstimate(
                chain = chain,
                estimatedFee = "0.001",
                feeUnit = chain.symbol,
                gasLimit = 21000L,
                gasPrice = "20000000000" // 20 gwei
            )
            chain == Chain.BITCOIN || chain == Chain.BITCOIN_TESTNET -> FeeEstimate(
                chain = chain,
                estimatedFee = "0.0001",
                feeUnit = "BTC"
            )
            chain == Chain.SOLANA || chain == Chain.SOLANA_DEVNET -> FeeEstimate(
                chain = chain,
                estimatedFee = "0.000005",
                feeUnit = "SOL"
            )
            else -> FeeEstimate(
                chain = chain,
                estimatedFee = "0",
                feeUnit = chain.symbol
            )
        }
    }

    private fun Chain.isEvmChain(): Boolean = when (this) {
        Chain.ETHEREUM, Chain.ETHEREUM_SEPOLIA, Chain.POLYGON, Chain.BNB_CHAIN -> true
        else -> false
    }
}
