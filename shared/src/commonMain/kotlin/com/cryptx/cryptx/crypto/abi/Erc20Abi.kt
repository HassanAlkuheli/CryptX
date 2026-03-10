package com.cryptx.cryptx.crypto.abi

/**
 * Pure-Kotlin ABI encoder for ERC-20 token interactions.
 * Encodes function calls according to the Ethereum ABI specification:
 *   4-byte function selector + 32-byte padded parameters.
 *
 * No external ABI library required — demonstrates understanding of
 * Ethereum's Contract ABI encoding.
 */
object Erc20Abi {

    // ── Function selectors (first 4 bytes of keccak256 of signature) ──

    /** transfer(address,uint256) → 0xa9059cbb */
    private val TRANSFER_SELECTOR = byteArrayOf(0xa9.toByte(), 0x05.toByte(), 0x9c.toByte(), 0xbb.toByte())

    /** balanceOf(address) → 0x70a08231 */
    private val BALANCE_OF_SELECTOR = byteArrayOf(0x70.toByte(), 0xa0.toByte(), 0x82.toByte(), 0x31.toByte())

    /** approve(address,uint256) → 0x095ea7b3 */
    private val APPROVE_SELECTOR = byteArrayOf(0x09.toByte(), 0x5e.toByte(), 0xa7.toByte(), 0xb3.toByte())

    /** allowance(address,address) → 0xdd62ed3e */
    private val ALLOWANCE_SELECTOR = byteArrayOf(0xdd.toByte(), 0x62.toByte(), 0xed.toByte(), 0x3e.toByte())

    // ── Public API ──────────────────────────────────────────────────

    /**
     * Encode `transfer(address to, uint256 amount)` calldata.
     *
     * @param recipientAddress 0x-prefixed hex address (20 bytes).
     * @param amountRaw Amount in the token's smallest unit as a byte array (big-endian uint256).
     * @return 4 + 32 + 32 = 68 bytes of calldata.
     */
    fun encodeTransfer(recipientAddress: String, amountRaw: ByteArray): ByteArray {
        return TRANSFER_SELECTOR + encodeAddress(recipientAddress) + encodeUint256(amountRaw)
    }

    /**
     * Encode `balanceOf(address owner)` calldata.
     *
     * @param ownerAddress 0x-prefixed hex address.
     * @return 4 + 32 = 36 bytes of calldata.
     */
    fun encodeBalanceOf(ownerAddress: String): ByteArray {
        return BALANCE_OF_SELECTOR + encodeAddress(ownerAddress)
    }

    /**
     * Encode `approve(address spender, uint256 amount)` calldata.
     *
     * @param spenderAddress 0x-prefixed hex address.
     * @param amountRaw Amount as byte array (big-endian uint256).
     * @return 4 + 32 + 32 = 68 bytes of calldata.
     */
    fun encodeApprove(spenderAddress: String, amountRaw: ByteArray): ByteArray {
        return APPROVE_SELECTOR + encodeAddress(spenderAddress) + encodeUint256(amountRaw)
    }

    /**
     * Encode `allowance(address owner, address spender)` calldata.
     *
     * @param ownerAddress 0x-prefixed hex address.
     * @param spenderAddress 0x-prefixed hex address.
     * @return 4 + 32 + 32 = 68 bytes of calldata.
     */
    fun encodeAllowance(ownerAddress: String, spenderAddress: String): ByteArray {
        return ALLOWANCE_SELECTOR + encodeAddress(ownerAddress) + encodeAddress(spenderAddress)
    }

    // ── Amount conversion ───────────────────────────────────────────

    /**
     * Convert a human-readable decimal amount (e.g. "1.5") to raw token units
     * as a byte array, given the token's decimals.
     *
     * Example: toRawAmount("1.5", 6) for USDC → 1500000 as big-endian bytes.
     */
    fun toRawAmount(humanAmount: String, decimals: Int): ByteArray {
        val parts = humanAmount.split(".")
        val wholePart = parts[0].ifEmpty { "0" }
        val fracPart = if (parts.size > 1) parts[1] else ""

        // Pad or truncate fraction to exactly `decimals` digits
        val adjustedFrac = fracPart.padEnd(decimals, '0').take(decimals)
        val rawStr = "$wholePart$adjustedFrac".trimStart('0').ifEmpty { "0" }

        return decimalStringToBytes(rawStr)
    }

    // ── ABI encoding primitives ─────────────────────────────────────

    /**
     * ABI-encode an Ethereum address as a 32-byte left-padded value.
     * Input: "0x" + 40 hex chars → 20 bytes → left-pad to 32 bytes.
     */
    internal fun encodeAddress(address: String): ByteArray {
        val bytes = hexToBytes(address.removePrefix("0x").lowercase())
        return padLeft32(bytes)
    }

    /**
     * ABI-encode a uint256 value from its big-endian byte representation.
     * Left-pads to 32 bytes.
     */
    internal fun encodeUint256(value: ByteArray): ByteArray {
        // Strip leading zeros for compactness, then pad
        val stripped = value.dropWhile { it == 0.toByte() }.toByteArray()
        require(stripped.size <= 32) { "uint256 overflow: value exceeds 32 bytes" }
        return padLeft32(stripped)
    }

    /**
     * Left-pad a byte array to exactly 32 bytes with zeros.
     */
    internal fun padLeft32(data: ByteArray): ByteArray {
        require(data.size <= 32) { "Data exceeds 32 bytes: ${data.size}" }
        if (data.size == 32) return data
        val result = ByteArray(32)
        data.copyInto(result, destinationOffset = 32 - data.size)
        return result
    }

    /**
     * Convert a hex string (without 0x prefix) to a byte array.
     */
    internal fun hexToBytes(hex: String): ByteArray {
        val clean = if (hex.length % 2 != 0) "0$hex" else hex
        return clean.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    }

    /**
     * Convert a decimal string (e.g. "1500000") to a minimal big-endian byte array.
     */
    private fun decimalStringToBytes(decimal: String): ByteArray {
        if (decimal == "0") return byteArrayOf(0)
        // Simple base-256 conversion from decimal string
        var digits = decimal.toCharArray().map { it - '0' }
        val result = mutableListOf<Byte>()
        while (digits.isNotEmpty() && !(digits.size == 1 && digits[0] == 0)) {
            var remainder = 0
            val quotient = mutableListOf<Int>()
            for (d in digits) {
                val current = remainder * 10 + d
                quotient.add(current / 256)
                remainder = current % 256
            }
            result.add(0, remainder.toByte())
            digits = quotient.dropWhile { it == 0 }
        }
        return result.toByteArray()
    }
}
