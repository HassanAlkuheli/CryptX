package com.cryptx.cryptx.domain.walletconnect

/**
 * Cross-platform WalletConnect domain models.
 * Platform implementations (Android/iOS) bridge SDK-specific types into these.
 */

data class WCProposal(
    val id: Long,
    val name: String,
    val description: String,
    val url: String,
    val iconUrl: String?,
    val requiredChains: List<String>,  // e.g., ["eip155:1", "eip155:137"]
    val requiredMethods: List<String>, // e.g., ["eth_sendTransaction", "personal_sign"]
    val requiredEvents: List<String>,  // e.g., ["chainChanged", "accountsChanged"]
)

data class WCSession(
    val topic: String,
    val peerName: String,
    val peerUrl: String,
    val peerIconUrl: String?,
    val chains: List<String>,
    val accounts: List<String>,
    val expiry: Long,
)

sealed class WCRequest {
    abstract val id: Long
    abstract val topic: String
    abstract val chainId: String?

    data class PersonalSign(
        override val id: Long,
        override val topic: String,
        override val chainId: String?,
        val message: String,
        val address: String,
    ) : WCRequest()

    data class EthSignTypedData(
        override val id: Long,
        override val topic: String,
        override val chainId: String?,
        val data: String,
        val address: String,
    ) : WCRequest()

    data class EthSendTransaction(
        override val id: Long,
        override val topic: String,
        override val chainId: String?,
        val from: String,
        val to: String,
        val data: String,
        val value: String,
        val gas: String?,
    ) : WCRequest()

    data class Unknown(
        override val id: Long,
        override val topic: String,
        override val chainId: String?,
        val method: String,
    ) : WCRequest()
}

sealed class WCEvent {
    data class ProposalReceived(val proposal: WCProposal) : WCEvent()
    data class RequestReceived(val request: WCRequest) : WCEvent()
    data class SessionEstablished(val session: WCSession) : WCEvent()
    data class SessionDeleted(val topic: String) : WCEvent()
    data class Error(val message: String) : WCEvent()
}
