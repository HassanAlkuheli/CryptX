package com.cryptx.cryptx.`data`.local

import kotlin.Long
import kotlin.String

public data class Price_cache(
  public val symbol: String,
  public val usd_price: String,
  public val change_24h: String?,
  public val last_updated: Long,
)
