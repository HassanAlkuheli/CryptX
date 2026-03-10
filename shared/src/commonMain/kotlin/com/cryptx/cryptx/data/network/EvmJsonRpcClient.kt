package com.cryptx.cryptx.data.network

import com.cryptx.cryptx.core.config.ApiConfig
import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.core.network.HttpClientFactory
import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*

/**
 * JSON-RPC client for EVM-compatible chains (Ethereum, Polygon, BNB).
 * Talks to Alchemy/Infura-style endpoints.
 */
class EvmJsonRpcClient(
    private val client: HttpClient = HttpClientFactory.create()
) {
    private val json = HttpClientFactory.json
    private var requestId: Long = 1

    private fun rpcUrl(chain: Chain): String = ApiConfig.getRpcConfig(chain).rpcUrl

    // ── JSON-RPC primitives ─────────────────────────────────────────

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
            val errorMsg = error.jsonObject["message"]?.jsonPrimitive?.content ?: "Unknown RPC error"
            throw RpcException(errorMsg)
        }
        return responseJson["result"] ?: JsonNull
    }

    // ── Balance ─────────────────────────────────────────────────────

    /**
     * eth_getBalance – returns balance in Wei as hex string.
     */
    suspend fun getBalance(chain: Chain, address: String): String {
        val params = buildJsonArray {
            add(address)
            add("latest")
        }
        val result = call(chain, "eth_getBalance", params)
        return result.jsonPrimitive.content // hex string like "0x..."
    }

    /**
     * Get ERC-20 token balance via eth_call.
     */
    suspend fun getErc20Balance(chain: Chain, tokenContract: String, walletAddress: String): String {
        // balanceOf(address) selector = 0x70a08231
        val paddedAddress = walletAddress.removePrefix("0x").lowercase().padStart(64, '0')
        val data = "0x70a08231$paddedAddress"

        val params = buildJsonArray {
            addJsonObject {
                put("to", tokenContract)
                put("data", data)
            }
            add("latest")
        }
        val result = call(chain, "eth_call", params)
        return result.jsonPrimitive.content // hex-encoded uint256
    }

    // ── Transaction count (nonce) ───────────────────────────────────

    suspend fun getTransactionCount(chain: Chain, address: String): Long {
        val params = buildJsonArray {
            add(address)
            add("latest")
        }
        val result = call(chain, "eth_getTransactionCount", params)
        return hexToLong(result.jsonPrimitive.content)
    }

    // ── Gas estimation ──────────────────────────────────────────────

    suspend fun estimateGas(chain: Chain, from: String, to: String, value: String): Long {
        val params = buildJsonArray {
            addJsonObject {
                put("from", from)
                put("to", to)
                put("value", value) // hex value in wei
            }
        }
        val result = call(chain, "eth_estimateGas", params)
        return hexToLong(result.jsonPrimitive.content)
    }

    suspend fun getGasPrice(chain: Chain): String {
        val result = call(chain, "eth_gasPrice", buildJsonArray { })
        return result.jsonPrimitive.content // hex wei
    }

    /**
     * EIP-1559 fee data: returns (baseFeePerGas, maxPriorityFeePerGas).
     */
    suspend fun getFeeData(chain: Chain): EvmFeeData {
        // Get latest block for baseFee
        val blockResult = call(chain, "eth_getBlockByNumber", buildJsonArray {
            add("latest")
            add(false)
        })
        val baseFee = blockResult.jsonObject["baseFeePerGas"]?.jsonPrimitive?.content

        // Get maxPriorityFeePerGas (Alchemy / Geth extension)
        val priorityFee = try {
            val result = call(chain, "eth_maxPriorityFeePerGas", buildJsonArray { })
            result.jsonPrimitive.content
        } catch (_: Exception) {
            "0x59682f00" // fallback 1.5 gwei
        }

        return EvmFeeData(
            baseFeePerGas = baseFee ?: "0x0",
            maxPriorityFeePerGas = priorityFee
        )
    }

    // ── Send raw transaction ────────────────────────────────────────

    suspend fun sendRawTransaction(chain: Chain, signedTxHex: String): String {
        val params = buildJsonArray { add(signedTxHex) }
        val result = call(chain, "eth_sendRawTransaction", params)
        return result.jsonPrimitive.content // tx hash
    }

    // ── Transaction receipt ─────────────────────────────────────────

    suspend fun getTransactionReceipt(chain: Chain, txHash: String): JsonObject? {
        val params = buildJsonArray { add(txHash) }
        val result = call(chain, "eth_getTransactionReceipt", params)
        return if (result is JsonNull) null else result.jsonObject
    }

    // ── Block number ────────────────────────────────────────────────

    suspend fun getBlockNumber(chain: Chain): Long {
        val result = call(chain, "eth_blockNumber", buildJsonArray { })
        return hexToLong(result.jsonPrimitive.content)
    }

    // ── Get logs (for tx history) ───────────────────────────────────

    /**
     * Get transfer events sent FROM or TO an address (ERC-20 Transfer topic).
     */
    suspend fun getTransferLogs(
        chain: Chain,
        address: String,
        fromBlock: String = "0x0",
        toBlock: String = "latest"
    ): List<JsonObject> {
        val transferTopic = "0xddf252ad1be2c89b69c2b068fc378daa952ba7f163c4a11628f55a4df523b3ef"
        val paddedAddress = "0x000000000000000000000000${address.removePrefix("0x").lowercase()}"

        // Logs where address is sender
        val sentLogs = call(chain, "eth_getLogs", buildJsonArray {
            addJsonObject {
                put("fromBlock", fromBlock)
                put("toBlock", toBlock)
                putJsonArray("topics") {
                    add(transferTopic)
                    add(paddedAddress)
                    add(JsonNull)
                }
            }
        })

        // Logs where address is receiver
        val receivedLogs = call(chain, "eth_getLogs", buildJsonArray {
            addJsonObject {
                put("fromBlock", fromBlock)
                put("toBlock", toBlock)
                putJsonArray("topics") {
                    add(transferTopic)
                    add(JsonNull)
                    add(paddedAddress)
                }
            }
        })

        val allLogs = mutableListOf<JsonObject>()
        if (sentLogs is JsonArray) allLogs.addAll(sentLogs.map { it.jsonObject })
        if (receivedLogs is JsonArray) allLogs.addAll(receivedLogs.map { it.jsonObject })
        return allLogs.sortedByDescending {
            hexToLong(it["blockNumber"]?.jsonPrimitive?.content ?: "0x0")
        }
    }

    // ── Alchemy Enhanced APIs ───────────────────────────────────────

    /**
     * Alchemy-specific: fetch ALL non-zero ERC-20 token balances in a single RPC call.
     * Uses alchemy_getTokenBalances with "erc20" filter.
     */
    suspend fun getTokenBalancesBatch(chain: Chain, walletAddress: String): List<AlchemyTokenBalance> {
        val params = buildJsonArray {
            add(walletAddress)
            add("erc20")
        }
        val result = call(chain, "alchemy_getTokenBalances", params)
        val tokenBalances = result.jsonObject["tokenBalances"]?.jsonArray ?: return emptyList()

        return tokenBalances.mapNotNull { element ->
            val obj = element.jsonObject
            val contractAddress = obj["contractAddress"]?.jsonPrimitive?.content ?: return@mapNotNull null
            val tokenBalance = obj["tokenBalance"]?.jsonPrimitive?.content ?: return@mapNotNull null
            // Skip zero balances
            if (tokenBalance == "0x" || tokenBalance == "0x0" ||
                tokenBalance.removePrefix("0x").all { it == '0' }) return@mapNotNull null
            AlchemyTokenBalance(contractAddress = contractAddress, tokenBalance = tokenBalance)
        }
    }

    /**
     * Alchemy-specific: fetch metadata (name, symbol, decimals, logo) for a token contract.
     * Uses alchemy_getTokenMetadata.
     */
    suspend fun getTokenMetadata(chain: Chain, contractAddress: String): AlchemyTokenMetadata {
        val params = buildJsonArray { add(contractAddress) }
        val result = call(chain, "alchemy_getTokenMetadata", params)
        val obj = result.jsonObject
        return AlchemyTokenMetadata(
            name = obj["name"]?.jsonPrimitive?.contentOrNull ?: "Unknown",
            symbol = obj["symbol"]?.jsonPrimitive?.contentOrNull ?: "???",
            decimals = obj["decimals"]?.jsonPrimitive?.intOrNull ?: 18,
            logo = obj["logo"]?.jsonPrimitive?.contentOrNull
        )
    }

    // ── Gas estimation with data ────────────────────────────────────

    /**
     * Estimate gas for a transaction that includes calldata (e.g. ERC-20 transfer).
     * ERC-20 transfers typically require ~65,000 gas vs 21,000 for native.
     */
    suspend fun estimateGasWithData(
        chain: Chain,
        from: String,
        to: String,
        value: String,
        data: String
    ): Long {
        val params = buildJsonArray {
            addJsonObject {
                put("from", from)
                put("to", to)
                put("value", value)
                put("data", data)
            }
        }
        val result = call(chain, "eth_estimateGas", params)
        return hexToLong(result.jsonPrimitive.content)
    }

    // ── Helpers ─────────────────────────────────────────────────────

    companion object {
        fun hexToLong(hex: String): Long {
            return hex.removePrefix("0x").toLong(16)
        }

        fun longToHex(value: Long): String {
            return "0x${value.toString(16)}"
        }

        /**
         * Convert a decimal string amount (in chain native units, e.g. "0.5" ETH)
         * to hex Wei string.
         */
        fun ethToWeiHex(ethAmount: String, decimals: Int = 18): String {
            val parts = ethAmount.split(".")
            val whole = parts[0]
            val frac = if (parts.size > 1) parts[1].padEnd(decimals, '0').take(decimals) else "0".repeat(decimals)
            val weiStr = "$whole$frac".trimStart('0').ifEmpty { "0" }
            // We need big number support; for now use Long for reasonable amounts
            return "0x${weiStr.toLong().toString(16)}"
        }

        fun weiHexToEthString(weiHex: String, decimals: Int = 18): String {
            val wei = weiHex.removePrefix("0x").toLongOrNull(16) ?: 0L
            return formatDecimal(wei, decimals, 8)
        }

        /**
         * Format a raw integer value as a decimal string with the given number of decimal places.
         * E.g., formatDecimal(1500000000000000000, 18, 8) -> "1.5"
         */
        internal fun formatDecimal(rawValue: Long, decimals: Int, maxFrac: Int = 8): String {
            val effectiveFrac = minOf(decimals, maxFrac)
            var divisor = 1L
            repeat(decimals) { divisor *= 10 }
            val whole = rawValue / divisor
            val remainder = rawValue % divisor
            if (remainder == 0L) return whole.toString()
            // Scale remainder to desired fraction digits
            var fracStr = remainder.toString().padStart(decimals, '0').take(effectiveFrac)
            fracStr = fracStr.trimEnd('0')
            return if (fracStr.isEmpty()) whole.toString() else "$whole.$fracStr"
        }
    }
}

data class EvmFeeData(
    val baseFeePerGas: String,
    val maxPriorityFeePerGas: String
)

data class AlchemyTokenBalance(
    val contractAddress: String,
    val tokenBalance: String  // hex-encoded uint256
)

data class AlchemyTokenMetadata(
    val name: String,
    val symbol: String,
    val decimals: Int,
    val logo: String?
)

class RpcException(message: String) : Exception(message)
