package io.github.sfeatherstone.geodesy.internal

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Compares [Decimal] with Java’s BigDecimal. */
class DecimalTest {
    private val random = Random(1)

    private val edges = listOf(
        0.0, -0.0, 0.5, 1.5, 2.5, 0.05, 0.95, 9.5, 99.995, 999999.9995, 1.005, 8.345, 0.1, 1e-10, 1e10, 1e21, 1e23,
        5e-324, 2.2250738585072014E-308, 2.225073858507201E-308, Double.MAX_VALUE, 9007199254740993.0, 123456789012345680.0,
    )
    private val anyDouble = generateSequence { Double.fromBits(random.nextLong()) }.filter { it.isFinite() }
    private val angles = generateSequence { random.nextDouble(-360.0, 360.0) }
    private val millimetres = generateSequence { random.nextInt(-9_999_999, 9_999_999) / 1000.0 }
    private val halves = generateSequence { random.nextInt(-999_999, 999_999) / 64.0 }

    private val values = edges + edges.map { -it } + anyDouble.take(5_000) + angles.take(50_000) +
        millimetres.take(50_000) + halves.take(50_000)

    private fun BigDecimal.trimmed(minDecimals: Int) =
        stripTrailingZeros().let { it.setScale(maxOf(it.scale(), minDecimals)).toPlainString() }

    @Test
    fun `toFixed matches BigDecimal`() = values.forEach {
        val decimals = random.nextInt(0, 16)
        val digits = BigDecimal(abs(it)).setScale(decimals, RoundingMode.HALF_UP).toPlainString()
        assertEquals(if (it < 0) "-$digits" else digits, it.toFixed(decimals), "$it to $decimals")
    }

    @Test
    fun `toTrimmed matches BigDecimal`() = values.forEach {
        val max = random.nextInt(0, 21)
        val min = random.nextInt(0, max + 1)
        val expected = BigDecimal(it.toString()).setScale(max, RoundingMode.HALF_UP).trimmed(min)
        assertEquals(expected, it.toTrimmed(min, max), "$it to $min..$max")
    }

    @Test
    fun `truncatedDigits matches BigDecimal`() = values.map(::abs).forEach {
        val decimals = random.nextInt(-4, 8)
        val digits = BigDecimal(it.toString()).movePointRight(decimals).toBigInteger().toString()
        val expected = digits.padStart(5 + decimals, '0').takeLast(5 + decimals)
        assertEquals(expected, it.truncatedDigits(5, decimals), "$it to $decimals")
    }

    @Test
    fun `exact values`() = values.forEach {
        val exact = BigDecimal(abs(it))
        assertEquals(exact.trimmed(0), Decimal.exact(it).trimmed(0).toString())
    }

    @Test
    fun `not finite`() {
        for (value in listOf(Double.NaN, Double.POSITIVE_INFINITY)) {
            assertFailsWith<IllegalArgumentException> { Decimal.exact(value) }
            assertFailsWith<IllegalArgumentException> { Decimal.shortest(value) }
        }
    }
}
