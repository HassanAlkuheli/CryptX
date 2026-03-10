package com.cryptx.cryptx.domain.model

import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.core.util.BigDecimalString

/**
 * Token balance for a specific token on a specific chain.
 */
data class TokenBalance(
    val chain: Chain,
    val contractAddress: String?,  // null for native token
    val symbol: String,
    val name: String,
    val decimals: Int,
    val balance: String,  // Raw balance as string for precision
    val balanceFormatted: String,  // Human-readable balance
    val usdValue: BigDecimalString? = null,
    val logoUrl: String? = null
) {
    val isNativeToken: Boolean get() = contractAddress == null
}

/**
 * A chain transaction record.
 */
data class ChainTransaction(
    val txHash: String,
    val chain: Chain,
    val fromAddress: String,
    val toAddress: String,
    val amount: String,
    val fee: String?,
    val status: ChainTxStatus,
    val timestamp: Long,
    val blockNumber: Long? = null
)

enum class ChainTxStatus {
    PENDING,
    CONFIRMED,
    FAILED
}

/**
 * Fee estimate for a transaction.
 */
data class FeeEstimate(
    val chain: Chain,
    val estimatedFee: String,     // In chain native units
    val feeUnit: String,           // "ETH", "BTC", "SOL"
    val fiatEquivalent: BigDecimalString? = null,  // USD value
    val gasLimit: Long? = null,    // For EVM chains
    val gasPrice: String? = null   // For EVM chains
)

/**
 * Price information for an asset.
 */
data class PriceInfo(
    val symbol: String,
    val usdPrice: BigDecimalString,
    val change24h: BigDecimalString?,
    val lastUpdated: Long
)
