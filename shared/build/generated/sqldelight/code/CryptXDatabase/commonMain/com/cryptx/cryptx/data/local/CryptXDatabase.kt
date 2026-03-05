package com.cryptx.cryptx.`data`.local

import app.cash.sqldelight.Transacter
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import com.cryptx.cryptx.`data`.local.shared.newInstance
import com.cryptx.cryptx.`data`.local.shared.schema
import kotlin.Unit

public interface CryptXDatabase : Transacter {
  public val cryptXDatabaseQueries: CryptXDatabaseQueries

  public companion object {
    public val Schema: SqlSchema<QueryResult.Value<Unit>>
      get() = CryptXDatabase::class.schema

    public operator fun invoke(driver: SqlDriver): CryptXDatabase =
        CryptXDatabase::class.newInstance(driver)
  }
}
