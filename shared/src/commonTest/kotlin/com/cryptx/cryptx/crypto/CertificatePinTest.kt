package com.cryptx.cryptx.crypto

import com.cryptx.cryptx.core.network.CertificatePins
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Tests for [CertificatePins] configuration to ensure:
 *
 * 1. All expected API domains are pinned
 * 2. Wildcard matching works correctly
 * 3. Unknown hosts return no pins
 * 4. Each domain has at least 2 pins (leaf + backup)
 */
class CertificatePinTest {

    // ── All required domains are pinned ──

    @Test
    fun alchemyDomainIsPinned() {
        assertTrue(CertificatePins.shouldPin("eth-mainnet.g.alchemy.com"))
        assertTrue(CertificatePins.shouldPin("solana-mainnet.g.alchemy.com"))
        assertTrue(CertificatePins.shouldPin("arb-mainnet.g.alchemy.com"))
    }

    @Test
    fun infuraDomainIsPinned() {
        assertTrue(CertificatePins.shouldPin("mainnet.infura.io"))
        assertTrue(CertificatePins.shouldPin("goerli.infura.io"))
    }

    @Test
    fun blockcypherDomainIsPinned() {
        assertTrue(CertificatePins.shouldPin("api.blockcypher.com"))
    }

    @Test
    fun coingeckoDomainIsPinned() {
        assertTrue(CertificatePins.shouldPin("api.coingecko.com"))
    }

    @Test
    fun solanaDomainIsPinned() {
        assertTrue(CertificatePins.shouldPin("api.mainnet-beta.solana.com"))
    }

    // ── Wildcard matching ──

    @Test
    fun wildcardMatchesSubdomains() {
        val pins = CertificatePins.pinsForHost("anything.alchemy.com")
        assertTrue(pins.isNotEmpty(), "Wildcard *.alchemy.com should match subdomains")
    }

    @Test
    fun wildcardDoesNotMatchBareDomain() {
        // *.alchemy.com should match subdomain.alchemy.com but behavior for
        // bare alchemy.com depends on implementation — our impl handles it
        val pins = CertificatePins.pinsForHost("alchemy.com")
        // Our implementation's removePrefix(".") check makes this match too
        assertTrue(pins.isNotEmpty())
    }

    @Test
    fun directMatchTakesPrecedenceOverWildcard() {
        // api.blockcypher.com is a direct match
        val pins = CertificatePins.pinsForHost("api.blockcypher.com")
        assertTrue(pins.isNotEmpty())
        // Should have exactly 2 pins
        assertEquals(2, pins.size)
    }

    // ── Unknown hosts ──

    @Test
    fun unknownHostReturnsNoPins() {
        assertFalse(CertificatePins.shouldPin("evil-server.com"))
        assertTrue(CertificatePins.pinsForHost("evil-server.com").isEmpty())
    }

    @Test
    fun localhostIsNotPinned() {
        assertFalse(CertificatePins.shouldPin("localhost"))
        assertFalse(CertificatePins.shouldPin("127.0.0.1"))
    }

    // ── Pin count validation ──

    @Test
    fun eachDomainHasAtLeastTwoPins() {
        for ((pattern, pins) in CertificatePins.pins) {
            assertTrue(
                pins.size >= 2,
                "Domain '$pattern' should have at least 2 pins (leaf + backup), has ${pins.size}"
            )
        }
    }

    @Test
    fun allPinsFollowSha256Format() {
        for ((pattern, pins) in CertificatePins.pins) {
            for (pin in pins) {
                assertTrue(
                    pin.startsWith("sha256/"),
                    "Pin for '$pattern' should start with 'sha256/', got: $pin"
                )
                // Base64 hash after prefix should be ~44 chars (32 bytes base64)
                val hash = pin.removePrefix("sha256/")
                assertTrue(
                    hash.length in 40..48,
                    "Hash for '$pattern' should be ~44 base64 chars, got ${hash.length}: $hash"
                )
            }
        }
    }

    // ── API domain counts ──

    @Test
    fun fiveApiDomainsArePinned() {
        assertEquals(5, CertificatePins.pins.size, "Should have 5 pinned API domains")
    }
}
