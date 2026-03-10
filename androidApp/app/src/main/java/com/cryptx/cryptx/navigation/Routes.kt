package com.cryptx.cryptx.navigation

/**
 * Navigation route constants for the app.
 * String-based routes for Jetpack Compose Navigation.
 */
object Routes {
    const val LANDING = "landing"
    const val HOME = "home"
    const val CHARTS = "charts"
    const val MARKET = "market"
    const val SEND = "send"
    const val SEND_CHAIN = "send/{chain}"
    const val RECEIVE = "receive"
    const val RECEIVE_CHAIN = "receive/{chain}"
    const val CREATE_WALLET = "create-wallet"
    const val IMPORT_WALLET = "import-wallet"
    const val SECURITY = "security"
    const val SETTINGS = "settings"
    const val PROFILE = "profile"
    const val TX_HISTORY = "transaction-history"
    const val ASSET_DETAIL = "asset-detail/{chain}/{identifier}"
    const val WALLET_CONNECT = "wallet-connect"
    const val QR_SCAN = "qr-scan"

    fun sendWithChain(chain: String) = "send/$chain"
    fun receiveWithChain(chain: String) = "receive/$chain"
    fun assetDetail(chain: String, identifier: String) = "asset-detail/$chain/$identifier"
}
