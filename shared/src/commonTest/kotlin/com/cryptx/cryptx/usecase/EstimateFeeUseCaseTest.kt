package com.cryptx.cryptx.usecase

import com.cryptx.cryptx.core.config.Chain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Tests for EstimateFeeUseCase.
 * Tests the default/static fee estimates for all chain types.
 * (Network-dependent estimateFee() is tested in integration tests.)
 */
class EstimateFeeUseCaseTest {

    private val useCase = EstimateFeeUseCase()

    // ── Default fee estimates ───────────────────────────────────────

    @Test
    fun getDefaultFee_ethereum_returns_evm_defaults() {
        val fee = useCase.getDefaultFee(Chain.ETHEREUM)
        assertEquals(Chain.ETHEREUM, fee.chain)
        assertEquals("ETH", fee.feeUnit)
        assertEquals(21000L, fee.gasLimit)
        assertNotNull(fee.gasPrice)
        assertTrue(fee.estimatedFee.isNotEmpty())
    }

    @Test
    fun getDefaultFee_sepolia_returns_evm_defaults() {
        val fee = useCase.getDefaultFee(Chain.ETHEREUM_SEPOLIA)
        assertEquals(Chain.ETHEREUM_SEPOLIA, fee.chain)
        assertEquals("sETH", fee.feeUnit)
        assertEquals(21000L, fee.gasLimit)
    }

    @Test
    fun getDefaultFee_polygon_returns_evm_defaults() {
        val fee = useCase.getDefaultFee(Chain.POLYGON)
        assertEquals("MATIC", fee.feeUnit)
        assertEquals(21000L, fee.gasLimit)
    }

    @Test
    fun getDefaultFee_bnb_returns_evm_defaults() {
        val fee = useCase.getDefaultFee(Chain.BNB_CHAIN)
        assertEquals("BNB", fee.feeUnit)
    }

    @Test
    fun getDefaultFee_bitcoin_returns_btc_estimate() {
        val fee = useCase.getDefaultFee(Chain.BITCOIN)
        assertEquals(Chain.BITCOIN, fee.chain)
        assertEquals("BTC", fee.feeUnit)
        assertEquals("0.0001", fee.estimatedFee)
    }

    @Test
    fun getDefaultFee_bitcoin_testnet() {
        val fee = useCase.getDefaultFee(Chain.BITCOIN_TESTNET)
        assertEquals("BTC", fee.feeUnit)
    }

    @Test
    fun getDefaultFee_solana_returns_sol_estimate() {
        val fee = useCase.getDefaultFee(Chain.SOLANA)
        assertEquals(Chain.SOLANA, fee.chain)
        assertEquals("SOL", fee.feeUnit)
        assertEquals("0.000005", fee.estimatedFee)
    }

    @Test
    fun getDefaultFee_solana_devnet() {
        val fee = useCase.getDefaultFee(Chain.SOLANA_DEVNET)
        assertEquals("SOL", fee.feeUnit)
    }

    // ── All chains produce valid estimates ───────────────────────────

    @Test
    fun getDefaultFee_all_chains_return_non_empty_fee() {
        for (chain in Chain.entries) {
            val fee = useCase.getDefaultFee(chain)
            assertEquals(chain, fee.chain, "Chain mismatch for ${chain.chainName}")
            assertTrue(fee.estimatedFee.isNotEmpty(), "Fee should not be empty for ${chain.chainName}")
            assertTrue(fee.feeUnit.isNotEmpty(), "Fee unit should not be empty for ${chain.chainName}")
        }
    }
}
