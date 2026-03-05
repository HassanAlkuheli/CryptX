package com.cryptx.cryptx.`data`.local

import kotlin.Long
import kotlin.String

public data class Transaction_record(
  public val id: String,
  public val wallet_id: String,
  public val chain: String,
  public val from_address: String,
  public val to_address: String,
  public val amount: String,
  public val fee: String?,
  public val tx_hash: String?,
  public val status: String,
  public val timestamp: Long,
  public val block_number: Long?,
)
