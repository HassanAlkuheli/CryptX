package com.cryptx.cryptx.crypto

import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.core.util.DomainResult
import com.cryptx.cryptx.data.wallet.WalletManager
import com.cryptx.cryptx.platform.SecureStorage
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Tests for [WalletManager] covering create, import, export, unlock, delete,
 * PIN verification, and security invariants.
 *
 * Uses an in-memory [FakeSecureStorage] so no platform crypto is needed.
 */
class WalletManagerTest {

    // ── In-memory SecureStorage test double ─────────────────────────

    private class FakeSecureStorage : SecureStorage {
        val data = mutableMapOf<String, String>()

        override suspend fun store(key: String, value: String) { data[key] = value }
        override suspend fun retrieve(key: String): String? = data[key]
        override suspend fun delete(key: String) { data.remove(key) }
        override suspend fun contains(key: String): Boolean = key in data
        override suspend fun clear() { data.clear() }
    }

    private fun createManager(): Pair<WalletManager, FakeSecureStorage> {
        val storage = FakeSecureStorage()
        return WalletManager(storage) to storage
    }

    // ── Create Wallet ───────────────────────────────────────────────

    @Test
    fun createWalletReturnsSuccessWithValidInfo() = runTest {
        val (manager, _) = createManager()
        val result = manager.createWallet("Test Wallet", "123456")

        assertIs<DomainResult.Success<*>>(result)
        val creation = (result as DomainResult.Success).data
        assertTrue(creation.walletInfo.id.isNotBlank(), "Wallet ID should not be blank")
        assertEquals("Test Wallet", creation.walletInfo.name)
        assertTrue(creation.walletInfo.accounts.isNotEmpty(), "Should have at least one account")
    }

    @Test
    fun createWalletDerivesBtcAndEthAccounts() = runTest {
        val (manager, _) = createManager()
        val result = manager.createWallet("Multi", "pin123") as DomainResult.Success
        val wallet = result.data.walletInfo
        val chains = wallet.accounts.map { it.chain }

        assertTrue(Chain.ETHEREUM in chains, "Should derive ETH account")
        assertTrue(Chain.BITCOIN in chains, "Should derive BTC account")
    }

    @Test
    fun createWalletSetsActiveWalletIfFirstWallet() = runTest {
        val (manager, _) = createManager()
        manager.createWallet("First", "pin")
        val active = manager.getActiveWallet()
        assertNotNull(active, "Active wallet should be set after creating first wallet")
    }

    @Test
    fun createWalletProducesValidAddresses() = runTest {
        val (manager, _) = createManager()
        val result = manager.createWallet("Addr", "pin") as DomainResult.Success
        val wallet = result.data.walletInfo

        wallet.accounts.forEach { acct ->
            when (acct.chain) {
                Chain.ETHEREUM -> assertTrue(
                    acct.address.startsWith("0x") && acct.address.length == 42,
                    "ETH address should be 0x-prefixed 40 hex chars"
                )
                Chain.BITCOIN -> assertTrue(
                    acct.address.startsWith("1") || acct.address.startsWith("3"),
                    "BTC address should start with 1 or 3"
                )
                else -> {} // No assertion needed
            }
        }
    }

    // ── Import from Mnemonic ────────────────────────────────────────

    @Test
    fun importFromMnemonicRestoresCorrectAddresses() = runTest {
        val (mgr1, _) = createManager()
        val created = mgr1.createWallet("Original", "pin1") as DomainResult.Success
        val originalWallet = created.data.walletInfo

        // Export mnemonic from first manager
        val mnemonic = (mgr1.exportMnemonic(originalWallet.id, "pin1") as DomainResult.Success).data

        // Import into a fresh manager
        val (mgr2, _) = createManager()
        val imported = mgr2.importFromMnemonic(mnemonic, "Restored", "pin2") as DomainResult.Success
        val restoredWallet = imported.data

        // Same addresses (deterministic derivation)
        val origAddrs = originalWallet.accounts.map { it.address }.sorted()
        val restoredAddrs = restoredWallet.accounts.map { it.address }.sorted()
        assertEquals(origAddrs, restoredAddrs, "Restored wallet should have same addresses")
    }

    @Test
    fun importFromMnemonicRejectsInvalidPhrase() = runTest {
        val (manager, _) = createManager()
        val result = manager.importFromMnemonic("invalid words that are not a mnemonic", "Bad", "pin")
        assertIs<DomainResult.Error>(result)
    }

    @Test
    fun importDuplicateMnemonicActivatesExistingWallet() = runTest {
        val (manager, _) = createManager()
        val created = manager.createWallet("W1", "pin") as DomainResult.Success
        val mnemonic = (manager.exportMnemonic(created.data.walletInfo.id, "pin") as DomainResult.Success).data

        val dup = manager.importFromMnemonic(mnemonic, "W2", "pin2")
        assertIs<DomainResult.Success<*>>(dup, "Importing duplicate mnemonic should activate existing wallet")
        // The active wallet should now be the existing one
        val active = manager.getActiveWallet()
        assertNotNull(active)
        assertEquals(created.data.walletInfo.id, active.id)
    }

    // ── Export Mnemonic ─────────────────────────────────────────────

    @Test
    fun exportMnemonicWithCorrectPinReturnsOriginal() = runTest {
        val (manager, _) = createManager()
        val created = manager.createWallet("Export", "correctpin") as DomainResult.Success

        val export = manager.exportMnemonic(created.data.walletInfo.id, "correctpin")
        assertIs<DomainResult.Success<String>>(export)
        val words = (export as DomainResult.Success).data.split(" ")
        assertEquals(12, words.size, "Exported mnemonic should have 12 words")
    }

    @Test
    fun exportMnemonicWithWrongPinFails() = runTest {
        val (manager, _) = createManager()
        val created = manager.createWallet("Export", "goodpin") as DomainResult.Success

        val export = manager.exportMnemonic(created.data.walletInfo.id, "wrongpin")
        assertIs<DomainResult.Error>(export, "Wrong PIN should fail to export")
    }

    // ── Unlock Wallet ───────────────────────────────────────────────

    @Test
    fun unlockWalletReturnsUnlockedAccounts() = runTest {
        val (manager, _) = createManager()
        val created = manager.createWallet("Unlock", "pin") as DomainResult.Success
        val walletId = created.data.walletInfo.id

        val unlocked = manager.unlockWallet(walletId, "pin")
        assertIs<DomainResult.Success<*>>(unlocked)
        val unlockedWallet = (unlocked as DomainResult.Success).data
        assertTrue(unlockedWallet.accounts.isNotEmpty(), "Should have unlocked accounts")
        unlockedWallet.accounts.forEach { acct ->
            assertTrue(acct.privateKey.isNotEmpty(), "Each account should have a private key")
        }
        // Clean up sensitive data
        unlockedWallet.clear()
    }

    @Test
    fun unlockWalletWithWrongPinFails() = runTest {
        val (manager, _) = createManager()
        val created = manager.createWallet("Unlock", "pin") as DomainResult.Success

        val result = manager.unlockWallet(created.data.walletInfo.id, "wrong")
        assertIs<DomainResult.Error>(result, "Wrong PIN should fail to unlock")
    }

    // ── Delete Wallet ───────────────────────────────────────────────

    @Test
    fun deleteWalletRemovesAllData() = runTest {
        val (manager, storage) = createManager()
        val created = manager.createWallet("Del", "pin") as DomainResult.Success
        val walletId = created.data.walletInfo.id

        // Wallet exists
        assertTrue(manager.getAllWallets().any { it.id == walletId })

        // Delete it
        val del = manager.deleteWallet(walletId)
        assertIs<DomainResult.Success<Unit>>(del)

        // Verify encrypted mnemonic is gone
        assertNull(storage.retrieve("enc_mnemonic_$walletId"), "Encrypted mnemonic should be deleted")

        // Wallet list should be empty (it was the only wallet)
        assertTrue(manager.getAllWallets().isEmpty(), "Wallet list should be empty after delete")
    }

    // ── PIN Verification ────────────────────────────────────────────

    @Test
    fun verifyPinReturnsTrueForCorrectPin() = runTest {
        val (manager, _) = createManager()
        val created = manager.createWallet("Pin", "mypin") as DomainResult.Success

        assertTrue(manager.verifyPin(created.data.walletInfo.id, "mypin"))
    }

    @Test
    fun verifyPinReturnsFalseForWrongPin() = runTest {
        val (manager, _) = createManager()
        val created = manager.createWallet("Pin", "mypin") as DomainResult.Success

        val result = manager.verifyPin(created.data.walletInfo.id, "wrongpin")
        assertEquals(false, result, "Wrong PIN should not verify")
    }

    // ── Security Invariants ─────────────────────────────────────────

    @Test
    fun privateKeyNeverStoredInPlaintext() = runTest {
        val (manager, storage) = createManager()
        val created = manager.createWallet("Sec", "pin") as DomainResult.Success

        // Unlock to get the private keys
        val unlocked = (manager.unlockWallet(created.data.walletInfo.id, "pin") as DomainResult.Success).data
        val privateKeys = unlocked.accounts.map { acct ->
            acct.privateKey.joinToString("") { "%02x".format(it) }
        }
        unlocked.clear()

        // Scan all stored values — none should contain raw private key hex
        storage.data.values.forEach { storedValue ->
            privateKeys.forEach { privKeyHex ->
                assertTrue(
                    privKeyHex !in storedValue,
                    "Private key should never appear in plaintext in storage"
                )
            }
        }
    }

    @Test
    fun getAllWalletsReturnsAllCreatedWallets() = runTest {
        val (manager, _) = createManager()
        manager.createWallet("W1", "p1")
        manager.createWallet("W2", "p2")
        manager.createWallet("W3", "p3")

        val all = manager.getAllWallets()
        assertEquals(3, all.size, "Should have 3 wallets")
    }
}
