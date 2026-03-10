package com.cryptx.cryptx.domain.walletconnect

import kotlinx.coroutines.flow.SharedFlow

/**
 * Platform-agnostic WalletConnect session manager.
 * Android implements via WalletConnect v2 SDK; iOS via WalletConnect Swift.
 */
interface WCSessionManager {
    /** Stream of WalletConnect events (proposals, requests, session changes). */
    val events: SharedFlow<WCEvent>

    /** Pair with a dApp using a WalletConnect URI from a QR code. */
    suspend fun pair(uri: String)

    /** Approve a session proposal with the given accounts (e.g., ["eip155:1:0xABC..."]). */
    suspend fun approveProposal(proposal: WCProposal, accounts: List<String>)

    /** Reject a session proposal. */
    suspend fun rejectProposal(proposal: WCProposal, reason: String = "User rejected")

    /** Respond to a signing/transaction request with the result hex. */
    suspend fun approveRequest(request: WCRequest, resultHex: String)

    /** Reject a signing/transaction request. */
    suspend fun rejectRequest(request: WCRequest, reason: String = "User rejected")

    /** Disconnect from an active session. */
    suspend fun disconnect(sessionTopic: String)

    /** Get all active sessions. */
    fun getActiveSessions(): List<WCSession>
}
