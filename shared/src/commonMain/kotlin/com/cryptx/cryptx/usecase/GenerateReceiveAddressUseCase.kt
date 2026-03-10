package com.cryptx.cryptx.usecase

import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.core.util.DomainResult
import com.cryptx.cryptx.domain.model.AccountInfo
import com.cryptx.cryptx.domain.repository.WalletCoreRepository

/**
 * Data class representing a receive address with metadata for display / QR generation.
 */
data class ReceiveAddressInfo(
    val chain: Chain,
    val address: String,
    val derivationPath: String,
    val qrContent: String // URI for QR code, e.g. "ethereum:0x..." or "bitcoin:1A..."
)

/**
 * Use case for generating a receive address for a given chain.
 *
 * Looks up the active wallet's account for the specified chain and returns the
 * deposit address along with chain-specific QR URI encoding.
 *
 * Step 4.1: Generate receive address + QR content.
 */
class GenerateReceiveAddressUseCase(
    private val walletCoreRepository: WalletCoreRepository
) {

    /**
     * Get the receive address for the currently active wallet on the given chain.
     *
     * @param chain The blockchain to receive on.
     * @return ReceiveAddressInfo with address and QR content, or an error.
     */
    suspend fun execute(chain: Chain): DomainResult<ReceiveAddressInfo> {
        return try {
            val walletInfo = walletCoreRepository.getActiveWallet()
                ?: return DomainResult.Error("No active wallet")

            val account = walletInfo.accounts.find { it.chain == chain }
                ?: return DomainResult.Error("No account for chain ${chain.chainName}")

            val receiveInfo = ReceiveAddressInfo(
                chain = chain,
                address = account.address,
                derivationPath = account.derivationPath,
                qrContent = buildQrUri(chain, account.address)
            )

            DomainResult.Success(receiveInfo)
        } catch (e: Exception) {
            DomainResult.Error(e.message ?: "Failed to generate receive address", e)
        }
    }

    /**
     * Get receive addresses for all chains in the active wallet.
     */
    suspend fun executeAll(): DomainResult<List<ReceiveAddressInfo>> {
        return try {
            val walletInfo = walletCoreRepository.getActiveWallet()
                ?: return DomainResult.Error("No active wallet")

            val addresses = walletInfo.accounts.map { account ->
                ReceiveAddressInfo(
                    chain = account.chain,
                    address = account.address,
                    derivationPath = account.derivationPath,
                    qrContent = buildQrUri(account.chain, account.address)
                )
            }

            DomainResult.Success(addresses)
        } catch (e: Exception) {
            DomainResult.Error(e.message ?: "Failed to generate receive addresses", e)
        }
    }

    companion object {
        /**
         * Build a chain-specific URI suitable for QR code encoding.
         *
         * Uses standard URI schemes:
         * - EVM chains: EIP-681 format `ethereum:<address>`
         * - Bitcoin: BIP-21 format `bitcoin:<address>`
         * - Solana: Solana Pay format `solana:<address>`
         */
        fun buildQrUri(chain: Chain, address: String): String {
            return when (chain) {
                Chain.ETHEREUM, Chain.ETHEREUM_SEPOLIA ->
                    "ethereum:$address"

                Chain.POLYGON ->
                    "ethereum:$address@137"

                Chain.BNB_CHAIN ->
                    "ethereum:$address@56"

                Chain.BITCOIN, Chain.BITCOIN_TESTNET ->
                    "bitcoin:$address"

                Chain.SOLANA, Chain.SOLANA_DEVNET ->
                    "solana:$address"
            }
        }
    }
}
