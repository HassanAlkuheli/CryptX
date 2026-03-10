package com.cryptx.cryptx.core.util

/**
 * Type alias representing a decimal number as a String.
 * Used for all financial values to avoid Double precision loss.
 *
 * Platform implementations use:
 * - JVM: java.math.BigDecimal
 * - iOS: NSDecimalNumber
 */
typealias BigDecimalString = String

/**
 * Platform-specific decimal arithmetic operations.
 * All inputs/outputs are plain String representations of decimal numbers.
 */
expect object DecimalOps {
    /** Add two decimal strings: a + b */
    fun add(a: String, b: String): String

    /** Subtract two decimal strings: a - b */
    fun subtract(a: String, b: String): String

    /** Multiply two decimal strings: a * b */
    fun multiply(a: String, b: String): String

    /** Divide a by b with the given scale (decimal places). */
    fun divide(a: String, b: String, scale: Int = 18): String

    /** Compare two decimal strings. Returns -1, 0, or 1. */
    fun compare(a: String, b: String): Int

    /** Format a decimal string to a fixed number of decimal places. */
    fun format(value: String, decimalPlaces: Int): String

    /** Convert a Double to a precise decimal string. */
    fun fromDouble(value: Double): String

    /** Convert to Double (for display / charting where precision loss is acceptable). */
    fun toDouble(value: String): Double
}

// ── Extension helpers ─────────────────────────────────────────────

/** a + b */
operator fun BigDecimalString.plus(other: BigDecimalString): BigDecimalString =
    DecimalOps.add(this, other)

/** Check if this decimal is less than another */
fun BigDecimalString.isLessThan(other: BigDecimalString): Boolean =
    DecimalOps.compare(this, other) < 0

/** Check if this decimal is greater than another */
fun BigDecimalString.isGreaterThan(other: BigDecimalString): Boolean =
    DecimalOps.compare(this, other) > 0

/** Multiply two BigDecimalStrings */
fun BigDecimalString.multiply(other: BigDecimalString): BigDecimalString =
    DecimalOps.multiply(this, other)

/** Subtract another BigDecimalString */
fun BigDecimalString.subtract(other: BigDecimalString): BigDecimalString =
    DecimalOps.subtract(this, other)

/** Format to specified decimal places */
fun BigDecimalString.formatDecimals(places: Int): BigDecimalString =
    DecimalOps.format(this, places)

/** Safe conversion to Double for charting/display */
fun BigDecimalString.toDisplayDouble(): Double =
    DecimalOps.toDouble(this)

/** Zero constant */
const val ZERO_DECIMAL: BigDecimalString = "0"
