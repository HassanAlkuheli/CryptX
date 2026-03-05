package com.cryptx.cryptx.data.blockchain

import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.data.network.BitcoinRestClient
import com.cryptx.cryptx.domain.model.*
import com.cryptx.cryptx.domain.repository.BlockchainRepository
import kotlinx.serialization.json.*

/**
 * BlockchainRepository implementation for Bitcoin (mainnet & testnet)
 * using the BlockCypher REST API.
 */
class BitcoinBlockchainRepository(
    override val chain: Chain,
    private val btcClient: BitcoinRestClient = BitcoinRestClient()
) : BlockchainRepository {

    override suspend fun getNativeBalance(address: String): String {
        val info = btcClient.getAddressBalance(chain, address)
        return BitcoinRestClient.satoshiToBtcString(info.balanceSatoshi)
    }

    override suspend fun getTokenBalances(address: String): List<TokenBalance> {
        val info = btcClient.getAddressBalance(chain, address)
        val formatted = BitcoinRestClient.satoshiToBtcString(info.balanceSatoshi)

        return listOf(
            TokenBalance(
                chain = chain,
                contractAddress = null,
                symbol = chain.symbol,
                name = chain.chainName,
                decimals = chain.decimals,
                balance = info.balanceSatoshi.toString(),
                balanceFormatted = formatted
            )
        )
    }

    override suspend fun getTransactionHistory(address: String, limit: Int): List<ChainTransaction> {
        return try {
            val txs = btcClient.getTransactions(chain, address, limit)
            txs.mapNotNull { tx ->
                try {
                    val hash = tx["hash"]?.let { it.jsonPrimitive.content } ?: return@mapNotNull null
                    val blockHeight = tx["block_height"]?.let { it.jsonPrimitive.longOrNull }
                    val confirmed = tx["confirmed"]?.let { it.jsonPrimitive.contentOrNull }
                    val fees = tx["fees"]?.let { it.jsonPrimitive.longOrNull }

                    // Extract first input address and first output address
                    val inputs = tx["inputs"]?.jsonArray
                    val outputs = tx["outputs"]?.jsonArray
                    val fromAddr = inputs?.firstOrNull()?.jsonObject
                        ?.get("addresses")?.jsonArray
                        ?.firstOrNull()?.jsonPrimitive?.content ?: ""
                    val toAddr = outputs?.firstOrNull()?.jsonObject
                        ?.get("addresses")?.jsonArray
                        ?.firstOrNull()?.jsonPrimitive?.content ?: ""

                    // Total value of outputs
                    val totalValue = outputs?.sumOf {
                        it.jsonObject["value"]?.jsonPrimitive?.long ?: 0L
                    } ?: 0L

                    val status = when {
                        blockHeight != null && blockHeight > 0 -> ChainTxStatus.CONFIRMED
                        confirmed != null -> ChainTxStatus.CONFIRMED
                        else -> ChainTxStatus.PENDING
                    }

                    // Parse timestamp from confirmed field or use 0
                    val timestamp = try {
                        // BlockCypher uses ISO 8601 format; simplified parsing
                        0L // Will be refined with proper datetime parsing
                    } catch (_: Exception) {
                        0L
                    }

                    ChainTransaction(
                        txHash = hash,
                        chain = chain,
                        fromAddress = fromAddr,
                        toAddress = toAddr,
                        amount = BitcoinRestClient.satoshiToBtcString(totalValue),
                        fee = fees?.let { BitcoinRestClient.satoshiToBtcString(it) },
                        status = status,
                        timestamp = timestamp,
                        blockNumber = blockHeight
                    )
                } catch (_: Exception) {
                    null
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    override suspend fun estimateFee(from: String, to: String, amount: String): FeeEstimate {
        val feeEstimate = btcClient.estimateFee(chain)

        // Estimate for a standard P2PKH transaction (~250 bytes)
        val estimatedBytes = 250L
        val feeSatoshi = (feeEstimate.mediumFeeSatPerKb * estimatedBytes) / 1000
        val feeFormatted = BitcoinRestClient.satoshiToBtcString(feeSatoshi)

        return FeeEstimate(
            chain = chain,
            estimatedFee = feeFormatted,
            feeUnit = chain.symbol,
            fiatEquivalent = null
        )
    }

    override suspend fun broadcastTransaction(signedTx: ByteArray): Result<String> {
        return try {
            val hexTx = signedTx.joinToString("") { byteToHex(it) }
            val txHash = btcClient.broadcastTransaction(chain, hexTx)
            Result.success(txHash)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun byteToHex(b: Byte): String {
        val hex = "0123456789abcdef"
        val i = b.toInt() and 0xFF
        return "${hex[i shr 4]}${hex[i and 0x0F]}"
    }
}
