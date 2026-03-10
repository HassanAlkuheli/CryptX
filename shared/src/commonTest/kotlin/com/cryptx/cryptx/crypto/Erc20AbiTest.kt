package com.cryptx.cryptx.crypto

import com.cryptx.cryptx.crypto.abi.Erc20Abi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Unit tests for ERC-20 ABI encoding.
 * Verifies calldata encoding against known test vectors from the Ethereum ABI spec.
 */
class Erc20AbiTest {

    // ── encodeTransfer ──────────────────────────────────────────────

    @Test
    fun encodeTransfer_producesCorrectCalldata() {
        // transfer(0xRecipient, 1000000) — e.g., 1 USDC (6 decimals)
        val recipient = "0xdead000000000000000000000000000000000001"
        val amount = byteArrayOf(0x0F, 0x42, 0x40) // 1,000,000 = 0x0F4240

        val calldata = Erc20Abi.encodeTransfer(recipient, amount)
        val hex = calldata.toHexString()

        // 4-byte selector: a9059cbb
        assertTrue(hex.startsWith("a9059cbb"), "Selector should be a9059cbb, got: ${hex.take(8)}")
        // Total length: 4 + 32 + 32 = 68 bytes
        assertEquals(68, calldata.size, "Calldata should be 68 bytes")

        // Verify address is right-aligned in 32 bytes (left-padded with zeros)
        val addressSlot = hex.substring(8, 72)
        assertTrue(addressSlot.startsWith("000000000000000000000000"), "Address should be left-padded")
        assertTrue(addressSlot.endsWith("dead000000000000000000000000000000000001"))

        // Verify amount is right-aligned in 32 bytes
        val amountSlot = hex.substring(72, 136)
        assertTrue(amountSlot.endsWith("0f4240"), "Amount encoding incorrect")
        assertTrue(amountSlot.startsWith("0000000000000000000000000000000000000000000000000000000000"), "Amount should be left-padded")
    }

    @Test
    fun encodeTransfer_zeroAmount() {
        val recipient = "0x1234567890abcdef1234567890abcdef12345678"
        val amount = byteArrayOf(0)

        val calldata = Erc20Abi.encodeTransfer(recipient, amount)
        assertEquals(68, calldata.size)

        val hex = calldata.toHexString()
        val amountSlot = hex.substring(72, 136)
        // Amount of 0 should be all zeros
        assertEquals("0".repeat(64), amountSlot)
    }

    // ── encodeBalanceOf ─────────────────────────────────────────────

    @Test
    fun encodeBalanceOf_producesCorrectCalldata() {
        val owner = "0xdead000000000000000000000000000000000001"
        val calldata = Erc20Abi.encodeBalanceOf(owner)
        val hex = calldata.toHexString()

        // 4-byte selector: 70a08231
        assertTrue(hex.startsWith("70a08231"), "Selector should be 70a08231")
        // Total: 4 + 32 = 36 bytes
        assertEquals(36, calldata.size)

        // Address in slot
        val addressSlot = hex.substring(8, 72)
        assertTrue(addressSlot.endsWith("dead000000000000000000000000000000000001"))
    }

    @Test
    fun encodeBalanceOf_matchesInlineImplementation() {
        // Verify our ABI encoder produces the same output as the inline code in EvmJsonRpcClient
        val address = "0xd8da6bf26964af9d7eed9e03e53415d37aa96045" // vitalik.eth
        val calldata = Erc20Abi.encodeBalanceOf(address)
        val hex = calldata.toHexString()

        // EvmJsonRpcClient inline: "0x70a08231" + address.removePrefix("0x").padStart(64, '0')
        val expected = "70a08231" + address.removePrefix("0x").lowercase().padStart(64, '0')
        assertEquals(expected, hex)
    }

    // ── encodeApprove ───────────────────────────────────────────────

    @Test
    fun encodeApprove_producesCorrectCalldata() {
        val spender = "0xdead000000000000000000000000000000000002"
        val amount = byteArrayOf(0x01, 0x00) // 256

        val calldata = Erc20Abi.encodeApprove(spender, amount)
        val hex = calldata.toHexString()

        // 4-byte selector: 095ea7b3
        assertTrue(hex.startsWith("095ea7b3"), "Selector should be 095ea7b3")
        assertEquals(68, calldata.size)
    }

    // ── encodeAllowance ─────────────────────────────────────────────

    @Test
    fun encodeAllowance_producesCorrectCalldata() {
        val owner = "0xaaaa000000000000000000000000000000000001"
        val spender = "0xbbbb000000000000000000000000000000000002"

        val calldata = Erc20Abi.encodeAllowance(owner, spender)
        val hex = calldata.toHexString()

        // 4-byte selector: dd62ed3e
        assertTrue(hex.startsWith("dd62ed3e"), "Selector should be dd62ed3e")
        // 4 + 32 + 32 = 68
        assertEquals(68, calldata.size)
    }

    // ── toRawAmount ─────────────────────────────────────────────────

    @Test
    fun toRawAmount_usdcSixDecimals() {
        // 1.5 USDC = 1,500,000 (6 decimals)
        val raw = Erc20Abi.toRawAmount("1.5", 6)
        val value = raw.toLong()
        assertEquals(1_500_000L, value)
    }

    @Test
    fun toRawAmount_wholeNumber() {
        // 100 USDT = 100,000,000 (6 decimals)
        val raw = Erc20Abi.toRawAmount("100", 6)
        val value = raw.toLong()
        assertEquals(100_000_000L, value)
    }

    @Test
    fun toRawAmount_ethEighteenDecimals() {
        // 1 DAI (18 decimals) = 1000000000000000000
        val raw = Erc20Abi.toRawAmount("1", 18)
        // Verify it's non-empty and starts with 0x0de0b6b3a7640000 value
        assertTrue(raw.isNotEmpty())
        // 10^18 in hex = 0de0b6b3a7640000
        val hex = raw.toHexString()
        assertEquals("0de0b6b3a7640000", hex)
    }

    @Test
    fun toRawAmount_zero() {
        val raw = Erc20Abi.toRawAmount("0", 6)
        val value = raw.toLong()
        assertEquals(0L, value)
    }

    @Test
    fun toRawAmount_smallFraction() {
        // 0.01 USDC = 10,000 units
        val raw = Erc20Abi.toRawAmount("0.01", 6)
        val value = raw.toLong()
        assertEquals(10_000L, value)
    }

    // ── Helpers ─────────────────────────────────────────────────────

    @Test
    fun padLeft32_padsCorrectly() {
        val input = byteArrayOf(0x01, 0x02, 0x03)
        val padded = Erc20Abi.padLeft32(input)
        assertEquals(32, padded.size)
        assertEquals(0x01.toByte(), padded[29])
        assertEquals(0x02.toByte(), padded[30])
        assertEquals(0x03.toByte(), padded[31])
        // Leading bytes should be zero
        for (i in 0 until 29) {
            assertEquals(0.toByte(), padded[i], "Byte at index $i should be 0")
        }
    }

    @Test
    fun hexToBytes_convertsCorrectly() {
        val bytes = Erc20Abi.hexToBytes("a9059cbb")
        assertEquals(4, bytes.size)
        assertEquals(0xa9.toByte(), bytes[0])
        assertEquals(0x05.toByte(), bytes[1])
        assertEquals(0x9c.toByte(), bytes[2])
        assertEquals(0xbb.toByte(), bytes[3])
    }

    // ── Test utilities ──────────────────────────────────────────────

    private fun ByteArray.toHexString(): String =
        joinToString("") { b ->
            val i = b.toInt() and 0xFF
            val hex = "0123456789abcdef"
            "${hex[i shr 4]}${hex[i and 0x0F]}"
        }

    private fun ByteArray.toLong(): Long {
        var result = 0L
        for (b in this) {
            result = (result shl 8) or (b.toLong() and 0xFF)
        }
        return result
    }
}
