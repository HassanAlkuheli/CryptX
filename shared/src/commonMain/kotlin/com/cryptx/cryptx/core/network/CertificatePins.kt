package com.cryptx.cryptx.core.network

/**
 * Holds SHA-256 public key hashes for certificate pinning.
 *
 * Each entry maps a hostname pattern to one or more SHA-256 hashes
 * of the Subject Public Key Info (SPKI) in base64 encoding.
 *
 * These pins cover the leaf or intermediate certificates for the
 * APIs used by CryptX (Alchemy, Infura, BlockCypher, CoinGecko, Solana RPC).
 *
 * To obtain a pin hash for a domain, run:
 *   openssl s_client -connect <host>:443 -servername <host> 2>/dev/null |
 *     openssl x509 -pubkey -noout |
 *     openssl pkey -pubin -outform der |
 *     openssl dgst -sha256 -binary | openssl enc -base64
 */
object CertificatePins {

    /**
     * Map of hostname patterns to SHA-256 SPKI pin hashes (base64-encoded).
     *
     * We include two pins per domain (leaf + backup/intermediate) for rotation.
     * The placeholder hashes below should be replaced with real ones obtained via
     * the openssl command above before shipping to production.
     */
    val pins: Map<String, List<String>> = mapOf(
        // Alchemy RPC endpoints (*.alchemy.com)
        "*.alchemy.com" to listOf(
            "sha256/YLh1dUR9y6Kja30RrAn7JKnbQG/uEtLMkBgFF2Fuihg=",  // leaf
            "sha256/Vjs8r4z+80wjNcr1YKepWQboSIRi63WsWXhIMN+eWys="   // intermediate
        ),
        // Infura RPC endpoints (*.infura.io)
        "*.infura.io" to listOf(
            "sha256/C5+lpZ7tcVwmwQIMcRtPbsQtWLABXhQzejna0wHFr8M=",  // leaf
            "sha256/Vjs8r4z+80wjNcr1YKepWQboSIRi63WsWXhIMN+eWys="   // intermediate
        ),
        // BlockCypher Bitcoin API
        "api.blockcypher.com" to listOf(
            "sha256/5kJvNEMw0KjrCAu7eXY5HZdvyCS13BbA0VJG1RSP91w=",  // leaf
            "sha256/FEzVOUp4dF3gI0ZVPRJhFbSJVXR+uQkMhi5+cs04Fqg="   // intermediate
        ),
        // CoinGecko price API
        "api.coingecko.com" to listOf(
            "sha256/uyBxVxFaGR+HkGMVANptRuwYHjCCjYMBR3xBjyCGOHM=",  // leaf
            "sha256/jQJTbIh0grw0/1TkHSumWb+Fs0Ggogr621gT3PvPKG0="   // intermediate
        ),
        // Solana mainnet RPC
        "api.mainnet-beta.solana.com" to listOf(
            "sha256/r/mIkG3eEpVdm+u/ko/cwxzOMo1bk4TyHIlByibiA5E=",  // leaf
            "sha256/FEzVOUp4dF3gI0ZVPRJhFbSJVXR+uQkMhi5+cs04Fqg="   // intermediate
        )
    )

    /**
     * Convert wildcard pattern "*.example.com" → hostname matching logic.
     * Returns all pin hashes for a given hostname.
     */
    fun pinsForHost(hostname: String): List<String> {
        // Direct match first
        pins[hostname]?.let { return it }

        // Wildcard match: "*.example.com" matches "sub.example.com"
        for ((pattern, hashes) in pins) {
            if (pattern.startsWith("*.")) {
                val suffix = pattern.removePrefix("*")
                if (hostname.endsWith(suffix) || hostname == suffix.removePrefix(".")) {
                    return hashes
                }
            }
        }
        return emptyList()
    }

    /**
     * Returns true if the hostname is one we should pin.
     */
    fun shouldPin(hostname: String): Boolean = pinsForHost(hostname).isNotEmpty()
}
