package com.cryptx.cryptx.usecase

import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.core.util.DomainResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/**
 * Tests for GenerateReceiveAddressUseCase.
 * Verifies address retrieval and QR URI generation for all chain types.
 */
class GenerateReceiveAddressUseCaseTest {

    private val fakeRepo = FakeWalletCoreRepository()
    private val useCase = GenerateReceiveAddressUseCase(fakeRepo)

    // ── Success cases ───────────────────────────────────────────────

    @Test
    fun execute_returns_ethereum_address_with_correct_qr_uri() = runTest {
        val result = useCase.execute(Chain.ETHEREUM)
        assertTrue(result.isSuccess)
        val info = (result as DomainResult.Success).data
        assertEquals(Chain.ETHEREUM, info.chain)
        assertEquals("0x1234567890abcdef1234567890abcdef12345678", info.address)
        assertEquals("ethereum:0x1234567890abcdef1234567890abcdef12345678", info.qrContent)
        assertEquals("m/44'/60'/0'/0/0", info.derivationPath)
    }

    @Test
    fun execute_returns_bitcoin_address_with_bip21_uri() = runTest {
        val result = useCase.execute(Chain.BITCOIN)
        assertTrue(result.isSuccess)
        val info = (result as DomainResult.Success).data
        assertEquals(Chain.BITCOIN, info.chain)
        assertEquals("1A1zP1eP5QGefi2DMPTfTL5SLmv7DivfNa", info.address)
        assertTrue(info.qrContent.startsWith("bitcoin:"))
    }

    @Test
    fun execute_returns_solana_address_with_solana_uri() = runTest {
        val result = useCase.execute(Chain.SOLANA)
        assertTrue(result.isSuccess)
        val info = (result as DomainResult.Success).data
        assertEquals(Chain.SOLANA, info.chain)
        assertTrue(info.qrContent.startsWith("solana:"))
    }

    @Test
    fun executeAll_returns_all_chain_addresses() = runTest {
        val result = useCase.executeAll()
        assertTrue(result.isSuccess)
        val addresses = (result as DomainResult.Success).data
        assertEquals(3, addresses.size)
        assertTrue(addresses.any { it.chain == Chain.ETHEREUM })
        assertTrue(addresses.any { it.chain == Chain.BITCOIN })
        assertTrue(addresses.any { it.chain == Chain.SOLANA })
    }

    // ── Error cases ─────────────────────────────────────────────────

    @Test
    fun execute_returns_error_when_no_active_wallet() = runTest {
        fakeRepo.shouldReturnNoWallet = true
        val result = useCase.execute(Chain.ETHEREUM)
        assertTrue(result.isError)
        assertEquals("No active wallet", (result as DomainResult.Error).message)
    }

    @Test
    fun execute_returns_error_for_unsupported_chain_in_wallet() = runTest {
        // Polygon is not in the fake wallet's accounts
        val result = useCase.execute(Chain.POLYGON)
        assertTrue(result.isError)
        assertTrue((result as DomainResult.Error).message.contains("No account"))
    }

    // ── QR URI format tests ─────────────────────────────────────────

    @Test
    fun buildQrUri_ethereum_sepolia() {
        val uri = GenerateReceiveAddressUseCase.buildQrUri(Chain.ETHEREUM_SEPOLIA, "0xabc")
        assertEquals("ethereum:0xabc", uri)
    }

    @Test
    fun buildQrUri_polygon_includes_chain_id() {
        val uri = GenerateReceiveAddressUseCase.buildQrUri(Chain.POLYGON, "0xabc")
        assertEquals("ethereum:0xabc@137", uri)
    }

    @Test
    fun buildQrUri_bnb_includes_chain_id() {
        val uri = GenerateReceiveAddressUseCase.buildQrUri(Chain.BNB_CHAIN, "0xabc")
        assertEquals("ethereum:0xabc@56", uri)
    }

    @Test
    fun buildQrUri_solana_devnet() {
        val uri = GenerateReceiveAddressUseCase.buildQrUri(Chain.SOLANA_DEVNET, "SolAddr123")
        assertEquals("solana:SolAddr123", uri)
    }
}
