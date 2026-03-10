package com.cryptx.cryptx.usecase

import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.core.util.DomainResult
import com.cryptx.cryptx.crypto.abi.Erc20Abi
import com.cryptx.cryptx.crypto.transaction.EvmTransaction
import com.cryptx.cryptx.crypto.transaction.EvmTransactionSigner
import com.cryptx.cryptx.data.blockchain.BlockchainRepositoryFactory
import com.cryptx.cryptx.data.network.EvmJsonRpcClient
import com.cryptx.cryptx.domain.model.FeeEstimate
import com.cryptx.cryptx.domain.model.TokenBalance
import com.cryptx.cryptx.domain.model.UnlockedAccount
import com.cryptx.cryptx.domain.repository.BlockchainRepository
import com.cryptx.cryptx.domain.repository.WalletCoreRepository

/**
 * Unified use case for building, signing, and sending transactions across all supported chains.
 * Orchestrates wallet unlocking → fee estimation → signing → broadcast.
 */
class TransactionUseCase(
    private val walletCoreRepository: WalletCoreRepository
) {

    /**
     * Send native tokens on any supported chain.
     *
     * @param chain Target chain.
     * @param toAddress Recipient address.
     * @param amount Human-readable amount (e.g., "0.5" ETH, "0.001" BTC).
     * @param pin User's PIN to unlock wallet.
     * @return Transaction hash on success.
     */
    suspend fun sendNativeToken(
        chain: Chain,
        toAddress: String,
        amount: String,
        pin: String
    ): DomainResult<String> {
        return try {
            // 1. Get active wallet
            val walletInfo = walletCoreRepository.getActiveWallet()
                ?: return DomainResult.Error("No active wallet")

            // 2. Unlock wallet to get private key
            val unlocked = walletCoreRepository.unlockWallet(walletInfo.id, pin)
            if (unlocked is DomainResult.Error) {
                return DomainResult.Error(unlocked.message, unlocked.cause)
            }
            val wallet = (unlocked as DomainResult.Success).data
            val account = wallet.accounts.find { it.chain == chain }
                ?: return DomainResult.Error("No account for chain ${chain.chainName}")

            val privateKey = account.privateKey

            // 3. Get blockchain repository
            val repo = BlockchainRepositoryFactory.getRepository(chain)

            // 4. Build & sign based on chain type
            val txHash = when {
                chain.isEvmChain() -> sendEvmTransaction(chain, repo, account.address, toAddress, amount, privateKey)
                chain == Chain.BITCOIN || chain == Chain.BITCOIN_TESTNET -> {
                    sendBitcoinTransaction(chain, repo, account.address, toAddress, amount, privateKey)
                }
                chain == Chain.SOLANA || chain == Chain.SOLANA_DEVNET -> {
                    sendSolanaTransaction(chain, toAddress, amount, privateKey)
                }
                else -> throw Exception("Unsupported chain: ${chain.chainName}")
            }

            // 5. Clear sensitive data
            wallet.clear()

            DomainResult.Success(txHash)
        } catch (e: Exception) {
            DomainResult.Error(e.message ?: "Transaction failed", e)
        }
    }

    /**
     * Estimate the fee for a transaction before sending.
     */
    suspend fun estimateFee(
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
     * Get all token balances for an address on a chain.
     */
    suspend fun getBalances(chain: Chain, address: String): DomainResult<List<TokenBalance>> {
        return try {
            val repo = BlockchainRepositoryFactory.getRepository(chain)
            val balances = repo.getTokenBalances(address)
            DomainResult.Success(balances)
        } catch (e: Exception) {
            DomainResult.Error(e.message ?: "Balance fetch failed", e)
        }
    }

    /**
     * Send an ERC-20 token on an EVM chain.
     *
     * @param chain Target EVM chain.
     * @param contractAddress ERC-20 token contract address.
     * @param toAddress Recipient address.
     * @param amount Human-readable amount (e.g., "100" USDT).
     * @param decimals Token's decimal places (e.g., 6 for USDT, 18 for DAI).
     * @param pin User's PIN to unlock wallet.
     * @return Transaction hash on success.
     */
    suspend fun sendErc20Token(
        chain: Chain,
        contractAddress: String,
        toAddress: String,
        amount: String,
        decimals: Int,
        pin: String
    ): DomainResult<String> {
        return try {
            val walletInfo = walletCoreRepository.getActiveWallet()
                ?: return DomainResult.Error("No active wallet")

            val unlocked = walletCoreRepository.unlockWallet(walletInfo.id, pin)
            if (unlocked is DomainResult.Error) {
                return DomainResult.Error(unlocked.message, unlocked.cause)
            }
            val wallet = (unlocked as DomainResult.Success).data
            val account = wallet.accounts.find { it.chain == chain }
                ?: return DomainResult.Error("No account for chain ${chain.chainName}")

            val privateKey = account.privateKey

            // Encode ERC-20 transfer calldata
            val amountRaw = Erc20Abi.toRawAmount(amount, decimals)
            val calldata = Erc20Abi.encodeTransfer(toAddress, amountRaw)

            // Build, sign, and broadcast EVM transaction
            // to = contract address, value = 0 (no ETH), data = transfer calldata
            val txHash = buildAndSignEvmTx(
                chain = chain,
                fromAddress = account.address,
                toAddress = contractAddress,
                weiValue = 0L,
                data = calldata,
                privateKey = privateKey
            )

            wallet.clear()
            DomainResult.Success(txHash)
        } catch (e: Exception) {
            DomainResult.Error(e.message ?: "ERC-20 transfer failed", e)
        }
    }

    // ── EVM ─────────────────────────────────────────────────────────

    private suspend fun sendEvmTransaction(
        chain: Chain,
        repo: BlockchainRepository,
        fromAddress: String,
        toAddress: String,
        amount: String,
        privateKey: ByteArray
    ): String {
        // Convert amount to wei
        val weiHex = EvmJsonRpcClient.ethToWeiHex(amount, chain.decimals)
        val weiValue = EvmJsonRpcClient.hexToLong(weiHex)

        return buildAndSignEvmTx(
            chain = chain,
            fromAddress = fromAddress,
            toAddress = toAddress,
            weiValue = weiValue,
            data = ByteArray(0),
            privateKey = privateKey
        )
    }

    /**
     * Shared EVM transaction builder: nonce → fee data → gas estimate → sign → broadcast.
     * Used by both native sends (data = empty) and ERC-20 sends (data = calldata).
     */
    private suspend fun buildAndSignEvmTx(
        chain: Chain,
        fromAddress: String,
        toAddress: String,
        weiValue: Long,
        data: ByteArray,
        privateKey: ByteArray
    ): String {
        val evmClient = EvmJsonRpcClient()
        val rpcConfig = com.cryptx.cryptx.core.config.ApiConfig.getRpcConfig(chain)
        val chainId = rpcConfig.chainId.toLong()

        // Get nonce
        val nonce = evmClient.getTransactionCount(chain, fromAddress)

        // Get fee data
        val feeData = evmClient.getFeeData(chain)
        val baseFee = EvmJsonRpcClient.hexToLong(feeData.baseFeePerGas)
        val priorityFee = EvmJsonRpcClient.hexToLong(feeData.maxPriorityFeePerGas)
        val maxFeePerGas = baseFee * 2 + priorityFee

        // Convert value to hex for gas estimation
        val valueHex = if (weiValue == 0L) "0x0" else "0x${weiValue.toString(16)}"

        // Estimate gas (with data for ERC-20 transfers)
        val gasLimit = try {
            if (data.isNotEmpty()) {
                val dataHex = "0x" + data.joinToString("") { b ->
                    val i = b.toInt() and 0xFF
                    val hex = "0123456789abcdef"
                    "${hex[i shr 4]}${hex[i and 0x0F]}"
                }
                evmClient.estimateGasWithData(chain, fromAddress, toAddress, valueHex, dataHex)
            } else {
                evmClient.estimateGas(chain, fromAddress, toAddress, valueHex)
            }
        } catch (_: Exception) {
            if (data.isNotEmpty()) 65000L else 21000L // ERC-20 default vs native default
        }

        // Build transaction
        val tx = EvmTransaction(
            chainId = chainId,
            nonce = nonce,
            maxPriorityFeePerGas = priorityFee,
            maxFeePerGas = maxFeePerGas,
            gasLimit = gasLimit,
            to = toAddress,
            value = weiValue,
            data = data
        )

        // Sign
        val signedTx = EvmTransactionSigner.sign(tx, privateKey)

        // Broadcast
        val hexTx = "0x" + signedTx.joinToString("") { b ->
            val i = b.toInt() and 0xFF
            val hex = "0123456789abcdef"
            "${hex[i shr 4]}${hex[i and 0x0F]}"
        }
        return evmClient.sendRawTransaction(chain, hexTx)
    }

    // ── Bitcoin ─────────────────────────────────────────────────────

    private suspend fun sendBitcoinTransaction(
        chain: Chain,
        repo: BlockchainRepository,
        fromAddress: String,
        toAddress: String,
        amount: String,
        privateKey: ByteArray
    ): String {
        val btcClient = com.cryptx.cryptx.data.network.BitcoinRestClient()
        val amountSatoshi = com.cryptx.cryptx.data.network.BitcoinRestClient.btcToSatoshi(amount)

        // Get UTXOs
        val utxos = btcClient.getUtxos(chain, fromAddress)
        if (utxos.isEmpty()) throw Exception("No UTXOs available")

        // Estimate fee
        val feeEstimate = btcClient.estimateFee(chain)
        val txSizeEstimate = 250L // bytes
        val feeSatoshi = (feeEstimate.mediumFeeSatPerKb * txSizeEstimate) / 1000

        // Build UTXO inputs
        val utxoInputs = utxos.map { utxo ->
            com.cryptx.cryptx.crypto.transaction.UtxoInput(
                txHash = utxo.txHash,
                outputIndex = utxo.txOutputN,
                value = utxo.value
            )
        }

        // Build and sign transaction
        val signedTx = com.cryptx.cryptx.crypto.transaction.BitcoinTransactionBuilder.buildP2PKH(
            utxos = utxoInputs,
            toAddress = toAddress,
            amountSatoshi = amountSatoshi,
            feeSatoshi = feeSatoshi,
            changeAddress = fromAddress,
            privateKey = privateKey
        )

        // Broadcast
        val hexTx = signedTx.joinToString("") { b ->
            val i = b.toInt() and 0xFF
            val hex = "0123456789abcdef"
            "${hex[i shr 4]}${hex[i and 0x0F]}"
        }
        return btcClient.broadcastTransaction(chain, hexTx)
    }

    // ── Solana ──────────────────────────────────────────────────────

    private suspend fun sendSolanaTransaction(
        chain: Chain,
        toAddress: String,
        amount: String,
        privateKey: ByteArray
    ): String {
        val solClient = com.cryptx.cryptx.data.network.SolanaRpcClient()
        val lamports = com.cryptx.cryptx.data.network.SolanaRpcClient.solToLamports(amount)

        // Get recent blockhash
        val blockhash = solClient.getLatestBlockhash(chain)

        // Derive the Ed25519 public key from the 32-byte private seed
        val fromPubKey = com.cryptx.cryptx.crypto.ec.Ed25519.publicKeyFromPrivate(privateKey)
        val toPubKey = decodeBase58Pubkey(toAddress)

        val txBytes = com.cryptx.cryptx.crypto.transaction.SolanaTransactionBuilder.buildTransfer(
            fromPubKey = fromPubKey,
            toPubKey = toPubKey,
            lamports = lamports,
            recentBlockhash = blockhash.blockhash,
            privateKey = privateKey
        )

        // Encode to base64
        val base64Tx = encodeBase64(txBytes)
        return solClient.sendTransaction(chain, base64Tx)
    }

    // ── Helpers ─────────────────────────────────────────────────────

    private fun Chain.isEvmChain(): Boolean = when (this) {
        Chain.ETHEREUM, Chain.ETHEREUM_SEPOLIA, Chain.POLYGON, Chain.BNB_CHAIN -> true
        else -> false
    }

    private fun decodeBase58Pubkey(address: String): ByteArray {
        val alphabet = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
        var result = mutableListOf(0)
        for (char in address) {
            var carry = alphabet.indexOf(char)
            for (i in result.indices) {
                val value = result[i] * 58 + carry
                result[i] = value % 256
                carry = value / 256
                if (i + 1 < result.size) {
                    result[i + 1] += carry
                    carry = 0
                }
            }
            while (carry > 0) {
                result.add(carry % 256)
                carry /= 256
            }
        }
        val leadingZeros = address.takeWhile { it == '1' }.length
        return ByteArray(leadingZeros) + result.reversed().map { it.toByte() }.toByteArray()
    }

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
