package com.cryptx.cryptx.core.util

import platform.Foundation.NSDecimalNumber
import platform.Foundation.NSDecimalNumberHandler
import platform.Foundation.NSRoundingMode

/**
 * iOS actual implementation using NSDecimalNumber.
 */
actual object DecimalOps {

    private val handler = NSDecimalNumberHandler(
        roundingMode = NSRoundingMode.NSRoundPlain,
        scale = 18,
        raiseOnExactness = false,
        raiseOnOverflow = false,
        raiseOnUnderflow = false,
        raiseOnDivideByZero = false
    )

    private fun parse(s: String): NSDecimalNumber {
        val n = NSDecimalNumber(string = s)
        return if (n == NSDecimalNumber.notANumber()) NSDecimalNumber.zero else n
    }

    actual fun add(a: String, b: String): String {
        return parse(a).decimalNumberByAdding(parse(b), handler).stringValue
    }

    actual fun subtract(a: String, b: String): String {
        return parse(a).decimalNumberBySubtracting(parse(b), handler).stringValue
    }

    actual fun multiply(a: String, b: String): String {
        return parse(a).decimalNumberByMultiplyingBy(parse(b), handler).stringValue
    }

    actual fun divide(a: String, b: String, scale: Int): String {
        val divisor = parse(b)
        if (divisor.compare(NSDecimalNumber.zero) == 0L.toInt()) return "0"
        val divHandler = NSDecimalNumberHandler(
            roundingMode = NSRoundingMode.NSRoundPlain,
            scale = scale.toShort(),
            raiseOnExactness = false,
            raiseOnOverflow = false,
            raiseOnUnderflow = false,
            raiseOnDivideByZero = false
        )
        return parse(a).decimalNumberByDividingBy(divisor, divHandler).stringValue
    }

    actual fun compare(a: String, b: String): Int {
        return parse(a).compare(parse(b)).toInt()
    }

    actual fun format(value: String, decimalPlaces: Int): String {
        val roundHandler = NSDecimalNumberHandler(
            roundingMode = NSRoundingMode.NSRoundPlain,
            scale = decimalPlaces.toShort(),
            raiseOnExactness = false,
            raiseOnOverflow = false,
            raiseOnUnderflow = false,
            raiseOnDivideByZero = false
        )
        return parse(value)
            .decimalNumberByRoundingAccordingToBehavior(roundHandler)
            .stringValue
    }

    actual fun fromDouble(value: Double): String {
        return NSDecimalNumber(double = value).stringValue
    }

    actual fun toDouble(value: String): Double {
        return parse(value).doubleValue
    }
}
