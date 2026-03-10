package com.cryptx.cryptx.usecase

import com.cryptx.cryptx.core.config.Chain
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ValidateAddressUseCaseTest {

    private val useCase = ValidateAddressUseCase()

    // ── EVM addresses ───────────────────────────────────────────────

    @Test
    fun evm_valid_address() {
        assertTrue(useCase.execute("0x1234567890abcdef1234567890abcdef12345678", Chain.ETHEREUM))
        assertTrue(useCase.execute("0xABCDEF1234567890ABCDEF1234567890ABCDEF12", Chain.POLYGON))
    }

    @Test
    fun evm_invalid_wrong_prefix() {
        assertFalse(useCase.execute("1234567890abcdef1234567890abcdef12345678", Chain.ETHEREUM))
    }

    @Test
    fun evm_invalid_wrong_length() {
        assertFalse(useCase.execute("0x12345678", Chain.ETHEREUM))
    }

    @Test
    fun evm_invalid_non_hex_chars() {
        assertFalse(useCase.execute("0xGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGG", Chain.ETHEREUM))
    }

    // ── Bitcoin addresses ───────────────────────────────────────────

    @Test
    fun bitcoin_valid_mainnet_p2pkh() {
        // Typical P2PKH mainnet address (starts with '1')
        assertTrue(useCase.execute("1A1zP1eP5QGefi2DMPTfTL5SLmv7DivfNa", Chain.BITCOIN))
    }

    @Test
    fun bitcoin_valid_mainnet_p2sh() {
        // P2SH address (starts with '3')
        assertTrue(useCase.execute("3J98t1WpEZ73CNmQviecrnyiWrnqRhWNLy", Chain.BITCOIN))
    }

    @Test
    fun bitcoin_valid_testnet() {
        assertTrue(useCase.execute("mipcBbFg9gMiCh81Kj8tqqdgoZub1ZJRfn", Chain.BITCOIN_TESTNET))
        assertTrue(useCase.execute("n1RACD3K1fLgJ1m2irmSKPGF1Xmb1Qp64V", Chain.BITCOIN_TESTNET))
    }

    @Test
    fun bitcoin_invalid_too_short() {
        assertFalse(useCase.execute("1A1zP1", Chain.BITCOIN))
    }

    @Test
    fun bitcoin_mainnet_rejected_for_testnet() {
        assertFalse(useCase.execute("1A1zP1eP5QGefi2DMPTfTL5SLmv7DivfNa", Chain.BITCOIN_TESTNET))
    }

    // ── Solana addresses ────────────────────────────────────────────

    @Test
    fun solana_valid_address() {
        // 44-char Solana address
        assertTrue(useCase.execute("9WzDXwBbmkg8ZTbNMqUxvQRAyrZzDsGYdLVL9zYtAWWM", Chain.SOLANA))
    }

    @Test
    fun solana_invalid_too_short() {
        assertFalse(useCase.execute("9WzDXwBb", Chain.SOLANA))
    }

    @Test
    fun solana_invalid_contains_invalid_chars() {
        // 'O' and 'I' and 'l' and '0' are not in Base58
        assertFalse(useCase.execute("0WzDXwBbmkg8ZTbNMqUxvQRAyrZzDsGYdLVL9zYtAWWM", Chain.SOLANA))
    }

    // ── Generic validation ──────────────────────────────────────────

    @Test
    fun generic_accepts_any_valid_chain_address() {
        assertTrue(useCase.execute("0x1234567890abcdef1234567890abcdef12345678"))
        assertTrue(useCase.execute("1A1zP1eP5QGefi2DMPTfTL5SLmv7DivfNa"))
        assertTrue(useCase.execute("9WzDXwBbmkg8ZTbNMqUxvQRAyrZzDsGYdLVL9zYtAWWM"))
    }

    @Test
    fun generic_rejects_empty_address() {
        assertFalse(useCase.execute(""))
    }
}