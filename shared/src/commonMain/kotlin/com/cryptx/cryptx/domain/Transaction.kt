package com.cryptx.cryptx.domain

import com.cryptx.cryptx.core.util.BigDecimalString

/** Transaction entity using BigDecimalString for precise amounts */
data class Transaction(
    val id: String,
    val from: String,
    val to: String,
    val amount: BigDecimalString,
    val symbol: String,
    val status: TransactionStatus
)

enum class TransactionStatus {
    PENDING,
    SUCCESS,
    FAILED
}