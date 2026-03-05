package com.cryptx.cryptx.`data`.local

import kotlin.Long
import kotlin.String

public data class Wallet(
  public val id: String,
  public val name: String,
  public val encrypted_mnemonic: String,
  public val encryption_salt: String,
  public val is_active: Long,
  public val created_at: Long,
)
