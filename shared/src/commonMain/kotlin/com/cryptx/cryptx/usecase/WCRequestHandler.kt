package com.cryptx.cryptx.usecase

import com.cryptx.cryptx.core.util.hexToByteArray
import com.cryptx.cryptx.core.util.toHexString
import com.cryptx.cryptx.core.util.toHexStringWithPrefix
import com.cryptx.cryptx.crypto.transaction.EvmTransactionSigner
import com.cryptx.cryptx.crypto.hd.keccak256
import com.cryptx.cryptx.domain.model.UnlockedWallet
import com.cryptx.cryptx.domain.walletconnect.WCRequest

/**
 * Handles WalletConnect signing requests using the shared crypto layer.
 * Runs in the shared module to access internal signing primitives.
 */
object WCRequestHandler {

    /**
     * Sign an Ethereum personal_sign message.
     * Returns the 65-byte signature as "0x"-prefixed hex.
     */
    fun personalSign(message: String, privateKey: ByteArray): String {
        // Decode the message bytes — could be hex-encoded or UTF-8
        val messageBytes = if (message.startsWith("0x") || message.startsWith("0X")) {
            message.hexToByteArray()
        } else {
            message.encodeToByteArray()
        }

        // EIP-191: "\x19Ethereum Signed Message:\n" + length + message
        val prefix = "\u0019Ethereum Signed Message:\n${messageBytes.size}".encodeToByteArray()
        val prefixedMessage = prefix + messageBytes
        val hash = keccak256(prefixedMessage)

        val (r, s, recoveryId) = EvmTransactionSigner.ecdsaSign(hash, privateKey)
        val v = (recoveryId + 27).toByte()

        // 32 bytes r + 32 bytes s + 1 byte v = 65 bytes
        val signature = r + s + byteArrayOf(v)
        return signature.toHexStringWithPrefix()
    }

    /**
     * Find the private key for the given address from an unlocked wallet.
     */
    fun findPrivateKey(wallet: UnlockedWallet, address: String): ByteArray? {
        return wallet.accounts.find { account ->
            account.address.equals(address, ignoreCase = true)
        }?.privateKey
    }
}
