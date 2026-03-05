package com.cryptx.cryptx.`data`.local

import app.cash.sqldelight.Query
import app.cash.sqldelight.TransacterImpl
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import kotlin.Any
import kotlin.Long
import kotlin.String

public class CryptXDatabaseQueries(
  driver: SqlDriver,
) : TransacterImpl(driver) {
  public fun <T : Any> getActiveWallet(mapper: (
    id: String,
    name: String,
    encrypted_mnemonic: String,
    encryption_salt: String,
    is_active: Long,
    created_at: Long,
  ) -> T): Query<T> = Query(-2_053_528_164, arrayOf("wallet"), driver, "CryptXDatabase.sq",
      "getActiveWallet",
      "SELECT wallet.id, wallet.name, wallet.encrypted_mnemonic, wallet.encryption_salt, wallet.is_active, wallet.created_at FROM wallet WHERE is_active = 1 LIMIT 1") {
      cursor ->
    mapper(
      cursor.getString(0)!!,
      cursor.getString(1)!!,
      cursor.getString(2)!!,
      cursor.getString(3)!!,
      cursor.getLong(4)!!,
      cursor.getLong(5)!!
    )
  }

  public fun getActiveWallet(): Query<Wallet> = getActiveWallet { id, name, encrypted_mnemonic,
      encryption_salt, is_active, created_at ->
    Wallet(
      id,
      name,
      encrypted_mnemonic,
      encryption_salt,
      is_active,
      created_at
    )
  }

  public fun <T : Any> getAllWallets(mapper: (
    id: String,
    name: String,
    encrypted_mnemonic: String,
    encryption_salt: String,
    is_active: Long,
    created_at: Long,
  ) -> T): Query<T> = Query(316_260_598, arrayOf("wallet"), driver, "CryptXDatabase.sq",
      "getAllWallets",
      "SELECT wallet.id, wallet.name, wallet.encrypted_mnemonic, wallet.encryption_salt, wallet.is_active, wallet.created_at FROM wallet ORDER BY created_at DESC") {
      cursor ->
    mapper(
      cursor.getString(0)!!,
      cursor.getString(1)!!,
      cursor.getString(2)!!,
      cursor.getString(3)!!,
      cursor.getLong(4)!!,
      cursor.getLong(5)!!
    )
  }

  public fun getAllWallets(): Query<Wallet> = getAllWallets { id, name, encrypted_mnemonic,
      encryption_salt, is_active, created_at ->
    Wallet(
      id,
      name,
      encrypted_mnemonic,
      encryption_salt,
      is_active,
      created_at
    )
  }

  public fun <T : Any> getWalletById(id: String, mapper: (
    id: String,
    name: String,
    encrypted_mnemonic: String,
    encryption_salt: String,
    is_active: Long,
    created_at: Long,
  ) -> T): Query<T> = GetWalletByIdQuery(id) { cursor ->
    mapper(
      cursor.getString(0)!!,
      cursor.getString(1)!!,
      cursor.getString(2)!!,
      cursor.getString(3)!!,
      cursor.getLong(4)!!,
      cursor.getLong(5)!!
    )
  }

  public fun getWalletById(id: String): Query<Wallet> = getWalletById(id) { id_, name,
      encrypted_mnemonic, encryption_salt, is_active, created_at ->
    Wallet(
      id_,
      name,
      encrypted_mnemonic,
      encryption_salt,
      is_active,
      created_at
    )
  }

  public fun <T : Any> getAccountsByWalletId(wallet_id: String, mapper: (
    id: String,
    wallet_id: String,
    chain: String,
    address: String,
    derivation_path: String,
  ) -> T): Query<T> = GetAccountsByWalletIdQuery(wallet_id) { cursor ->
    mapper(
      cursor.getString(0)!!,
      cursor.getString(1)!!,
      cursor.getString(2)!!,
      cursor.getString(3)!!,
      cursor.getString(4)!!
    )
  }

  public fun getAccountsByWalletId(wallet_id: String): Query<Account> =
      getAccountsByWalletId(wallet_id) { id, wallet_id_, chain, address, derivation_path ->
    Account(
      id,
      wallet_id_,
      chain,
      address,
      derivation_path
    )
  }

  public fun <T : Any> getAccountByChain(
    wallet_id: String,
    chain: String,
    mapper: (
      id: String,
      wallet_id: String,
      chain: String,
      address: String,
      derivation_path: String,
    ) -> T,
  ): Query<T> = GetAccountByChainQuery(wallet_id, chain) { cursor ->
    mapper(
      cursor.getString(0)!!,
      cursor.getString(1)!!,
      cursor.getString(2)!!,
      cursor.getString(3)!!,
      cursor.getString(4)!!
    )
  }

  public fun getAccountByChain(wallet_id: String, chain: String): Query<Account> =
      getAccountByChain(wallet_id, chain) { id, wallet_id_, chain_, address, derivation_path ->
    Account(
      id,
      wallet_id_,
      chain_,
      address,
      derivation_path
    )
  }

  public fun <T : Any> getTransactionsByWallet(
    wallet_id: String,
    `value`: Long,
    mapper: (
      id: String,
      wallet_id: String,
      chain: String,
      from_address: String,
      to_address: String,
      amount: String,
      fee: String?,
      tx_hash: String?,
      status: String,
      timestamp: Long,
      block_number: Long?,
    ) -> T,
  ): Query<T> = GetTransactionsByWalletQuery(wallet_id, value) { cursor ->
    mapper(
      cursor.getString(0)!!,
      cursor.getString(1)!!,
      cursor.getString(2)!!,
      cursor.getString(3)!!,
      cursor.getString(4)!!,
      cursor.getString(5)!!,
      cursor.getString(6),
      cursor.getString(7),
      cursor.getString(8)!!,
      cursor.getLong(9)!!,
      cursor.getLong(10)
    )
  }

  public fun getTransactionsByWallet(wallet_id: String, value_: Long): Query<Transaction_record> =
      getTransactionsByWallet(wallet_id, value_) { id, wallet_id_, chain, from_address, to_address,
      amount, fee, tx_hash, status, timestamp, block_number ->
    Transaction_record(
      id,
      wallet_id_,
      chain,
      from_address,
      to_address,
      amount,
      fee,
      tx_hash,
      status,
      timestamp,
      block_number
    )
  }

  public fun <T : Any> getTransactionByHash(tx_hash: String?, mapper: (
    id: String,
    wallet_id: String,
    chain: String,
    from_address: String,
    to_address: String,
    amount: String,
    fee: String?,
    tx_hash: String?,
    status: String,
    timestamp: Long,
    block_number: Long?,
  ) -> T): Query<T> = GetTransactionByHashQuery(tx_hash) { cursor ->
    mapper(
      cursor.getString(0)!!,
      cursor.getString(1)!!,
      cursor.getString(2)!!,
      cursor.getString(3)!!,
      cursor.getString(4)!!,
      cursor.getString(5)!!,
      cursor.getString(6),
      cursor.getString(7),
      cursor.getString(8)!!,
      cursor.getLong(9)!!,
      cursor.getLong(10)
    )
  }

  public fun getTransactionByHash(tx_hash: String?): Query<Transaction_record> =
      getTransactionByHash(tx_hash) { id, wallet_id, chain, from_address, to_address, amount, fee,
      tx_hash_, status, timestamp, block_number ->
    Transaction_record(
      id,
      wallet_id,
      chain,
      from_address,
      to_address,
      amount,
      fee,
      tx_hash_,
      status,
      timestamp,
      block_number
    )
  }

  public fun <T : Any> getTokenBalancesByAccount(account_id: String, mapper: (
    id: String,
    account_id: String,
    contract_address: String?,
    symbol: String,
    name: String,
    decimals: Long,
    balance: String,
    last_updated: Long,
  ) -> T): Query<T> = GetTokenBalancesByAccountQuery(account_id) { cursor ->
    mapper(
      cursor.getString(0)!!,
      cursor.getString(1)!!,
      cursor.getString(2),
      cursor.getString(3)!!,
      cursor.getString(4)!!,
      cursor.getLong(5)!!,
      cursor.getString(6)!!,
      cursor.getLong(7)!!
    )
  }

  public fun getTokenBalancesByAccount(account_id: String): Query<Token_balance> =
      getTokenBalancesByAccount(account_id) { id, account_id_, contract_address, symbol, name,
      decimals, balance, last_updated ->
    Token_balance(
      id,
      account_id_,
      contract_address,
      symbol,
      name,
      decimals,
      balance,
      last_updated
    )
  }

  public fun <T : Any> getCachedPrice(symbol: String, mapper: (
    symbol: String,
    usd_price: String,
    change_24h: String?,
    last_updated: Long,
  ) -> T): Query<T> = GetCachedPriceQuery(symbol) { cursor ->
    mapper(
      cursor.getString(0)!!,
      cursor.getString(1)!!,
      cursor.getString(2),
      cursor.getLong(3)!!
    )
  }

  public fun getCachedPrice(symbol: String): Query<Price_cache> = getCachedPrice(symbol) { symbol_,
      usd_price, change_24h, last_updated ->
    Price_cache(
      symbol_,
      usd_price,
      change_24h,
      last_updated
    )
  }

  public fun <T : Any> getAllCachedPrices(mapper: (
    symbol: String,
    usd_price: String,
    change_24h: String?,
    last_updated: Long,
  ) -> T): Query<T> = Query(232_335_408, arrayOf("price_cache"), driver, "CryptXDatabase.sq",
      "getAllCachedPrices",
      "SELECT price_cache.symbol, price_cache.usd_price, price_cache.change_24h, price_cache.last_updated FROM price_cache") {
      cursor ->
    mapper(
      cursor.getString(0)!!,
      cursor.getString(1)!!,
      cursor.getString(2),
      cursor.getLong(3)!!
    )
  }

  public fun getAllCachedPrices(): Query<Price_cache> = getAllCachedPrices { symbol, usd_price,
      change_24h, last_updated ->
    Price_cache(
      symbol,
      usd_price,
      change_24h,
      last_updated
    )
  }

  public fun <T : Any> getPinAttempts(wallet_id: String, mapper: (
    wallet_id: String,
    failed_count: Long,
    last_attempt_at: Long,
    locked_until: Long,
  ) -> T): Query<T> = GetPinAttemptsQuery(wallet_id) { cursor ->
    mapper(
      cursor.getString(0)!!,
      cursor.getLong(1)!!,
      cursor.getLong(2)!!,
      cursor.getLong(3)!!
    )
  }

  public fun getPinAttempts(wallet_id: String): Query<Pin_attempts> = getPinAttempts(wallet_id) {
      wallet_id_, failed_count, last_attempt_at, locked_until ->
    Pin_attempts(
      wallet_id_,
      failed_count,
      last_attempt_at,
      locked_until
    )
  }

  public fun insertWallet(
    id: String,
    name: String,
    encrypted_mnemonic: String,
    encryption_salt: String,
    is_active: Long,
    created_at: Long,
  ) {
    driver.execute(-1_011_398_421, """
        |INSERT INTO wallet(id, name, encrypted_mnemonic, encryption_salt, is_active, created_at)
        |VALUES (?, ?, ?, ?, ?, ?)
        """.trimMargin(), 6) {
          bindString(0, id)
          bindString(1, name)
          bindString(2, encrypted_mnemonic)
          bindString(3, encryption_salt)
          bindLong(4, is_active)
          bindLong(5, created_at)
        }
    notifyQueries(-1_011_398_421) { emit ->
      emit("wallet")
    }
  }

  public fun setActiveWallet(id: String) {
    driver.execute(-1_142_775_640,
        """UPDATE wallet SET is_active = CASE WHEN id = ? THEN 1 ELSE 0 END""", 1) {
          bindString(0, id)
        }
    notifyQueries(-1_142_775_640) { emit ->
      emit("wallet")
    }
  }

  public fun deleteWallet(id: String) {
    driver.execute(1_769_442_909, """DELETE FROM wallet WHERE id = ?""", 1) {
          bindString(0, id)
        }
    notifyQueries(1_769_442_909) { emit ->
      emit("account")
      emit("pin_attempts")
      emit("transaction_record")
      emit("wallet")
    }
  }

  public fun insertAccount(
    id: String,
    wallet_id: String,
    chain: String,
    address: String,
    derivation_path: String,
  ) {
    driver.execute(710_226_811, """
        |INSERT INTO account(id, wallet_id, chain, address, derivation_path)
        |VALUES (?, ?, ?, ?, ?)
        """.trimMargin(), 5) {
          bindString(0, id)
          bindString(1, wallet_id)
          bindString(2, chain)
          bindString(3, address)
          bindString(4, derivation_path)
        }
    notifyQueries(710_226_811) { emit ->
      emit("account")
    }
  }

  public fun deleteAccountsByWalletId(wallet_id: String) {
    driver.execute(719_626_581, """DELETE FROM account WHERE wallet_id = ?""", 1) {
          bindString(0, wallet_id)
        }
    notifyQueries(719_626_581) { emit ->
      emit("account")
      emit("token_balance")
    }
  }

  public fun insertTransaction(
    id: String,
    wallet_id: String,
    chain: String,
    from_address: String,
    to_address: String,
    amount: String,
    fee: String?,
    tx_hash: String?,
    status: String,
    timestamp: Long,
    block_number: Long?,
  ) {
    driver.execute(426_845_484, """
        |INSERT INTO transaction_record(id, wallet_id, chain, from_address, to_address, amount, fee, tx_hash, status, timestamp, block_number)
        |VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """.trimMargin(), 11) {
          bindString(0, id)
          bindString(1, wallet_id)
          bindString(2, chain)
          bindString(3, from_address)
          bindString(4, to_address)
          bindString(5, amount)
          bindString(6, fee)
          bindString(7, tx_hash)
          bindString(8, status)
          bindLong(9, timestamp)
          bindLong(10, block_number)
        }
    notifyQueries(426_845_484) { emit ->
      emit("transaction_record")
    }
  }

  public fun updateTransactionStatus(
    status: String,
    block_number: Long?,
    id: String,
  ) {
    driver.execute(-1_246_774_226,
        """UPDATE transaction_record SET status = ?, block_number = ? WHERE id = ?""", 3) {
          bindString(0, status)
          bindLong(1, block_number)
          bindString(2, id)
        }
    notifyQueries(-1_246_774_226) { emit ->
      emit("transaction_record")
    }
  }

  public fun upsertTokenBalance(
    id: String,
    account_id: String,
    contract_address: String?,
    symbol: String,
    name: String,
    decimals: Long,
    balance: String,
    last_updated: Long,
  ) {
    driver.execute(260_120_459, """
        |INSERT OR REPLACE INTO token_balance(id, account_id, contract_address, symbol, name, decimals, balance, last_updated)
        |VALUES (?, ?, ?, ?, ?, ?, ?, ?)
        """.trimMargin(), 8) {
          bindString(0, id)
          bindString(1, account_id)
          bindString(2, contract_address)
          bindString(3, symbol)
          bindString(4, name)
          bindLong(5, decimals)
          bindString(6, balance)
          bindLong(7, last_updated)
        }
    notifyQueries(260_120_459) { emit ->
      emit("token_balance")
    }
  }

  public fun upsertPrice(
    symbol: String,
    usd_price: String,
    change_24h: String?,
    last_updated: Long,
  ) {
    driver.execute(-243_099_295, """
        |INSERT OR REPLACE INTO price_cache(symbol, usd_price, change_24h, last_updated)
        |VALUES (?, ?, ?, ?)
        """.trimMargin(), 4) {
          bindString(0, symbol)
          bindString(1, usd_price)
          bindString(2, change_24h)
          bindLong(3, last_updated)
        }
    notifyQueries(-243_099_295) { emit ->
      emit("price_cache")
    }
  }

  public fun upsertPinAttempts(
    wallet_id: String,
    failed_count: Long,
    last_attempt_at: Long,
    locked_until: Long,
  ) {
    driver.execute(1_421_061_651, """
        |INSERT OR REPLACE INTO pin_attempts(wallet_id, failed_count, last_attempt_at, locked_until)
        |VALUES (?, ?, ?, ?)
        """.trimMargin(), 4) {
          bindString(0, wallet_id)
          bindLong(1, failed_count)
          bindLong(2, last_attempt_at)
          bindLong(3, locked_until)
        }
    notifyQueries(1_421_061_651) { emit ->
      emit("pin_attempts")
    }
  }

  public fun resetPinAttempts(wallet_id: String) {
    driver.execute(-94_205_051,
        """UPDATE pin_attempts SET failed_count = 0, locked_until = 0 WHERE wallet_id = ?""", 1) {
          bindString(0, wallet_id)
        }
    notifyQueries(-94_205_051) { emit ->
      emit("pin_attempts")
    }
  }

  private inner class GetWalletByIdQuery<out T : Any>(
    public val id: String,
    mapper: (SqlCursor) -> T,
  ) : Query<T>(mapper) {
    override fun addListener(listener: Query.Listener) {
      driver.addListener("wallet", listener = listener)
    }

    override fun removeListener(listener: Query.Listener) {
      driver.removeListener("wallet", listener = listener)
    }

    override fun <R> execute(mapper: (SqlCursor) -> QueryResult<R>): QueryResult<R> =
        driver.executeQuery(273_472_936,
        """SELECT wallet.id, wallet.name, wallet.encrypted_mnemonic, wallet.encryption_salt, wallet.is_active, wallet.created_at FROM wallet WHERE id = ?""",
        mapper, 1) {
      bindString(0, id)
    }

    override fun toString(): String = "CryptXDatabase.sq:getWalletById"
  }

  private inner class GetAccountsByWalletIdQuery<out T : Any>(
    public val wallet_id: String,
    mapper: (SqlCursor) -> T,
  ) : Query<T>(mapper) {
    override fun addListener(listener: Query.Listener) {
      driver.addListener("account", listener = listener)
    }

    override fun removeListener(listener: Query.Listener) {
      driver.removeListener("account", listener = listener)
    }

    override fun <R> execute(mapper: (SqlCursor) -> QueryResult<R>): QueryResult<R> =
        driver.executeQuery(1_580_183_086,
        """SELECT account.id, account.wallet_id, account.chain, account.address, account.derivation_path FROM account WHERE wallet_id = ?""",
        mapper, 1) {
      bindString(0, wallet_id)
    }

    override fun toString(): String = "CryptXDatabase.sq:getAccountsByWalletId"
  }

  private inner class GetAccountByChainQuery<out T : Any>(
    public val wallet_id: String,
    public val chain: String,
    mapper: (SqlCursor) -> T,
  ) : Query<T>(mapper) {
    override fun addListener(listener: Query.Listener) {
      driver.addListener("account", listener = listener)
    }

    override fun removeListener(listener: Query.Listener) {
      driver.removeListener("account", listener = listener)
    }

    override fun <R> execute(mapper: (SqlCursor) -> QueryResult<R>): QueryResult<R> =
        driver.executeQuery(855_941_498,
        """SELECT account.id, account.wallet_id, account.chain, account.address, account.derivation_path FROM account WHERE wallet_id = ? AND chain = ?""",
        mapper, 2) {
      bindString(0, wallet_id)
      bindString(1, chain)
    }

    override fun toString(): String = "CryptXDatabase.sq:getAccountByChain"
  }

  private inner class GetTransactionsByWalletQuery<out T : Any>(
    public val wallet_id: String,
    public val `value`: Long,
    mapper: (SqlCursor) -> T,
  ) : Query<T>(mapper) {
    override fun addListener(listener: Query.Listener) {
      driver.addListener("transaction_record", listener = listener)
    }

    override fun removeListener(listener: Query.Listener) {
      driver.removeListener("transaction_record", listener = listener)
    }

    override fun <R> execute(mapper: (SqlCursor) -> QueryResult<R>): QueryResult<R> =
        driver.executeQuery(-686_248_542,
        """SELECT transaction_record.id, transaction_record.wallet_id, transaction_record.chain, transaction_record.from_address, transaction_record.to_address, transaction_record.amount, transaction_record.fee, transaction_record.tx_hash, transaction_record.status, transaction_record.timestamp, transaction_record.block_number FROM transaction_record WHERE wallet_id = ? ORDER BY timestamp DESC LIMIT ?""",
        mapper, 2) {
      bindString(0, wallet_id)
      bindLong(1, value)
    }

    override fun toString(): String = "CryptXDatabase.sq:getTransactionsByWallet"
  }

  private inner class GetTransactionByHashQuery<out T : Any>(
    public val tx_hash: String?,
    mapper: (SqlCursor) -> T,
  ) : Query<T>(mapper) {
    override fun addListener(listener: Query.Listener) {
      driver.addListener("transaction_record", listener = listener)
    }

    override fun removeListener(listener: Query.Listener) {
      driver.removeListener("transaction_record", listener = listener)
    }

    override fun <R> execute(mapper: (SqlCursor) -> QueryResult<R>): QueryResult<R> =
        driver.executeQuery(null,
        """SELECT transaction_record.id, transaction_record.wallet_id, transaction_record.chain, transaction_record.from_address, transaction_record.to_address, transaction_record.amount, transaction_record.fee, transaction_record.tx_hash, transaction_record.status, transaction_record.timestamp, transaction_record.block_number FROM transaction_record WHERE tx_hash ${ if (tx_hash == null) "IS" else "=" } ?""",
        mapper, 1) {
      bindString(0, tx_hash)
    }

    override fun toString(): String = "CryptXDatabase.sq:getTransactionByHash"
  }

  private inner class GetTokenBalancesByAccountQuery<out T : Any>(
    public val account_id: String,
    mapper: (SqlCursor) -> T,
  ) : Query<T>(mapper) {
    override fun addListener(listener: Query.Listener) {
      driver.addListener("token_balance", listener = listener)
    }

    override fun removeListener(listener: Query.Listener) {
      driver.removeListener("token_balance", listener = listener)
    }

    override fun <R> execute(mapper: (SqlCursor) -> QueryResult<R>): QueryResult<R> =
        driver.executeQuery(-2_116_823_997,
        """SELECT token_balance.id, token_balance.account_id, token_balance.contract_address, token_balance.symbol, token_balance.name, token_balance.decimals, token_balance.balance, token_balance.last_updated FROM token_balance WHERE account_id = ?""",
        mapper, 1) {
      bindString(0, account_id)
    }

    override fun toString(): String = "CryptXDatabase.sq:getTokenBalancesByAccount"
  }

  private inner class GetCachedPriceQuery<out T : Any>(
    public val symbol: String,
    mapper: (SqlCursor) -> T,
  ) : Query<T>(mapper) {
    override fun addListener(listener: Query.Listener) {
      driver.addListener("price_cache", listener = listener)
    }

    override fun removeListener(listener: Query.Listener) {
      driver.removeListener("price_cache", listener = listener)
    }

    override fun <R> execute(mapper: (SqlCursor) -> QueryResult<R>): QueryResult<R> =
        driver.executeQuery(1_727_614_634,
        """SELECT price_cache.symbol, price_cache.usd_price, price_cache.change_24h, price_cache.last_updated FROM price_cache WHERE symbol = ?""",
        mapper, 1) {
      bindString(0, symbol)
    }

    override fun toString(): String = "CryptXDatabase.sq:getCachedPrice"
  }

  private inner class GetPinAttemptsQuery<out T : Any>(
    public val wallet_id: String,
    mapper: (SqlCursor) -> T,
  ) : Query<T>(mapper) {
    override fun addListener(listener: Query.Listener) {
      driver.addListener("pin_attempts", listener = listener)
    }

    override fun removeListener(listener: Query.Listener) {
      driver.removeListener("pin_attempts", listener = listener)
    }

    override fun <R> execute(mapper: (SqlCursor) -> QueryResult<R>): QueryResult<R> =
        driver.executeQuery(1_517_658_462,
        """SELECT pin_attempts.wallet_id, pin_attempts.failed_count, pin_attempts.last_attempt_at, pin_attempts.locked_until FROM pin_attempts WHERE wallet_id = ?""",
        mapper, 1) {
      bindString(0, wallet_id)
    }

    override fun toString(): String = "CryptXDatabase.sq:getPinAttempts"
  }
}
