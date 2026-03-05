package com.cryptx.cryptx.`data`.local.shared

import app.cash.sqldelight.TransacterImpl
import app.cash.sqldelight.db.AfterVersion
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import com.cryptx.cryptx.`data`.local.CryptXDatabase
import com.cryptx.cryptx.`data`.local.CryptXDatabaseQueries
import kotlin.Long
import kotlin.Unit
import kotlin.reflect.KClass

internal val KClass<CryptXDatabase>.schema: SqlSchema<QueryResult.Value<Unit>>
  get() = CryptXDatabaseImpl.Schema

internal fun KClass<CryptXDatabase>.newInstance(driver: SqlDriver): CryptXDatabase =
    CryptXDatabaseImpl(driver)

private class CryptXDatabaseImpl(
  driver: SqlDriver,
) : TransacterImpl(driver), CryptXDatabase {
  override val cryptXDatabaseQueries: CryptXDatabaseQueries = CryptXDatabaseQueries(driver)

  public object Schema : SqlSchema<QueryResult.Value<Unit>> {
    override val version: Long
      get() = 1

    override fun create(driver: SqlDriver): QueryResult.Value<Unit> {
      driver.execute(null, """
          |CREATE TABLE wallet (
          |    id TEXT NOT NULL PRIMARY KEY,
          |    name TEXT NOT NULL,
          |    encrypted_mnemonic TEXT NOT NULL,
          |    encryption_salt TEXT NOT NULL,
          |    is_active INTEGER NOT NULL DEFAULT 0,
          |    created_at INTEGER NOT NULL
          |)
          """.trimMargin(), 0)
      driver.execute(null, """
          |CREATE TABLE account (
          |    id TEXT NOT NULL PRIMARY KEY,
          |    wallet_id TEXT NOT NULL,
          |    chain TEXT NOT NULL,
          |    address TEXT NOT NULL,
          |    derivation_path TEXT NOT NULL,
          |    FOREIGN KEY (wallet_id) REFERENCES wallet(id) ON DELETE CASCADE
          |)
          """.trimMargin(), 0)
      driver.execute(null, """
          |CREATE TABLE transaction_record (
          |    id TEXT NOT NULL PRIMARY KEY,
          |    wallet_id TEXT NOT NULL,
          |    chain TEXT NOT NULL,
          |    from_address TEXT NOT NULL,
          |    to_address TEXT NOT NULL,
          |    amount TEXT NOT NULL,
          |    fee TEXT,
          |    tx_hash TEXT,
          |    status TEXT NOT NULL DEFAULT 'PENDING',
          |    timestamp INTEGER NOT NULL,
          |    block_number INTEGER,
          |    FOREIGN KEY (wallet_id) REFERENCES wallet(id) ON DELETE CASCADE
          |)
          """.trimMargin(), 0)
      driver.execute(null, """
          |CREATE TABLE token_balance (
          |    id TEXT NOT NULL PRIMARY KEY,
          |    account_id TEXT NOT NULL,
          |    contract_address TEXT,
          |    symbol TEXT NOT NULL,
          |    name TEXT NOT NULL,
          |    decimals INTEGER NOT NULL,
          |    balance TEXT NOT NULL DEFAULT '0',
          |    last_updated INTEGER NOT NULL,
          |    FOREIGN KEY (account_id) REFERENCES account(id) ON DELETE CASCADE
          |)
          """.trimMargin(), 0)
      driver.execute(null, """
          |CREATE TABLE price_cache (
          |    symbol TEXT NOT NULL PRIMARY KEY,
          |    usd_price TEXT NOT NULL,
          |    change_24h TEXT,
          |    last_updated INTEGER NOT NULL
          |)
          """.trimMargin(), 0)
      driver.execute(null, """
          |CREATE TABLE pin_attempts (
          |    wallet_id TEXT NOT NULL PRIMARY KEY,
          |    failed_count INTEGER NOT NULL DEFAULT 0,
          |    last_attempt_at INTEGER NOT NULL DEFAULT 0,
          |    locked_until INTEGER NOT NULL DEFAULT 0,
          |    FOREIGN KEY (wallet_id) REFERENCES wallet(id) ON DELETE CASCADE
          |)
          """.trimMargin(), 0)
      return QueryResult.Unit
    }

    override fun migrate(
      driver: SqlDriver,
      oldVersion: Long,
      newVersion: Long,
      vararg callbacks: AfterVersion,
    ): QueryResult.Value<Unit> = QueryResult.Unit
  }
}
