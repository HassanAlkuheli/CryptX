package com.cryptx.cryptx.crypto.transaction

import com.cryptx.cryptx.crypto.sha256

/**
 * Bitcoin transaction builder for P2PKH transactions.
 * Supports creating, signing, and serializing Bitcoin transactions.
 */
object BitcoinTransactionBuilder {

    /**
     * Build and sign a simple P2PKH transaction.
     *
     * @param utxos List of UTXOs to spend.
     * @param toAddress Recipient address (Base58Check P2PKH).
     * @param amountSatoshi Amount to send in satoshis.
     * @param feeSatoshi Fee in satoshis.
     * @param changeAddress Address for remaining change.
     * @param privateKey 32-byte private key for signing.
     * @return Signed transaction bytes.
     */
    fun buildP2PKH(
        utxos: List<UtxoInput>,
        toAddress: String,
        amountSatoshi: Long,
        feeSatoshi: Long,
        changeAddress: String,
        privateKey: ByteArray
    ): ByteArray {
        // Calculate total input value
        val totalInput = utxos.sumOf { it.value }
        val changeAmount = totalInput - amountSatoshi - feeSatoshi
        require(changeAmount >= 0) { "Insufficient funds: input=$totalInput, amount=$amountSatoshi, fee=$feeSatoshi" }

        // Build unsigned transaction
        val tx = RawTransaction(
            version = 1,
            inputs = utxos.map { utxo ->
                TxInput(
                    prevTxHash = hexToBytes(utxo.txHash).reversedArray(),
                    prevOutputIndex = utxo.outputIndex,
                    scriptSig = ByteArray(0), // will be filled after signing
                    sequence = 0xFFFFFFFF.toInt()
                )
            }.toList(),
            outputs = buildList {
                // Output to recipient
                add(TxOutput(amountSatoshi, createP2PKHScript(decodeBase58Check(toAddress))))
                // Change output (only if change > dust threshold)
                if (changeAmount > 546) {
                    add(TxOutput(changeAmount, createP2PKHScript(decodeBase58Check(changeAddress))))
                }
            },
            lockTime = 0
        )

        // Sign each input
        val ecPoint = com.cryptx.cryptx.crypto.ec.Secp256k1.publicKeyFromPrivate(privateKey)
        val publicKey = com.cryptx.cryptx.crypto.ec.Secp256k1.compressPublicKey(ecPoint)
        val pubKeyHash = hash160(publicKey)

        var signedInputs = tx.inputs
        for (i in tx.inputs.indices) {
            // Create the signing script (previous output's scriptPubKey)
            val sigScript = createP2PKHScript(pubKeyHash)

            // Hash the transaction for signing this input
            val txForSigning = tx.copy(
                inputs = signedInputs.mapIndexed { idx, input ->
                    if (idx == i) input.copy(scriptSig = sigScript) else input.copy(scriptSig = ByteArray(0))
                }
            )
            val serialized = serializeRawTx(txForSigning) + intToLittleEndian(1, 4) // SIGHASH_ALL
            val hash = sha256(sha256(serialized))

            // Sign
            val (r, s, _) = EvmTransactionSigner.ecdsaSign(hash, privateKey)
            val derSig = encodeDerSignature(r, s) + byteArrayOf(0x01) // SIGHASH_ALL

            // Build scriptSig: <sig> <pubKey>
            signedInputs = signedInputs.mapIndexed { idx, input ->
                if (idx == i) {
                    input.copy(
                        scriptSig = byteArrayOf(derSig.size.toByte()) + derSig +
                                byteArrayOf(publicKey.size.toByte()) + publicKey
                    )
                } else input
            }
        }

        return serializeRawTx(tx.copy(inputs = signedInputs))
    }

    // ── Serialization ───────────────────────────────────────────────

    private fun serializeRawTx(tx: RawTransaction): ByteArray {
        val result = mutableListOf<Byte>()

        // Version (4 bytes LE)
        result.addAll(intToLittleEndian(tx.version, 4).toList())

        // Input count (varint)
        result.addAll(encodeVarInt(tx.inputs.size.toLong()).toList())

        for (input in tx.inputs) {
            result.addAll(input.prevTxHash.toList()) // 32 bytes
            result.addAll(intToLittleEndian(input.prevOutputIndex, 4).toList())
            result.addAll(encodeVarInt(input.scriptSig.size.toLong()).toList())
            result.addAll(input.scriptSig.toList())
            result.addAll(intToLittleEndian(input.sequence, 4).toList())
        }

        // Output count (varint)
        result.addAll(encodeVarInt(tx.outputs.size.toLong()).toList())

        for (output in tx.outputs) {
            result.addAll(longToLittleEndian(output.value).toList())
            result.addAll(encodeVarInt(output.scriptPubKey.size.toLong()).toList())
            result.addAll(output.scriptPubKey.toList())
        }

        // Locktime (4 bytes LE)
        result.addAll(intToLittleEndian(tx.lockTime, 4).toList())

        return result.toByteArray()
    }

    // ── P2PKH script ────────────────────────────────────────────────

    /**
     * OP_DUP OP_HASH160 <20-byte pubkeyhash> OP_EQUALVERIFY OP_CHECKSIG
     */
    private fun createP2PKHScript(pubKeyHash: ByteArray): ByteArray {
        return byteArrayOf(
            0x76.toByte(), // OP_DUP
            0xa9.toByte(), // OP_HASH160
            0x14.toByte(), // Push 20 bytes
        ) + pubKeyHash + byteArrayOf(
            0x88.toByte(), // OP_EQUALVERIFY
            0xac.toByte()  // OP_CHECKSIG
        )
    }

    // ── DER signature encoding ──────────────────────────────────────

    private fun encodeDerSignature(r: ByteArray, s: ByteArray): ByteArray {
        val rEncoded = encodeInteger(r)
        val sEncoded = encodeInteger(s)
        val totalLen = rEncoded.size + sEncoded.size
        return byteArrayOf(0x30, totalLen.toByte()) + rEncoded + sEncoded
    }

    private fun encodeInteger(value: ByteArray): ByteArray {
        var trimmed = value.dropWhile { it == 0.toByte() }.toByteArray()
        if (trimmed.isEmpty()) trimmed = byteArrayOf(0)
        // Add leading zero if high bit is set
        if (trimmed[0].toInt() and 0x80 != 0) {
            trimmed = byteArrayOf(0) + trimmed
        }
        return byteArrayOf(0x02, trimmed.size.toByte()) + trimmed
    }

    // ── Helpers ─────────────────────────────────────────────────────

    private fun hash160(data: ByteArray): ByteArray {
        val sha = sha256(data)
        return com.cryptx.cryptx.crypto.ripemd160(sha)
    }

    /**
     * Decode Base58Check address to pubkey hash (strips version byte + checksum).
     */
    private fun decodeBase58Check(address: String): ByteArray {
        val decoded = com.cryptx.cryptx.crypto.hd.base58Decode(address)
        // Version (1 byte) + payload (20 bytes) + checksum (4 bytes)
        return decoded.copyOfRange(1, 21)
    }

    private fun hexToBytes(hex: String): ByteArray {
        val clean = hex.removePrefix("0x")
        return clean.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    }

    private fun intToLittleEndian(value: Int, bytes: Int): ByteArray {
        val result = ByteArray(bytes)
        for (i in 0 until bytes) {
            result[i] = ((value shr (i * 8)) and 0xFF).toByte()
        }
        return result
    }

    private fun longToLittleEndian(value: Long): ByteArray {
        val result = ByteArray(8)
        for (i in 0 until 8) {
            result[i] = ((value shr (i * 8)) and 0xFF).toByte()
        }
        return result
    }

    private fun encodeVarInt(value: Long): ByteArray {
        return when {
            value < 0xFD -> byteArrayOf(value.toByte())
            value <= 0xFFFF -> byteArrayOf(0xFD.toByte()) +
                    intToLittleEndian(value.toInt(), 2)
            value <= 0xFFFFFFFFL -> byteArrayOf(0xFE.toByte()) +
                    intToLittleEndian(value.toInt(), 4)
            else -> byteArrayOf(0xFF.toByte()) + longToLittleEndian(value)
        }
    }
}

data class UtxoInput(
    val txHash: String,
    val outputIndex: Int,
    val value: Long  // satoshis
)

data class RawTransaction(
    val version: Int,
    val inputs: List<TxInput>,
    val outputs: List<TxOutput>,
    val lockTime: Int
)

data class TxInput(
    val prevTxHash: ByteArray,
    val prevOutputIndex: Int,
    val scriptSig: ByteArray,
    val sequence: Int
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TxInput) return false
        return prevTxHash.contentEquals(other.prevTxHash) &&
                prevOutputIndex == other.prevOutputIndex &&
                scriptSig.contentEquals(other.scriptSig) &&
                sequence == other.sequence
    }
    override fun hashCode(): Int = prevTxHash.contentHashCode()
}

data class TxOutput(
    val value: Long,
    val scriptPubKey: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TxOutput) return false
        return value == other.value && scriptPubKey.contentEquals(other.scriptPubKey)
    }
    override fun hashCode(): Int = value.hashCode()
}
