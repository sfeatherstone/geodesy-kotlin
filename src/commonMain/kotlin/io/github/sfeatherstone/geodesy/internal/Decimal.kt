package io.github.sfeatherstone.geodesy.internal

import kotlin.math.abs
import kotlin.math.floor

/**
 * A decimal number of any precision, equal to [digits] / 10^[scale]. It has no sign, and [scale] is not negative.
 *
 * This is what is needed from Java’s `BigDecimal`, which other platforms don’t have.
 */
internal class Decimal private constructor(private val digits: String, private val scale: Int) {
    /** Rounds to exactly this number of decimals, with halves rounded up. */
    fun rounded(decimals: Int): Decimal {
        if (scale <= decimals) return Decimal(digits + "0".repeat(decimals - scale), decimals)
        val padded = digits.padStart(scale - decimals + 1, '0')
        val kept = padded.dropLast(scale - decimals)
        return Decimal(if (padded[kept.length] >= '5') increment(kept) else kept, decimals)
    }

    /** Drops trailing zeros after the decimal point, but leaves at least [minDecimals] decimals. */
    fun trimmed(minDecimals: Int): Decimal {
        val padded = digits.padStart(scale + 1, '0')
        val zeros = padded.length - padded.trimEnd('0').length
        val drop = minOf(zeros, scale - minDecimals).coerceAtLeast(0)
        return Decimal(padded.dropLast(drop), scale - drop)
    }

    /** The digits, without a decimal point, down to this number of decimals (or before the point if negative). */
    fun digitsTo(decimals: Int): String =
        if (scale <= decimals) digits + "0".repeat(decimals - scale) else digits.dropLast(scale - decimals)

    override fun toString(): String {
        val padded = digits.padStart(scale + 1, '0')
        val whole = padded.dropLast(scale).trimStart('0').ifEmpty { "0" }
        return if (scale == 0) whole else whole + "." + padded.takeLast(scale)
    }

    companion object {
        private const val MANTISSA_BITS = 52
        private const val EXPONENT_BIAS = 1075 // for a mantissa taken as a whole number

        /** The exact binary value of a finite number, without its sign: 0.1 is 0.1000000000000000055511151231257827… */
        fun exact(value: Double): Decimal {
            requireFinite(value, "number")
            val bits = abs(value).toBits()
            val biased = (bits ushr MANTISSA_BITS).toInt()
            val fraction = bits and ((1L shl MANTISSA_BITS) - 1)
            val mantissa = if (biased == 0) fraction else fraction or (1L shl MANTISSA_BITS)
            if (mantissa == 0L) return Decimal("0", 0)

            // value = m⋅2^e, and if e is negative that is m⋅5^-e / 10^-e
            val twos = mantissa.countTrailingZeroBits()
            val e = maxOf(biased, 1) - EXPONENT_BIAS + twos
            val digits = multiply((mantissa ushr twos).toDouble(), if (e < 0) 5 else 2, abs(e))
            return Decimal(digits, maxOf(0, -e))
        }

        /** A finite number as it is usually written, without its sign: 0.1 is 0.1. */
        fun shortest(value: Double): Decimal {
            requireFinite(value, "number")
            // such as 12.5, 1.0E10 or, in JavaScript, 12 and 1e+21
            val parts = abs(value).toString().split('e', 'E')
            val exponent = parts.getOrNull(1)?.toInt() ?: 0
            val fraction = parts[0].substringAfter('.', "")
            val digits = parts[0].substringBefore('.') + fraction
            val scale = fraction.length - exponent
            return Decimal(digits + "0".repeat(maxOf(0, -scale)), maxOf(0, scale))
        }

        private fun increment(digits: String): String {
            val rest = digits.trimEnd('9')
            val incremented = if (rest.isEmpty()) "1" else rest.dropLast(1) + (rest.last() + 1)
            return incremented + "0".repeat(digits.length - rest.length)
        }
    }
}

/**
 * The digits of [number]⋅[factor]^[power] exactly, for a whole number below 2^53 and a factor of 2 or 5.
 *
 * This uses doubles, which are exact for whole numbers up to 2^53, as `Long` is very slow in JavaScript.
 */
private fun multiply(number: Double, factor: Int, power: Int): String {
    // parts of 7 digits, least significant first: the number has up to 3, and each step below adds at most one more
    val parts = DoubleArray(4 + power / STEP_POWER)
    parts[0] = number % BASE
    parts[1] = floor(number / BASE) % BASE
    parts[2] = floor(number / BASE / BASE)
    var size = 3

    fun multiplyBy(n: Double) {
        var carry = 0.0
        for (i in 0..<size) {
            val product = parts[i] * n + carry // less than 10^14
            carry = floor(product / BASE)
            parts[i] = product - carry * BASE
        }
        if (carry > 0) parts[size++] = carry
    }

    var step = 1.0
    repeat(STEP_POWER) { step *= factor }
    repeat(power / STEP_POWER) { multiplyBy(step) }
    var rest = 1.0
    repeat(power % STEP_POWER) { rest *= factor }
    multiplyBy(rest)

    return buildString {
        for (i in size - 1 downTo 0) append(parts[i].toInt().toString().padStart(BASE_DIGITS, '0'))
    }.trimStart('0')
}

private const val BASE = 1e7
private const val BASE_DIGITS = 7
private const val STEP_POWER = 10 // 5^10 is less than BASE
