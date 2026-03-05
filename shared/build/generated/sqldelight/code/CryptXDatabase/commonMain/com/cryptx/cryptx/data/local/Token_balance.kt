package com.cryptx.cryptx.`data`.local

import kotlin.Long
import kotlin.String

public data class Token_balance(
  public val id: String,
  public val account_id: String,
  public val contract_address: String?,
  public val symbol: String,
  public val name: String,
  public val decimals: Long,
  public val balance: String,
  public val last_updated: Long,
)
