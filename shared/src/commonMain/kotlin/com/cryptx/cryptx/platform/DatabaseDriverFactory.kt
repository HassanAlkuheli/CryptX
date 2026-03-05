package com.cryptx.cryptx.platform

/**
 * Platform-agnostic interface for database driver creation.
 * The implementation provides the platform-specific SQLDelight driver.
 */
interface DatabaseDriverFactory {
    /**
     * Create a SQLDelight SqlDriver.
     * On Android: uses Android SQLite driver (with optional SQLCipher encryption)
     * On iOS: uses Native SQLite driver
     * In tests: uses in-memory JVM JDBC driver
     */
    fun createDriver(): app.cash.sqldelight.db.SqlDriver
}
