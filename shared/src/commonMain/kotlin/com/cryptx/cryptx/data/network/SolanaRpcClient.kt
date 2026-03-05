package com.cryptx.cryptx.data.network

import com.cryptx.cryptx.core.config.ApiConfig
import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.core.network.HttpClientFactory
import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.serialization.json.*

/**
 * Solana JSON-RPC client.
 * Uses standard Solana RPC API.
 */
class SolanaRpcClient(
    private val client: HttpClient = HttpClientFactory.create()
) {
    private val json = HttpClientFactory.json
    private var requestId: Long = 1

    private fun rpcUrl(chain: Chain): String = when (chain) {
        Chain.SOLANA_DEVNET -> ApiConfig.solanaDevnetRpc()
        else -> ApiConfig.solanaRpc()
    }

    private suspend fun call(chain: Chain, method: String, params: JsonArray): JsonElement {
        val body = buildJsonObject {
            put("jsonrpc", "2.0")
            put("id", requestId++)
            put("method", method)
            put("params", params)
        }

        val response = client.post(rpcUrl(chain)) {
            contentType(ContentType.Application.Json)
            setBody(body.toString())
        }

        val responseJson = json.parseToJsonElement(response.bodyAsText()).jsonObject
        val error = responseJson["error"]
        if (error != null && error !is JsonNull) {
            val errorMsg = error.jsonObject["message"]?.jsonPrimitive?.content ?: "Unknown Solana RPC error"
            throw RpcException(errorMsg)
        }
        return responseJson["result"] ?: JsonNull
    }

    // ── Balance ─────────────────────────────────────────────────────

    /**
     * getBalance – returns balance in lamports.
     */
    suspend fun getBalance(chain: Chain, address: String): Long {
        val params = buildJsonArray { add(address) }
        val result = call(chain, "getBalance", params)
        return result.jsonObject["value"]?.jsonPrimitive?.long ?: 0L
    }

    // ── Account Info ────────────────────────────────────────────────

    suspend fun getAccountInfo(chain: Chain, address: String): JsonObject? {
        val params = buildJsonArray {
            add(address)
            addJsonObject {
                put("encoding", "base64")
            }
        }
        val result = call(chain, "getAccountInfo", params)
        val value = result.jsonObject["value"]
        return if (value is JsonNull || value == null) null else value.jsonObject
    }

    // ── Token accounts (SPL tokens) ─────────────────────────────────

    /**
     * Get all SPL token accounts owned by an address.
     */
    suspend fun getTokenAccountsByOwner(chain: Chain, ownerAddress: String): List<SolanaTokenAccount> {
        val params = buildJsonArray {
            add(ownerAddress)
            addJsonObject {
                put("programId", "TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA")
            }
            addJsonObject {
                put("encoding", "jsonParsed")
            }
        }
        val result = call(chain, "getTokenAccountsByOwner", params)
        val accounts = result.jsonObject["value"]?.jsonArray ?: return emptyList()

        return accounts.mapNotNull { accountElement ->
            try {
                val account = accountElement.jsonObject
                val parsed = account["account"]?.jsonObject
                    ?.get("data")?.jsonObject
                    ?.get("parsed")?.jsonObject
                    ?.get("info")?.jsonObject ?: return@mapNotNull null

                val tokenAmount = parsed["tokenAmount"]?.jsonObject ?: return@mapNotNull null

                SolanaTokenAccount(
                    mint = parsed["mint"]?.jsonPrimitive?.content ?: "",
                    owner = parsed["owner"]?.jsonPrimitive?.content ?: ownerAddress,
                    amount = tokenAmount["amount"]?.jsonPrimitive?.content ?: "0",
                    decimals = tokenAmount["decimals"]?.jsonPrimitive?.int ?: 0,
                    uiAmountString = tokenAmount["uiAmountString"]?.jsonPrimitive?.content ?: "0"
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    // ── Recent blockhash ────────────────────────────────────────────

    /**
     * Get the latest blockhash for transaction building.
     */
    suspend fun getLatestBlockhash(chain: Chain): SolanaBlockhash {
        val params = buildJsonArray {
            addJsonObject {
                put("commitment", "finalized")
            }
        }
        val result = call(chain, "getLatestBlockhash", params)
        val value = result.jsonObject["value"]?.jsonObject
            ?: throw RpcException("Failed to get latest blockhash")

        return SolanaBlockhash(
            blockhash = value["blockhash"]?.jsonPrimitive?.content ?: "",
            lastValidBlockHeight = value["lastValidBlockHeight"]?.jsonPrimitive?.long ?: 0L
        )
    }

    // ── Fee estimation ──────────────────────────────────────────────

    /**
     * Get fee for a message (base64 encoded).
     * Falls back to a default fee if the RPC method is unavailable.
     */
    suspend fun getFeeForMessage(chain: Chain, messageBase64: String): Long {
        return try {
            val params = buildJsonArray {
                add(messageBase64)
                addJsonObject {
                    put("commitment", "finalized")
                }
            }
            val result = call(chain, "getFeeForMessage", params)
            result.jsonObject["value"]?.jsonPrimitive?.long ?: DEFAULT_FEE_LAMPORTS
        } catch (_: Exception) {
            DEFAULT_FEE_LAMPORTS
        }
    }

    // ── Send transaction ────────────────────────────────────────────

    /**
     * Send a signed transaction (base64 encoded).
     * @return Transaction signature (hash).
     */
    suspend fun sendTransaction(chain: Chain, signedTxBase64: String): String {
        val params = buildJsonArray {
            add(signedTxBase64)
            addJsonObject {
                put("encoding", "base64")
                put("preflightCommitment", "finalized")
            }
        }
        val result = call(chain, "sendTransaction", params)
        return result.jsonPrimitive.content
    }

    // ── Transaction status ──────────────────────────────────────────

    suspend fun getTransaction(chain: Chain, signature: String): JsonObject? {
        val params = buildJsonArray {
            add(signature)
            addJsonObject {
                put("encoding", "jsonParsed")
                put("maxSupportedTransactionVersion", 0)
            }
        }
        val result = call(chain, "getTransaction", params)
        return if (result is JsonNull) null else result.jsonObject
    }

    /**
     * Get recent transaction signatures for an address.
     */
    suspend fun getSignaturesForAddress(
        chain: Chain,
        address: String,
        limit: Int = 20
    ): List<SolanaSignatureInfo> {
        val params = buildJsonArray {
            add(address)
            addJsonObject {
                put("limit", limit)
            }
        }
        val result = call(chain, "getSignaturesForAddress", params)
        if (result !is JsonArray) return emptyList()

        return result.map { elem ->
            val obj = elem.jsonObject
            SolanaSignatureInfo(
                signature = obj["signature"]?.jsonPrimitive?.content ?: "",
                slot = obj["slot"]?.jsonPrimitive?.long ?: 0L,
                blockTime = obj["blockTime"]?.jsonPrimitive?.longOrNull,
                err = obj["err"]?.let { if (it is JsonNull) null else it.toString() },
                memo = obj["memo"]?.jsonPrimitive?.contentOrNull
            )
        }
    }

    // ── Slot ────────────────────────────────────────────────────────

    suspend fun getSlot(chain: Chain): Long {
        val result = call(chain, "getSlot", buildJsonArray { })
        return result.jsonPrimitive.long
    }

    companion object {
        const val DEFAULT_FEE_LAMPORTS = 5000L // Standard SOL transfer fee

        fun lamportsToSolString(lamports: Long): String {
            val whole = lamports / 1_000_000_000L
            val remainder = lamports % 1_000_000_000L
            if (remainder == 0L) return whole.toString()
            val fracStr = remainder.toString().padStart(9, '0').trimEnd('0')
            return "$whole.$fracStr"
        }

        fun solToLamports(solAmount: String): Long {
            val parts = solAmount.split(".")
            val whole = parts[0].toLong() * 1_000_000_000L
            val frac = if (parts.size > 1) {
                parts[1].padEnd(9, '0').take(9).toLong()
            } else 0L
            return whole + frac
        }
    }
}

data class SolanaTokenAccount(
    val mint: String,
    val owner: String,
    val amount: String,    // raw amount
    val decimals: Int,
    val uiAmountString: String
)

data class SolanaBlockhash(
    val blockhash: String,
    val lastValidBlockHeight: Long
)

data class SolanaSignatureInfo(
    val signature: String,
    val slot: Long,
    val blockTime: Long?,
    val err: String?,
    val memo: String?
)
