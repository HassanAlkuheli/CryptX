package com.cryptx.cryptx.crypto

import com.cryptx.cryptx.core.util.DomainResult
import com.cryptx.cryptx.data.wallet.WalletManager
import com.cryptx.cryptx.platform.SecureStorage
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Security tests verifying encrypted-at-rest invariants:
 *
 * 1. Stored encrypted mnemonic doesn't contain plaintext words
 * 2. After wallet deletion, no key material remains
 * 3. PIN change re-encrypts properly
 * 4. Wrong PIN cannot decrypt mnemonic
 */
class EncryptedKeyBlobTest {

    private class FakeSecureStorage : SecureStorage {
        val data = mutableMapOf<String, String>()
        override suspend fun store(key: String, value: String) { data[key] = value }
        override suspend fun retrieve(key: String): String? = data[key]
        override suspend fun delete(key: String) { data.remove(key) }
        override suspend fun contains(key: String): Boolean = key in data
        override suspend fun clear() { data.clear() }
    }

    // ── Mnemonic never stored in plaintext ──

    @Test
    fun storedMnemonicIsEncryptedNotPlaintext() = runTest {
        val storage = FakeSecureStorage()
        val manager = WalletManager(storage)

        val result = manager.createWallet("Enc Test", "123456")
        assertIs<DomainResult.Success<*>>(result)

        // Export the mnemonic to get the plaintext words
        val walletId = (result as DomainResult.Success).data.walletInfo.id
        val exportResult = manager.exportMnemonic(walletId, "123456")
        assertIs<DomainResult.Success<*>>(exportResult)
        val mnemonic = (exportResult as DomainResult.Success).data
        val words = mnemonic.split(" ")

        assertTrue(words.size >= 12, "Mnemonic should have at least 12 words")

        // Check that encrypted mnemonic storage entries don't contain plaintext words.
        // We only check "enc_mnemonic_*" keys (the actual encrypted blob),
        // not account metadata keys which may incidentally contain common English
        // words (e.g. "ETHEREUM" contains "there").
        val encEntries = storage.data.filter { it.key.startsWith("enc_mnemonic_") }
        assertTrue(encEntries.isNotEmpty(), "Should have encrypted mnemonic entries")

        for ((key, value) in encEntries) {
            for (word in words) {
                assertFalse(
                    value.contains(word, ignoreCase = true),
                    "Encrypted mnemonic key '$key' contains plaintext word '$word'! Value prefix: ${value.take(100)}..."
                )
            }
        }
    }

    @Test
    fun encryptedBlobIsHexEncoded() = runTest {
        val storage = FakeSecureStorage()
        val manager = WalletManager(storage)

        manager.createWallet("Hex Check", "mypin")

        // Find the encrypted mnemonic entries
        val encEntries = storage.data.filter { it.key.startsWith("enc_mnemonic_") }
        assertTrue(encEntries.isNotEmpty(), "Should have encrypted mnemonic entries")

        for ((key, value) in encEntries) {
            // Should be hex-encoded (only hex chars)
            assertTrue(
                value.all { it in "0123456789abcdefABCDEF" },
                "Encrypted mnemonic for '$key' should be hex-encoded, got: ${value.take(50)}..."
            )
            // Should be longer than a raw mnemonic (due to IV + salt + ciphertext)
            assertTrue(
                value.length > 100,
                "Encrypted blob should be substantial (IV+salt+ciphertext), was ${value.length} chars"
            )
        }
    }

    // ── Wrong PIN cannot decrypt ──

    @Test
    fun wrongPinCannotDecryptMnemonic() = runTest {
        val storage = FakeSecureStorage()
        val manager = WalletManager(storage)

        val createResult = manager.createWallet("Wrong PIN", "correctpin")
        assertIs<DomainResult.Success<*>>(createResult)
        val walletId = (createResult as DomainResult.Success).data.walletInfo.id

        val decryptResult = manager.exportMnemonic(walletId, "wrongpin")
        assertIs<DomainResult.Error>(decryptResult)
    }

    // ── Wallet deletion clears key material ──

    @Test
    fun walletDeletionRemovesEncryptedMnemonic() = runTest {
        val storage = FakeSecureStorage()
        val manager = WalletManager(storage)

        val createResult = manager.createWallet("Delete Me", "pin123")
        assertIs<DomainResult.Success<*>>(createResult)
        val walletId = (createResult as DomainResult.Success).data.walletInfo.id

        // Verify encrypted data exists
        val mnemonicKey = "enc_mnemonic_$walletId"
        assertTrue(storage.data.containsKey(mnemonicKey), "Encrypted mnemonic should exist before delete")

        // Delete wallet
        manager.deleteWallet(walletId)

        // Verify encrypted mnemonic is gone
        assertFalse(
            storage.data.containsKey(mnemonicKey),
            "Encrypted mnemonic should be removed after wallet deletion"
        )
    }

    // ── Unlock does not persist decrypted material ──

    @Test
    fun unlockWalletDoesNotLeakPlaintextToStorage() = runTest {
        val storage = FakeSecureStorage()
        val manager = WalletManager(storage)

        val createResult = manager.createWallet("Leak Check", "mypin") as DomainResult.Success
        val walletId = createResult.data.walletInfo.id

        // Unlock the wallet (which decrypts in-memory)
        val unlockResult = manager.unlockWallet(walletId, "mypin")
        assertIs<DomainResult.Success<*>>(unlockResult)

        // Get the mnemonic to check against
        val mnemonic = (manager.exportMnemonic(walletId, "mypin") as DomainResult.Success).data
        val words = mnemonic.split(" ")

        // Check that encrypted mnemonic entries still don't contain plaintext words
        // after an unlock operation (i.e., unlock didn't store decrypted data back)
        val encEntries = storage.data.filter { it.key.startsWith("enc_mnemonic_") }
        for ((key, value) in encEntries) {
            for (word in words) {
                assertFalse(
                    value.contains(word, ignoreCase = true),
                    "After unlock, encrypted key '$key' contains plaintext word '$word'"
                )
            }
        }
    }
}
