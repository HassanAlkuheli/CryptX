package com.cryptx.cryptx.core.config

import kotlinx.serialization.Serializable

/**
 * Supported blockchain chains with their BIP-44 coin types and metadata.
 */
enum class Chain(
    val coinType: Int,
    val symbol: String,
    val chainName: String,
    val decimals: Int,
    val isTestnet: Boolean = false
) {
    BITCOIN(0, "BTC", "Bitcoin", 8),
    BITCOIN_TESTNET(0, "tBTC", "Bitcoin Testnet", 8, isTestnet = true),
    ETHEREUM(60, "ETH", "Ethereum", 18),
    POLYGON(60, "MATIC", "Polygon", 18),
    BNB_CHAIN(60, "BNB", "BNB Chain", 18),
    SOLANA(501, "SOL", "Solana", 9),
    SOLANA_DEVNET(501, "dSOL", "Solana Devnet", 9, isTestnet = true),
    ETHEREUM_SEPOLIA(60, "sETH", "Ethereum Sepolia", 18, isTestnet = true);

    companion object {
        fun fromSymbol(symbol: String): Chain? = entries.find { it.symbol == symbol }
        fun mainnetChains(): List<Chain> = entries.filter { !it.isTestnet }
        fun testnetChains(): List<Chain> = entries.filter { it.isTestnet }
    }
}

/**
 * RPC endpoint configuration for each chain.
 */
@Serializable
data class RpcConfig(
    val chainId: String,
    val rpcUrl: String,
    val explorerUrl: String,
    val explorerApiUrl: String = ""
)

/**
 * Central API configuration — reads keys from build config / environment.
 * Placeholder values should be replaced via local.properties.
 */
object ApiConfig {
    // These will be injected at build time from local.properties
    var alchemyApiKey: String = ""
    var infuraApiKey: String = ""
    var blockcypherToken: String = ""

    fun ethereumRpc(): String =
        "https://eth-mainnet.g.alchemy.com/v2/$alchemyApiKey"

    fun ethereumSepoliaRpc(): String =
        "https://eth-sepolia.g.alchemy.com/v2/$alchemyApiKey"

    fun polygonRpc(): String =
        "https://polygon-mainnet.g.alchemy.com/v2/$alchemyApiKey"

    fun bnbChainRpc(): String =
        "https://bnb-mainnet.g.alchemy.com/v2/$alchemyApiKey"

    fun bitcoinApiBase(): String =
        "https://api.blockcypher.com/v1/btc/main"

    fun bitcoinTestnetApiBase(): String =
        "https://api.blockcypher.com/v1/btc/test3"

    fun solanaRpc(): String =
        "https://api.mainnet-beta.solana.com"

    fun solanaDevnetRpc(): String =
        "https://api.devnet.solana.com"

    fun coinGeckoApiBase(): String =
        "https://api.coingecko.com/api/v3"

    fun getRpcConfig(chain: Chain): RpcConfig = when (chain) {
        Chain.ETHEREUM -> RpcConfig(
            chainId = "1",
            rpcUrl = ethereumRpc(),
            explorerUrl = "https://etherscan.io",
            explorerApiUrl = "https://api.etherscan.io"
        )
        Chain.ETHEREUM_SEPOLIA -> RpcConfig(
            chainId = "11155111",
            rpcUrl = ethereumSepoliaRpc(),
            explorerUrl = "https://sepolia.etherscan.io"
        )
        Chain.POLYGON -> RpcConfig(
            chainId = "137",
            rpcUrl = polygonRpc(),
            explorerUrl = "https://polygonscan.com"
        )
        Chain.BNB_CHAIN -> RpcConfig(
            chainId = "56",
            rpcUrl = bnbChainRpc(),
            explorerUrl = "https://bscscan.com"
        )
        Chain.BITCOIN -> RpcConfig(
            chainId = "bitcoin-mainnet",
            rpcUrl = bitcoinApiBase(),
            explorerUrl = "https://www.blockchain.com/btc"
        )
        Chain.BITCOIN_TESTNET -> RpcConfig(
            chainId = "bitcoin-testnet",
            rpcUrl = bitcoinTestnetApiBase(),
            explorerUrl = "https://www.blockchain.com/btc-testnet"
        )
        Chain.SOLANA -> RpcConfig(
            chainId = "solana-mainnet",
            rpcUrl = solanaRpc(),
            explorerUrl = "https://explorer.solana.com"
        )
        Chain.SOLANA_DEVNET -> RpcConfig(
            chainId = "solana-devnet",
            rpcUrl = solanaDevnetRpc(),
            explorerUrl = "https://explorer.solana.com?cluster=devnet"
        )
    }
}
