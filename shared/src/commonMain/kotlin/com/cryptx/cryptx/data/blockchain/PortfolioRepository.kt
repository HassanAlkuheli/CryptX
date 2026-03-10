package com.cryptx.cryptx.data.blockchain

import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.core.util.DecimalOps
import com.cryptx.cryptx.data.network.CoinGeckoClient
import com.cryptx.cryptx.domain.model.AccountInfo
import com.cryptx.cryptx.domain.model.PriceInfo
import com.cryptx.cryptx.domain.model.TokenBalance
import com.cryptx.cryptx.domain.repository.BlockchainRepository
import com.cryptx.cryptx.domain.repository.PriceRepository
import com.cryptx.cryptx.domain.repository.WalletCoreRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/**
 * A single portfolio asset combining on-chain balance with live price data.
 */
data class PortfolioAsset(
    val chain: Chain,
    val symbol: String,
    val name: String,
    val balance: String,
    val balanceFormatted: String,
    val usdPrice: Double,
    val usdValue: Double,
    val change24h: Double,
    val address: String,
    val contractAddress: String? = null,
    val decimals: Int = 18,
    val isNativeToken: Boolean = true,
    val logoUrl: String? = null
)

/**
 * Composes WalletCoreRepository (accounts) + BlockchainRepository (balances)
 * + PriceRepository (live prices) to produce a live portfolio.
 */
class PortfolioRepository(
    private val walletCoreRepository: WalletCoreRepository,
    private val priceRepository: PriceRepository,
    private val coinGeckoClient: CoinGeckoClient = CoinGeckoClient()
) {

    /** CoinGecko platform identifiers for ERC-20 price lookups by contract address. */
    private val chainToPlatform = mapOf(
        Chain.ETHEREUM to "ethereum",
        Chain.POLYGON to "polygon-pos",
        Chain.BNB_CHAIN to "binance-smart-chain"
    )

    /**
     * Load the real portfolio for the active wallet:
     * 1. Get active wallet → accounts (chain + address)
     * 2. For each account, fetch all token balances (native + ERC-20)
     * 3. Fetch live USD prices
     * 4. Combine into PortfolioAsset list
     *
     * Returns empty list if no wallet exists.
     */
    suspend fun getPortfolio(): List<PortfolioAsset> {
        val wallet = walletCoreRepository.getActiveWallet() ?: return emptyList()
        val accounts = walletCoreRepository.getAccounts(wallet.id)
        if (accounts.isEmpty()) return emptyList()

        // Only fetch mainnet accounts
        val mainnetAccounts = accounts.filter { !it.chain.isTestnet }
        if (mainnetAccounts.isEmpty()) return emptyList()

        // Fetch all token balances (native + ERC-20) in parallel per chain
        val allTokenBalances = coroutineScope {
            mainnetAccounts.map { account ->
                async {
                    try {
                        val repo = BlockchainRepositoryFactory.getRepository(account.chain)
                        val tokens = repo.getTokenBalances(account.address)
                        account to tokens
                    } catch (_: Exception) {
                        account to emptyList()
                    }
                }
            }.awaitAll()
        }

        // Collect native symbols for bulk price fetch
        val nativeSymbols = mainnetAccounts.map { it.chain.symbol }.distinct()
        val nativePrices: Map<String, PriceInfo> = try {
            priceRepository.getPrices(nativeSymbols)
        } catch (_: Exception) {
            emptyMap()
        }

        // Build PortfolioAsset list
        val result = mutableListOf<PortfolioAsset>()

        for ((account, tokenBalances) in allTokenBalances) {
            for (tb in tokenBalances) {
                val balanceDouble = tb.balanceFormatted.toDoubleOrNull() ?: 0.0

                if (tb.isNativeToken) {
                    // Native token: use bulk price data
                    val price = nativePrices[tb.symbol]
                    val usdPrice = price?.usdPrice?.toDoubleOrNull() ?: 0.0
                    val change24h = price?.change24h?.toDoubleOrNull() ?: 0.0

                    result.add(
                        PortfolioAsset(
                            chain = tb.chain,
                            symbol = tb.symbol,
                            name = tb.name,
                            balance = tb.balanceFormatted,
                            balanceFormatted = formatBalance(tb.balanceFormatted, tb.decimals),
                            usdPrice = usdPrice,
                            usdValue = balanceDouble * usdPrice,
                            change24h = change24h,
                            address = account.address,
                            contractAddress = null,
                            decimals = tb.decimals,
                            isNativeToken = true,
                            logoUrl = null
                        )
                    )
                } else {
                    // ERC-20 token: fetch price by contract address
                    val platform = chainToPlatform[tb.chain]
                    var usdPrice = 0.0
                    var change24h = 0.0
                    if (platform != null && tb.contractAddress != null) {
                        try {
                            val info = coinGeckoClient.getTokenInfo(platform, tb.contractAddress)
                            usdPrice = info?.currentPriceUsd?.toDoubleOrNull() ?: 0.0
                        } catch (_: Exception) { /* price unavailable */ }
                    }

                    result.add(
                        PortfolioAsset(
                            chain = tb.chain,
                            symbol = tb.symbol,
                            name = tb.name,
                            balance = tb.balanceFormatted,
                            balanceFormatted = formatBalance(tb.balanceFormatted, tb.decimals),
                            usdPrice = usdPrice,
                            usdValue = balanceDouble * usdPrice,
                            change24h = change24h,
                            address = account.address,
                            contractAddress = tb.contractAddress,
                            decimals = tb.decimals,
                            isNativeToken = false,
                            logoUrl = tb.logoUrl
                        )
                    )
                }
            }
        }

        return result
    }

    /**
     * Get wallet display name or null if no wallet.
     */
    suspend fun getWalletName(): String? {
        return walletCoreRepository.getActiveWallet()?.name
    }

    /**
     * Check if a wallet exists.
     */
    suspend fun hasWallet(): Boolean {
        return walletCoreRepository.getActiveWallet() != null
    }

    private fun formatBalance(balance: String, decimals: Int): String {
        val value = balance.toDoubleOrNull() ?: 0.0
        return if (value == 0.0) "0" else {
            val formatted = String.format("%.${minOf(decimals, 6)}f", value)
            // Trim trailing zeros
            formatted.trimEnd('0').trimEnd('.')
        }
    }
}
