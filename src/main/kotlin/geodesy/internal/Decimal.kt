package geodesy.internal

import kotlin.math.abs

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
            val number = Natural(mantissa ushr twos)
            if (e < 0) number.multiply(5, -e) else number.multiply(2, e)
            return Decimal(number.toString(), maxOf(0, -e))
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

/** A whole number of any size, which can only be multiplied. */
private class Natural(value: Long) {
    // in base 10^9, least significant first
    private val parts = mutableListOf(value % BASE, value / BASE)

    /** Multiplies by [factor]^[power], for a small factor. */
    fun multiply(factor: Int, power: Int) {
        // as many at once as will fit: products of two parts are less than 10^18, so can’t overflow
        var step = 1L
        repeat(power) {
            if (step * factor >= BASE) {
                multiply(step)
                step = 1
            }
            step *= factor
        }
        multiply(step)
    }

    private fun multiply(n: Long) {
        var carry = 0L
        for (i in parts.indices) {
            val product = parts[i] * n + carry
            parts[i] = product % BASE
            carry = product / BASE
        }
        if (carry > 0) parts += carry
    }

    override fun toString(): String =
        parts.asReversed().joinToString("") { it.toString().padStart(BASE_DIGITS, '0') }.trimStart('0')

    private companion object {
        const val BASE = 1_000_000_000L
        const val BASE_DIGITS = 9
    }
}
