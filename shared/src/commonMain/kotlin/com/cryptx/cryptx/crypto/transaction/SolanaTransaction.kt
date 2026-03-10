package com.cryptx.cryptx.crypto.transaction

import com.cryptx.cryptx.crypto.ec.Ed25519

/**
 * Solana transaction builder.
 * Constructs and signs SOL transfer transactions using Ed25519.
 */
object SolanaTransactionBuilder {

    /**
     * Build a signed SOL transfer transaction.
     *
     * @param fromPubKey 32-byte Ed25519 public key of sender.
     * @param toPubKey 32-byte Ed25519 public key of recipient.
     * @param lamports Amount to transfer in lamports.
     * @param recentBlockhash Recent blockhash (base58 encoded).
     * @param privateKey 32-byte Ed25519 seed (private key).
     * @return Serialized signed transaction bytes.
     */
    fun buildTransfer(
        fromPubKey: ByteArray,
        toPubKey: ByteArray,
        lamports: Long,
        recentBlockhash: String,
        privateKey: ByteArray
    ): ByteArray {
        // System Program Transfer instruction
        val systemProgram = ByteArray(32) // 11111111111111111111111111111111

        // Build the message
        val message = buildTransferMessage(
            fromPubKey = fromPubKey,
            toPubKey = toPubKey,
            lamports = lamports,
            recentBlockhash = decodeBase58(recentBlockhash),
            systemProgram = systemProgram
        )

        // Sign the message with Ed25519 (RFC 8032)
        // privateKey is 32-byte seed for Ed25519
        val seed = if (privateKey.size == 64) privateKey.copyOfRange(0, 32) else privateKey
        val signature = Ed25519.sign(message, seed)

        // Assemble full transaction: compact array of signatures + message
        return assembleTransaction(listOf(signature), message)
    }

    /**
     * Build a Solana transfer message (v0 legacy format).
     */
    private fun buildTransferMessage(
        fromPubKey: ByteArray,
        toPubKey: ByteArray,
        lamports: Long,
        recentBlockhash: ByteArray,
        systemProgram: ByteArray
    ): ByteArray {
        val message = mutableListOf<Byte>()

        // Header: num_required_signatures, num_readonly_signed, num_readonly_unsigned
        message.add(1) // 1 signer (from)
        message.add(0) // 0 readonly signed accounts
        message.add(1) // 1 readonly unsigned (system program)

        // Account addresses (compact array: count + addresses)
        message.add(3) // 3 accounts: from, to, system_program
        message.addAll(fromPubKey.toList())
        message.addAll(toPubKey.toList())
        message.addAll(systemProgram.toList())

        // Recent blockhash (32 bytes)
        message.addAll(recentBlockhash.toList())

        // Instructions (compact array: count = 1)
        message.add(1) // 1 instruction

        // Instruction: System.Transfer
        message.add(2) // program ID index (system program is at index 2)
        message.add(2) // number of account indices
        message.add(0) // from account index
        message.add(1) // to account index
        // Data: transfer instruction (4-byte LE instruction index + 8-byte LE lamports)
        val instructionData = ByteArray(12)
        instructionData[0] = 2 // Transfer instruction index
        // lamports as 8-byte LE starting at offset 4
        for (i in 0 until 8) {
            instructionData[4 + i] = ((lamports shr (i * 8)) and 0xFF).toByte()
        }
        message.add(instructionData.size.toByte()) // data length
        message.addAll(instructionData.toList())

        return message.toByteArray()
    }

    /**
     * Assemble a full transaction: signatures + message.
     */
    private fun assembleTransaction(signatures: List<ByteArray>, message: ByteArray): ByteArray {
        val tx = mutableListOf<Byte>()

        // Compact array of signatures
        tx.add(signatures.size.toByte())
        for (sig in signatures) {
            tx.addAll(sig.toList())
        }

        // Message
        tx.addAll(message.toList())

        return tx.toByteArray()
    }

    /**
     * Base58 decode (Solana uses standard Bitcoin Base58).
     */
    private fun decodeBase58(input: String): ByteArray {
        val alphabet = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
        var result = mutableListOf(0)

        for (char in input) {
            val carry = alphabet.indexOf(char)
            if (carry < 0) throw IllegalArgumentException("Invalid Base58 character: $char")

            for (i in result.indices) {
                val value = result[i] * 58 + carry
                result[i] = value % 256
                if (i + 1 < result.size) {
                    result[i + 1] += value / 256
                } else if (value >= 256) {
                    result.add(value / 256)
                }
            }
        }

        // Count leading '1's
        val leadingZeros = input.takeWhile { it == '1' }.length
        val decoded = ByteArray(leadingZeros) + result.reversed().map { it.toByte() }.toByteArray()
        return decoded
    }
}
