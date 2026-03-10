package com.cryptx.cryptx.walletconnect

import android.app.Application
import com.cryptx.cryptx.domain.walletconnect.*
import com.walletconnect.android.Core
import com.walletconnect.android.CoreClient
import com.walletconnect.android.relay.ConnectionType
import com.walletconnect.web3.wallet.client.Wallet
import com.walletconnect.web3.wallet.client.Web3Wallet
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch

/**
 * Android implementation of WCSessionManager using WalletConnect v2 SDK.
 * Bridges the SDK's delegate callbacks into Kotlin SharedFlow events.
 */
class WCSessionManagerAndroid(
    application: Application,
    projectId: String,
) : WCSessionManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val _events = MutableSharedFlow<WCEvent>(extraBufferCapacity = 20)
    override val events: SharedFlow<WCEvent> = _events

    init {
        val serverUrl = "wss://relay.walletconnect.com?projectId=$projectId"
        val appMetaData = Core.Model.AppMetaData(
            name = "CryptX Wallet",
            description = "Multi-chain crypto wallet",
            url = "https://cryptx.app",
            icons = listOf("https://cryptx.app/icon.png"),
            redirect = null,
        )

        CoreClient.initialize(
            relayServerUrl = serverUrl,
            connectionType = ConnectionType.AUTOMATIC,
            application = application,
            metaData = appMetaData,
            onError = { error ->
                scope.launch { _events.emit(WCEvent.Error(error.throwable.message ?: "Core init error")) }
            },
        )

        val walletParams = Wallet.Params.Init(core = CoreClient)
        Web3Wallet.initialize(walletParams) { error ->
            scope.launch { _events.emit(WCEvent.Error(error.throwable.message ?: "Web3Wallet init error")) }
        }

        Web3Wallet.setWalletDelegate(WalletDelegate())
    }

    override suspend fun pair(uri: String) {
        val pairParams = Core.Params.Pair(uri)
        CoreClient.Pairing.pair(pairParams) { error ->
            scope.launch { _events.emit(WCEvent.Error(error.throwable.message ?: "Pair error")) }
        }
    }

    override suspend fun approveProposal(proposal: WCProposal, accounts: List<String>) {
        val namespaces = mapOf(
            "eip155" to Wallet.Model.Namespace.Session(
                chains = proposal.requiredChains,
                methods = proposal.requiredMethods,
                events = proposal.requiredEvents,
                accounts = accounts,
            )
        )
        val approveParams = Wallet.Params.SessionApprove(
            proposerPublicKey = proposal.id.toString(),
            namespaces = namespaces,
        )
        Web3Wallet.approveSession(approveParams) { error ->
            scope.launch { _events.emit(WCEvent.Error(error.throwable.message ?: "Approve error")) }
        }
    }

    override suspend fun rejectProposal(proposal: WCProposal, reason: String) {
        val rejectParams = Wallet.Params.SessionReject(
            proposerPublicKey = proposal.id.toString(),
            reason = reason,
        )
        Web3Wallet.rejectSession(rejectParams) { error ->
            scope.launch { _events.emit(WCEvent.Error(error.throwable.message ?: "Reject error")) }
        }
    }

    override suspend fun approveRequest(request: WCRequest, resultHex: String) {
        val jsonRpcResponse = Wallet.Params.SessionRequestResponse(
            sessionTopic = request.topic,
            jsonRpcResponse = Wallet.Model.JsonRpcResponse.JsonRpcResult(
                id = request.id,
                result = resultHex,
            ),
        )
        Web3Wallet.respondSessionRequest(jsonRpcResponse) { error ->
            scope.launch { _events.emit(WCEvent.Error(error.throwable.message ?: "Response error")) }
        }
    }

    override suspend fun rejectRequest(request: WCRequest, reason: String) {
        val jsonRpcResponse = Wallet.Params.SessionRequestResponse(
            sessionTopic = request.topic,
            jsonRpcResponse = Wallet.Model.JsonRpcResponse.JsonRpcError(
                id = request.id,
                code = 5000,
                message = reason,
            ),
        )
        Web3Wallet.respondSessionRequest(jsonRpcResponse) { error ->
            scope.launch { _events.emit(WCEvent.Error(error.throwable.message ?: "Reject response error")) }
        }
    }

    override suspend fun disconnect(sessionTopic: String) {
        val disconnectParams = Wallet.Params.SessionDisconnect(sessionTopic = sessionTopic)
        Web3Wallet.disconnectSession(disconnectParams) { error ->
            scope.launch { _events.emit(WCEvent.Error(error.throwable.message ?: "Disconnect error")) }
        }
    }

    override fun getActiveSessions(): List<WCSession> {
        return Web3Wallet.getListOfActiveSessions().map { session ->
            WCSession(
                topic = session.topic,
                peerName = session.metaData?.name ?: "Unknown",
                peerUrl = session.metaData?.url ?: "",
                peerIconUrl = session.metaData?.icons?.firstOrNull(),
                chains = session.namespaces.values.flatMap { it.chains ?: emptyList() },
                accounts = session.namespaces.values.flatMap { it.accounts },
                expiry = session.expiry,
            )
        }
    }

    // ── SDK Delegate ────────────────────────────────────────────────

    private inner class WalletDelegate : Web3Wallet.WalletDelegate {

        override fun onSessionProposal(
            sessionProposal: Wallet.Model.SessionProposal,
            verifyContext: Wallet.Model.VerifyContext,
        ) {
            val proposal = WCProposal(
                id = sessionProposal.pairingTopic.hashCode().toLong(),
                name = sessionProposal.name,
                description = sessionProposal.description,
                url = sessionProposal.url,
                iconUrl = sessionProposal.icons.firstOrNull()?.toString(),
                requiredChains = sessionProposal.requiredNamespaces.values.flatMap { it.chains ?: emptyList() },
                requiredMethods = sessionProposal.requiredNamespaces.values.flatMap { it.methods },
                requiredEvents = sessionProposal.requiredNamespaces.values.flatMap { it.events },
            )
            scope.launch { _events.emit(WCEvent.ProposalReceived(proposal)) }
        }

        override fun onSessionRequest(
            sessionRequest: Wallet.Model.SessionRequest,
            verifyContext: Wallet.Model.VerifyContext,
        ) {
            val request = parseSessionRequest(sessionRequest)
            scope.launch { _events.emit(WCEvent.RequestReceived(request)) }
        }

        override fun onSessionDelete(sessionDelete: Wallet.Model.SessionDelete) {
            if (sessionDelete is Wallet.Model.SessionDelete.Success) {
                scope.launch { _events.emit(WCEvent.SessionDeleted(sessionDelete.topic)) }
            }
        }

        override fun onSessionSettleResponse(settleSessionResponse: Wallet.Model.SettledSessionResponse) {
            if (settleSessionResponse is Wallet.Model.SettledSessionResponse.Result) {
                val session = settleSessionResponse.session
                val wcSession = WCSession(
                    topic = session.topic,
                    peerName = session.metaData?.name ?: "Unknown",
                    peerUrl = session.metaData?.url ?: "",
                    peerIconUrl = session.metaData?.icons?.firstOrNull(),
                    chains = session.namespaces.values.flatMap { it.chains ?: emptyList() },
                    accounts = session.namespaces.values.flatMap { it.accounts },
                    expiry = session.expiry,
                )
                scope.launch { _events.emit(WCEvent.SessionEstablished(wcSession)) }
            }
        }

        override fun onSessionUpdateResponse(sessionUpdateResponse: Wallet.Model.SessionUpdateResponse) {}
        override fun onConnectionStateChange(state: Wallet.Model.ConnectionState) {}
        override fun onAuthRequest(authRequest: Wallet.Model.AuthRequest, verifyContext: Wallet.Model.VerifyContext) {}
        override fun onSessionExtend(session: Wallet.Model.Session) {}
        override fun onError(error: Wallet.Model.Error) {
            scope.launch { _events.emit(WCEvent.Error(error.throwable.message ?: "Unknown error")) }
        }
    }

    // ── Request Parsing ─────────────────────────────────────────────

    private fun parseSessionRequest(req: Wallet.Model.SessionRequest): WCRequest {
        val method = req.request.method
        val params = req.request.params
        val chainId = req.chainId

        return when (method) {
            "personal_sign" -> {
                // params: [message, address]
                val parts = parseJsonArray(params)
                WCRequest.PersonalSign(
                    id = req.request.id,
                    topic = req.topic,
                    chainId = chainId,
                    message = parts.getOrElse(0) { "" },
                    address = parts.getOrElse(1) { "" },
                )
            }
            "eth_signTypedData_v4", "eth_signTypedData" -> {
                // params: [address, typedData]
                val parts = parseJsonArray(params)
                WCRequest.EthSignTypedData(
                    id = req.request.id,
                    topic = req.topic,
                    chainId = chainId,
                    address = parts.getOrElse(0) { "" },
                    data = parts.getOrElse(1) { "" },
                )
            }
            "eth_sendTransaction" -> {
                // params: [{ from, to, data, value, gas }]
                val txJson = extractFirstObject(params)
                WCRequest.EthSendTransaction(
                    id = req.request.id,
                    topic = req.topic,
                    chainId = chainId,
                    from = extractJsonField(txJson, "from"),
                    to = extractJsonField(txJson, "to"),
                    data = extractJsonField(txJson, "data"),
                    value = extractJsonField(txJson, "value"),
                    gas = extractJsonFieldOrNull(txJson, "gas"),
                )
            }
            else -> WCRequest.Unknown(
                id = req.request.id,
                topic = req.topic,
                chainId = chainId,
                method = method,
            )
        }
    }

    /** Lightweight JSON array string parser — extracts string elements from ["a","b"]. */
    private fun parseJsonArray(json: String): List<String> {
        val trimmed = json.trim()
        if (!trimmed.startsWith("[")) return emptyList()
        val inner = trimmed.removePrefix("[").removeSuffix("]").trim()
        val results = mutableListOf<String>()
        var i = 0
        while (i < inner.length) {
            when (inner[i]) {
                '"' -> {
                    val end = findClosingQuote(inner, i + 1)
                    results.add(inner.substring(i + 1, end))
                    i = end + 1
                }
                '{' -> {
                    val end = findClosingBrace(inner, i)
                    results.add(inner.substring(i, end + 1))
                    i = end + 1
                }
                ',' , ' ' -> i++
                else -> {
                    val end = inner.indexOf(',', i).let { if (it < 0) inner.length else it }
                    results.add(inner.substring(i, end).trim())
                    i = end + 1
                }
            }
        }
        return results
    }

    private fun findClosingQuote(s: String, start: Int): Int {
        var i = start
        while (i < s.length) {
            if (s[i] == '"' && (i == 0 || s[i - 1] != '\\')) return i
            i++
        }
        return s.length
    }

    private fun findClosingBrace(s: String, start: Int): Int {
        var depth = 0
        var i = start
        while (i < s.length) {
            when (s[i]) {
                '{' -> depth++
                '}' -> { depth--; if (depth == 0) return i }
            }
            i++
        }
        return s.length - 1
    }

    private fun extractFirstObject(json: String): String {
        val start = json.indexOf('{')
        if (start < 0) return "{}"
        val end = findClosingBrace(json, start)
        return json.substring(start, end + 1)
    }

    private fun extractJsonField(json: String, field: String): String {
        return extractJsonFieldOrNull(json, field) ?: ""
    }

    private fun extractJsonFieldOrNull(json: String, field: String): String? {
        val key = "\"$field\""
        val idx = json.indexOf(key)
        if (idx < 0) return null
        val colonIdx = json.indexOf(':', idx + key.length)
        if (colonIdx < 0) return null
        val afterColon = json.substring(colonIdx + 1).trim()
        return if (afterColon.startsWith("\"")) {
            val endQuote = findClosingQuote(afterColon, 1)
            afterColon.substring(1, endQuote)
        } else {
            val end = afterColon.indexOfFirst { it == ',' || it == '}' }
            if (end < 0) afterColon.trim() else afterColon.substring(0, end).trim()
        }
    }
}
