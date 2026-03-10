package com.cryptx.cryptx.core.util

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Android/JVM actual implementation using java.math.BigDecimal.
 */
actual object DecimalOps {

    private val mc = MathContext.DECIMAL128

    actual fun add(a: String, b: String): String {
        return BigDecimal(a, mc).add(BigDecimal(b, mc)).stripTrailingZeros().toPlainString()
    }

    actual fun subtract(a: String, b: String): String {
        return BigDecimal(a, mc).subtract(BigDecimal(b, mc)).stripTrailingZeros().toPlainString()
    }

    actual fun multiply(a: String, b: String): String {
        return BigDecimal(a, mc).multiply(BigDecimal(b, mc)).stripTrailingZeros().toPlainString()
    }

    actual fun divide(a: String, b: String, scale: Int): String {
        val divisor = BigDecimal(b, mc)
        if (divisor.compareTo(BigDecimal.ZERO) == 0) return "0"
        return BigDecimal(a, mc)
            .divide(divisor, scale, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
    }

    actual fun compare(a: String, b: String): Int {
        return BigDecimal(a, mc).compareTo(BigDecimal(b, mc))
    }

    actual fun format(value: String, decimalPlaces: Int): String {
        return BigDecimal(value, mc)
            .setScale(decimalPlaces, RoundingMode.HALF_UP)
            .toPlainString()
    }

    actual fun fromDouble(value: Double): String {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
    }

    actual fun toDouble(value: String): Double {
        return try {
            BigDecimal(value, mc).toDouble()
        } catch (_: NumberFormatException) {
            0.0
        }
    }
}
