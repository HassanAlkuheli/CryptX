package com.cryptx.cryptx.data.blockchain

import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.data.network.SolanaRpcClient
import com.cryptx.cryptx.domain.model.*
import com.cryptx.cryptx.domain.repository.BlockchainRepository

/**
 * BlockchainRepository implementation for Solana (mainnet & devnet)
 * using the Solana JSON-RPC API.
 */
class SolanaBlockchainRepository(
    override val chain: Chain,
    private val solanaClient: SolanaRpcClient = SolanaRpcClient()
) : BlockchainRepository {

    override suspend fun getNativeBalance(address: String): String {
        val lamports = solanaClient.getBalance(chain, address)
        return SolanaRpcClient.lamportsToSolString(lamports)
    }

    override suspend fun getTokenBalances(address: String): List<TokenBalance> {
        val balances = mutableListOf<TokenBalance>()

        // Native SOL balance
        val lamports = solanaClient.getBalance(chain, address)
        balances.add(
            TokenBalance(
                chain = chain,
                contractAddress = null,
                symbol = chain.symbol,
                name = chain.chainName,
                decimals = chain.decimals,
                balance = lamports.toString(),
                balanceFormatted = SolanaRpcClient.lamportsToSolString(lamports)
            )
        )

        // SPL token accounts
        try {
            val tokenAccounts = solanaClient.getTokenAccountsByOwner(chain, address)
            for (account in tokenAccounts) {
                balances.add(
                    TokenBalance(
                        chain = chain,
                        contractAddress = account.mint,
                        symbol = account.mint.take(6), // placeholder; could resolve via metadata
                        name = "SPL Token",
                        decimals = account.decimals,
                        balance = account.amount,
                        balanceFormatted = account.uiAmountString
                    )
                )
            }
        } catch (_: Exception) {
            // SPL token fetch failed — return native balance only
        }

        return balances
    }

    override suspend fun getTransactionHistory(address: String, limit: Int): List<ChainTransaction> {
        return try {
            val signatures = solanaClient.getSignaturesForAddress(chain, address, limit)
            signatures.map { sigInfo ->
                ChainTransaction(
                    txHash = sigInfo.signature,
                    chain = chain,
                    fromAddress = address,
                    toAddress = "", // Would need to parse full tx to get destination
                    amount = "0",
                    fee = null,
                    status = if (sigInfo.err == null) ChainTxStatus.CONFIRMED else ChainTxStatus.FAILED,
                    timestamp = (sigInfo.blockTime ?: 0L) * 1000, // Convert to millis
                    blockNumber = sigInfo.slot
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    override suspend fun estimateFee(from: String, to: String, amount: String): FeeEstimate {
        // Standard SOL transfer fee is 5000 lamports (0.000005 SOL)
        val feeLamports = SolanaRpcClient.DEFAULT_FEE_LAMPORTS
        val feeFormatted = SolanaRpcClient.lamportsToSolString(feeLamports)

        return FeeEstimate(
            chain = chain,
            estimatedFee = feeFormatted,
            feeUnit = chain.symbol,
            fiatEquivalent = null
        )
    }

    override suspend fun broadcastTransaction(signedTx: ByteArray): Result<String> {
        return try {
            // Convert to base64 for Solana RPC
            val base64Tx = encodeBase64(signedTx)
            val signature = solanaClient.sendTransaction(chain, base64Tx)
            Result.success(signature)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Simple Base64 encoder (Kotlin/Multiplatform compatible).
     */
    private fun encodeBase64(data: ByteArray): String {
        val table = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        val sb = StringBuilder()
        var i = 0
        while (i < data.size) {
            val b0 = data[i].toInt() and 0xFF
            val b1 = if (i + 1 < data.size) data[i + 1].toInt() and 0xFF else 0
            val b2 = if (i + 2 < data.size) data[i + 2].toInt() and 0xFF else 0
            val remaining = data.size - i

            sb.append(table[b0 shr 2])
            sb.append(table[((b0 and 0x03) shl 4) or (b1 shr 4)])
            if (remaining > 1) sb.append(table[((b1 and 0x0F) shl 2) or (b2 shr 6)]) else sb.append('=')
            if (remaining > 2) sb.append(table[b2 and 0x3F]) else sb.append('=')
            i += 3
        }
        return sb.toString()
    }
}
