package com.cryptx.cryptx.data.blockchain

import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.data.network.AlchemyTokenMetadata
import com.cryptx.cryptx.data.network.EvmJsonRpcClient
import com.cryptx.cryptx.domain.model.*
import com.cryptx.cryptx.domain.repository.BlockchainRepository
import kotlinx.datetime.Clock
import kotlinx.serialization.json.*

/**
 * BlockchainRepository implementation for EVM-compatible chains
 * (Ethereum, Polygon, BNB Chain, Sepolia).
 */
class EvmBlockchainRepository(
    override val chain: Chain,
    private val rpcClient: EvmJsonRpcClient = EvmJsonRpcClient()
) : BlockchainRepository {

    // Cache token metadata to avoid repeated lookups
    private val metadataCache = mutableMapOf<String, AlchemyTokenMetadata>()

    override suspend fun getNativeBalance(address: String): String {
        val hexBalance = rpcClient.getBalance(chain, address)
        return EvmJsonRpcClient.weiHexToEthString(hexBalance, chain.decimals)
    }

    override suspend fun getTokenBalances(address: String): List<TokenBalance> {
        val balances = mutableListOf<TokenBalance>()

        // Native balance
        val hexBalance = rpcClient.getBalance(chain, address)
        val formattedBalance = EvmJsonRpcClient.weiHexToEthString(hexBalance, chain.decimals)
        balances.add(
            TokenBalance(
                chain = chain,
                contractAddress = null,
                symbol = chain.symbol,
                name = chain.chainName,
                decimals = chain.decimals,
                balance = hexBalance,
                balanceFormatted = formattedBalance
            )
        )

        // ERC-20 tokens via Alchemy batch API
        try {
            val tokenBalancesBatch = rpcClient.getTokenBalancesBatch(chain, address)
            for (tb in tokenBalancesBatch) {
                try {
                    val metadata = metadataCache.getOrPut(tb.contractAddress) {
                        rpcClient.getTokenMetadata(chain, tb.contractAddress)
                    }
                    val formatted = EvmJsonRpcClient.weiHexToEthString(tb.tokenBalance, metadata.decimals)
                    balances.add(
                        TokenBalance(
                            chain = chain,
                            contractAddress = tb.contractAddress,
                            symbol = metadata.symbol,
                            name = metadata.name,
                            decimals = metadata.decimals,
                            balance = tb.tokenBalance,
                            balanceFormatted = formatted,
                            logoUrl = metadata.logo
                        )
                    )
                } catch (_: Exception) {
                    // Skip tokens whose metadata can't be resolved
                }
            }
        } catch (_: Exception) {
            // Graceful degradation: if Alchemy batch fails, return native-only
        }

        return balances
    }

    override suspend fun getTransactionHistory(address: String, limit: Int): List<ChainTransaction> {
        return try {
            val logs = rpcClient.getTransferLogs(chain, address)
            logs.take(limit).mapNotNull { log ->
                try {
                    val txHash = log["transactionHash"]?.let {
                        it.jsonPrimitive.content
                    } ?: return@mapNotNull null

                    val blockNumberHex = log["blockNumber"]?.let {
                        it.jsonPrimitive.content
                    } ?: "0x0"

                    val fromData = log["topics"]?.let {
                        it.jsonArray.getOrNull(1)?.jsonPrimitive?.content
                    }
                    val toData = log["topics"]?.let {
                        it.jsonArray.getOrNull(2)?.jsonPrimitive?.content
                    }

                    val from = fromData?.let { extractAddressFromTopic(it) } ?: ""
                    val to = toData?.let { extractAddressFromTopic(it) } ?: ""
                    val amount = log["data"]?.let { it.jsonPrimitive.content } ?: "0x0"

                    ChainTransaction(
                        txHash = txHash,
                        chain = chain,
                        fromAddress = from,
                        toAddress = to,
                        amount = amount,
                        fee = null,
                        status = ChainTxStatus.CONFIRMED,
                        timestamp = Clock.System.now().toEpochMilliseconds(),
                        blockNumber = EvmJsonRpcClient.hexToLong(blockNumberHex)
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
        val feeData = rpcClient.getFeeData(chain)
        val gasLimit = try {
            rpcClient.estimateGas(chain, from, to, amount)
        } catch (_: Exception) {
            21000L // standard transfer
        }

        val baseFee = EvmJsonRpcClient.hexToLong(feeData.baseFeePerGas)
        val priorityFee = EvmJsonRpcClient.hexToLong(feeData.maxPriorityFeePerGas)
        val maxFeePerGas = baseFee + priorityFee
        val estimatedFeeWei = gasLimit * maxFeePerGas
        val feeFormatted = EvmJsonRpcClient.weiHexToEthString(
            "0x${estimatedFeeWei.toString(16)}",
            chain.decimals
        )

        return FeeEstimate(
            chain = chain,
            estimatedFee = feeFormatted,
            feeUnit = chain.symbol,
            fiatEquivalent = null,
            gasLimit = gasLimit,
            gasPrice = EvmJsonRpcClient.longToHex(maxFeePerGas)
        )
    }

    override suspend fun broadcastTransaction(signedTx: ByteArray): Result<String> {
        return try {
            val hexTx = "0x" + signedTx.joinToString("") { byteToHex(it) }
            val txHash = rpcClient.sendRawTransaction(chain, hexTx)
            Result.success(txHash)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun extractAddressFromTopic(topic: String): String {
        // Topics are 32-byte hex; address is in the last 20 bytes
        val clean = topic.removePrefix("0x")
        return "0x${clean.takeLast(40)}"
    }

    private fun byteToHex(b: Byte): String {
        val hex = "0123456789abcdef"
        val i = b.toInt() and 0xFF
        return "${hex[i shr 4]}${hex[i and 0x0F]}"
    }
}
