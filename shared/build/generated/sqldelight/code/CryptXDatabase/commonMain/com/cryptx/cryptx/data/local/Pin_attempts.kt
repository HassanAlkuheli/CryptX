package com.cryptx.cryptx.`data`.local

import kotlin.Long
import kotlin.String

public data class Pin_attempts(
  public val wallet_id: String,
  public val failed_count: Long,
  public val last_attempt_at: Long,
  public val locked_until: Long,
)
