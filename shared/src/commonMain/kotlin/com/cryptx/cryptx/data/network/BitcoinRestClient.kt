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
 * Bitcoin REST client using BlockCypher API.
 * Supports mainnet & testnet.
 */
class BitcoinRestClient(
    private val client: HttpClient = HttpClientFactory.create()
) {
    private val json = HttpClientFactory.json

    private fun baseUrl(chain: Chain): String = when (chain) {
        Chain.BITCOIN_TESTNET -> ApiConfig.bitcoinTestnetApiBase()
        else -> ApiConfig.bitcoinApiBase()
    }

    private fun tokenParam(): String {
        val token = ApiConfig.blockcypherToken
        return if (token.isNotBlank()) "?token=$token" else ""
    }

    // ── Address Info ────────────────────────────────────────────────

    /**
     * Get address balance and basic info.
     * Returns balance in satoshis.
     */
    suspend fun getAddressBalance(chain: Chain, address: String): BitcoinAddressInfo {
        val url = "${baseUrl(chain)}/addrs/$address/balance${tokenParam()}"
        val response = client.get(url)
        val body = json.parseToJsonElement(response.bodyAsText()).jsonObject

        return BitcoinAddressInfo(
            address = address,
            balanceSatoshi = body["balance"]?.jsonPrimitive?.long ?: 0L,
            unconfirmedBalanceSatoshi = body["unconfirmed_balance"]?.jsonPrimitive?.long ?: 0L,
            totalReceived = body["total_received"]?.jsonPrimitive?.long ?: 0L,
            totalSent = body["total_sent"]?.jsonPrimitive?.long ?: 0L,
            txCount = body["n_tx"]?.jsonPrimitive?.int ?: 0
        )
    }

    /**
     * Get address with full transaction references.
     */
    suspend fun getAddressFull(chain: Chain, address: String, limit: Int = 20): JsonObject {
        val url = "${baseUrl(chain)}/addrs/$address/full?limit=$limit${tokenParam().replace("?", "&")}"
        val response = client.get(url)
        return json.parseToJsonElement(response.bodyAsText()).jsonObject
    }

    // ── Transaction ─────────────────────────────────────────────────

    /**
     * Get transaction details by hash.
     */
    suspend fun getTransaction(chain: Chain, txHash: String): JsonObject {
        val url = "${baseUrl(chain)}/txs/$txHash${tokenParam()}"
        val response = client.get(url)
        return json.parseToJsonElement(response.bodyAsText()).jsonObject
    }

    /**
     * Get recent transactions for an address.
     */
    suspend fun getTransactions(chain: Chain, address: String, limit: Int = 20): List<JsonObject> {
        val fullAddress = getAddressFull(chain, address, limit)
        val txs = fullAddress["txs"]?.jsonArray ?: return emptyList()
        return txs.map { it.jsonObject }
    }

    // ── Fee estimation ──────────────────────────────────────────────

    /**
     * Estimate fee in satoshis/kB for the chain.
     * BlockCypher provides high/medium/low fee estimates.
     */
    suspend fun estimateFee(chain: Chain): BitcoinFeeEstimate {
        val url = "${baseUrl(chain)}${tokenParam()}"
        val response = client.get(url)
        val body = json.parseToJsonElement(response.bodyAsText()).jsonObject

        return BitcoinFeeEstimate(
            highFeeSatPerKb = body["high_fee_per_kb"]?.jsonPrimitive?.long ?: 50000L,
            mediumFeeSatPerKb = body["medium_fee_per_kb"]?.jsonPrimitive?.long ?: 25000L,
            lowFeeSatPerKb = body["low_fee_per_kb"]?.jsonPrimitive?.long ?: 10000L
        )
    }

    // ── Broadcast ───────────────────────────────────────────────────

    /**
     * Push a signed raw transaction.
     * @param signedTxHex Hex-encoded signed transaction.
     * @return Transaction hash.
     */
    suspend fun broadcastTransaction(chain: Chain, signedTxHex: String): String {
        val url = "${baseUrl(chain)}/txs/push${tokenParam()}"
        val body = buildJsonObject {
            put("tx", signedTxHex)
        }

        val response = client.post(url) {
            contentType(ContentType.Application.Json)
            setBody(body.toString())
        }

        val result = json.parseToJsonElement(response.bodyAsText()).jsonObject
        return result["tx"]?.jsonObject?.get("hash")?.jsonPrimitive?.content
            ?: throw RpcException("Failed to broadcast Bitcoin transaction")
    }

    // ── UTXO ────────────────────────────────────────────────────────

    /**
     * Get unspent transaction outputs for building transactions.
     */
    suspend fun getUtxos(chain: Chain, address: String): List<BitcoinUtxo> {
        val url = "${baseUrl(chain)}/addrs/$address?unspentOnly=true${tokenParam().replace("?", "&")}"
        val response = client.get(url)
        val body = json.parseToJsonElement(response.bodyAsText()).jsonObject
        val txrefs = body["txrefs"]?.jsonArray ?: return emptyList()

        return txrefs.map { ref ->
            val obj = ref.jsonObject
            BitcoinUtxo(
                txHash = obj["tx_hash"]?.jsonPrimitive?.content ?: "",
                txOutputN = obj["tx_output_n"]?.jsonPrimitive?.int ?: 0,
                value = obj["value"]?.jsonPrimitive?.long ?: 0L,
                confirmations = obj["confirmations"]?.jsonPrimitive?.int ?: 0
            )
        }
    }

    companion object {
        fun satoshiToBtcString(satoshi: Long): String {
            val whole = satoshi / 100_000_000L
            val remainder = satoshi % 100_000_000L
            if (remainder == 0L) return whole.toString()
            val fracStr = remainder.toString().padStart(8, '0').trimEnd('0')
            return "$whole.$fracStr"
        }

        fun btcToSatoshi(btcAmount: String): Long {
            val parts = btcAmount.split(".")
            val whole = parts[0].toLong() * 100_000_000L
            val frac = if (parts.size > 1) {
                parts[1].padEnd(8, '0').take(8).toLong()
            } else 0L
            return whole + frac
        }
    }
}

data class BitcoinAddressInfo(
    val address: String,
    val balanceSatoshi: Long,
    val unconfirmedBalanceSatoshi: Long,
    val totalReceived: Long,
    val totalSent: Long,
    val txCount: Int
)

data class BitcoinFeeEstimate(
    val highFeeSatPerKb: Long,
    val mediumFeeSatPerKb: Long,
    val lowFeeSatPerKb: Long
)

data class BitcoinUtxo(
    val txHash: String,
    val txOutputN: Int,
    val value: Long,
    val confirmations: Int
)
