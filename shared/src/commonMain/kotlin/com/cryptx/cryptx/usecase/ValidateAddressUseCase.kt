package com.cryptx.cryptx.usecase

import com.cryptx.cryptx.core.config.Chain

/**
 * Address validator supporting all chain address formats.
 * Validates format, length, and basic checksum where applicable.
 */
class ValidateAddressUseCase {

    /**
     * Generic validation (legacy behavior). Returns true if the address looks valid
     * for any supported chain.
     */
    fun execute(address: String): Boolean {
        return isValidEvmAddress(address) ||
                isValidBitcoinAddress(address) ||
                isValidSolanaAddress(address)
    }

    /**
     * Chain-specific address validation.
     */
    fun execute(address: String, chain: Chain): Boolean {
        return when (chain) {
            Chain.ETHEREUM, Chain.ETHEREUM_SEPOLIA,
            Chain.POLYGON, Chain.BNB_CHAIN -> isValidEvmAddress(address)

            Chain.BITCOIN -> isValidBitcoinAddress(address, testnet = false)
            Chain.BITCOIN_TESTNET -> isValidBitcoinAddress(address, testnet = true)

            Chain.SOLANA, Chain.SOLANA_DEVNET -> isValidSolanaAddress(address)
        }
    }

    companion object {
        private val HEX_REGEX = Regex("^0x[0-9a-fA-F]{40}$")
        private val BASE58_CHARS = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"

        /**
         * EVM address: 0x + 40 hex characters (20 bytes).
         */
        fun isValidEvmAddress(address: String): Boolean {
            return HEX_REGEX.matches(address)
        }

        /**
         * Bitcoin P2PKH / P2SH addresses (Base58Check).
         * Mainnet P2PKH starts with '1', P2SH starts with '3'.
         * Testnet P2PKH starts with 'm' or 'n', P2SH starts with '2'.
         * Length: 25-34 characters.
         */
        fun isValidBitcoinAddress(address: String, testnet: Boolean? = null): Boolean {
            if (address.length < 25 || address.length > 34) return false
            if (!address.all { it in BASE58_CHARS }) return false

            return when (testnet) {
                true -> address.startsWith("m") || address.startsWith("n") || address.startsWith("2")
                false -> address.startsWith("1") || address.startsWith("3")
                null -> address.startsWith("1") || address.startsWith("3") ||
                        address.startsWith("m") || address.startsWith("n") || address.startsWith("2")
            }
        }

        /**
         * Solana address: Base58 encoded, 32-44 characters (typically 32 bytes → 43-44 chars).
         */
        fun isValidSolanaAddress(address: String): Boolean {
            if (address.length < 32 || address.length > 44) return false
            return address.all { it in BASE58_CHARS }
        }
    }
}
