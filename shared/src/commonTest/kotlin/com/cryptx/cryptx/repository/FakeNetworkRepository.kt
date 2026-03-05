package com.cryptx.cryptx.repository

import com.cryptx.cryptx.domain.Network
import com.cryptx.cryptx.domain.NetworkConfig

/**
 * Fake NetworkRepository for unit testing.
 */
class FakeNetworkRepository : NetworkRepository {

    private var currentNetwork = Network.MAINNET
    var networkAvailable = true

    override suspend fun getCurrentNetwork(): Network = currentNetwork

    override suspend fun setCurrentNetwork(network: Network) {
        currentNetwork = network
    }

    override suspend fun getNetworkConfig(network: Network): NetworkConfig? = when (network) {
        Network.MAINNET -> NetworkConfig(name = "Fake Mainnet", rpcUrl = "https://fake-mainnet.example.com")
        Network.TESTNET -> NetworkConfig(name = "Fake Testnet", rpcUrl = "https://fake-testnet.example.com")
    }

    override suspend fun getAllNetworks(): List<Network> = Network.entries

    override suspend fun isNetworkAvailable(): Boolean = networkAvailable
}
