package com.cryptx.cryptx.data.blockchain

import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.data.network.BitcoinRestClient
import com.cryptx.cryptx.data.network.CoinGeckoClient
import com.cryptx.cryptx.data.network.EvmJsonRpcClient
import com.cryptx.cryptx.data.network.SolanaRpcClient
import com.cryptx.cryptx.domain.repository.BlockchainRepository
import com.cryptx.cryptx.domain.repository.PriceRepository

/**
 * Factory for obtaining the correct BlockchainRepository and PriceRepository
 * implementations for a given chain.
 *
 * Maintains singleton instances to reuse HTTP clients efficiently.
 */
object BlockchainRepositoryFactory {

    // Shared network client instances
    private val evmClient by lazy { EvmJsonRpcClient() }
    private val btcClient by lazy { BitcoinRestClient() }
    private val solClient by lazy { SolanaRpcClient() }
    private val geckoClient by lazy { CoinGeckoClient() }

    // Cached repository instances
    private val repositories = mutableMapOf<Chain, BlockchainRepository>()

    /**
     * Get the appropriate BlockchainRepository for the given chain.
     */
    fun getRepository(chain: Chain): BlockchainRepository {
        return repositories.getOrPut(chain) {
            when (chain) {
                Chain.ETHEREUM,
                Chain.ETHEREUM_SEPOLIA,
                Chain.POLYGON,
                Chain.BNB_CHAIN -> EvmBlockchainRepository(chain, evmClient)

                Chain.BITCOIN,
                Chain.BITCOIN_TESTNET -> BitcoinBlockchainRepository(chain, btcClient)

                Chain.SOLANA,
                Chain.SOLANA_DEVNET -> SolanaBlockchainRepository(chain, solClient)
            }
        }
    }

    /**
     * Get the PriceRepository (shared across all chains).
     */
    fun getPriceRepository(): PriceRepository {
        return CoinGeckoPriceRepository(geckoClient)
    }

    /**
     * Get all repositories for mainnet chains.
     */
    fun getMainnetRepositories(): Map<Chain, BlockchainRepository> {
        return Chain.mainnetChains().associateWith { getRepository(it) }
    }

    /**
     * Get all repositories for testnet chains.
     */
    fun getTestnetRepositories(): Map<Chain, BlockchainRepository> {
        return Chain.testnetChains().associateWith { getRepository(it) }
    }
}
