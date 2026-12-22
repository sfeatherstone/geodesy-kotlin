package geodesy.internal

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.PI
import kotlin.math.abs

/** Difference between 1 and the next larger double. */
internal const val EPSILON: Double = 2.220446049250313E-16

// Not kotlin/java's own conversions: the order of operations affects the last bit of the result.
internal fun Double.toRadians(): Double = this * PI / 180

internal fun Double.toDegrees(): Double = this * 180 / PI

/**
 * Formats with a fixed number of decimals, rounding the exact binary value half away from zero.
 *
 * `String.format` is not used, as it rounds the shortest decimal representation instead (so 1.005
 * would give 1.01, though the double is below 1.005), and depends on the default locale.
 */
internal fun Double.toFixed(decimals: Int): String {
    require(decimals >= 0) { "invalid number of decimals ‘$decimals’" }
    if (!isFinite()) return toString()
    val digits = BigDecimal(abs(this)).setScale(decimals, RoundingMode.HALF_UP).toPlainString()
    return if (this < 0) "-$digits" else digits
}

/** Rounds to a fixed number of decimals, as [toFixed]. */
internal fun Double.roundTo(decimals: Int): Double = toFixed(decimals).toDouble()

/** Formats without trailing zeros, but with at least [minDecimals] and at most [maxDecimals] decimals. */
internal fun Double.toTrimmed(minDecimals: Int, maxDecimals: Int): String {
    val stripped = BigDecimal(toString()).setScale(maxDecimals, RoundingMode.HALF_UP).stripTrailingZeros()
    return stripped.setScale(maxOf(stripped.scale(), minDecimals)).toPlainString()
}

private val decimalNumber = Regex("""[+-]?(\d+\.?\d*|\.\d+)([eE][+-]?\d+)?""")

/** Parses a plain decimal number; unlike [toDoubleOrNull], does not accept ‘NaN’, ‘1f’, ‘0x1p3’ and so on. */
internal fun String.toDecimalOrNull(): Double? =
    trim().takeIf(decimalNumber::matches)?.toDouble()?.takeIf(Double::isFinite)

/**
 * The digits of a positive number, from [integerDigits] before the decimal point (without any above that) to [decimals]
 * after it, or before it if negative. These are truncated, not rounded: 12345.678 with 4 and 2 gives 234567.
 *
 * This works on the decimal digits, as dividing by powers of ten can give a number just below the right one.
 */
internal fun Double.truncatedDigits(integerDigits: Int, decimals: Int): String {
    val digits = BigDecimal(toString()).movePointRight(decimals).toBigInteger().toString()
    val width = integerDigits + decimals
    return digits.padStart(width, '0').takeLast(width)
}

/** Left-pads the integer part of a formatted number with zeros. */
internal fun String.padInteger(width: Int): String = padStart(width + length - substringBefore('.').length, '0')

internal inline fun <T> parsing(description: String, text: String, parse: () -> T?): T =
    requireNotNull(parse()) { "invalid $description ‘$text’" }

internal fun requireFinite(value: Double, name: String) {
    require(value.isFinite()) { "invalid $name ‘$value’" }
}
