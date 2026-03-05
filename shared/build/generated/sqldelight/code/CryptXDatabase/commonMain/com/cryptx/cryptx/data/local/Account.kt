package com.cryptx.cryptx.`data`.local

import kotlin.String

public data class Account(
  public val id: String,
  public val wallet_id: String,
  public val chain: String,
  public val address: String,
  public val derivation_path: String,
)
