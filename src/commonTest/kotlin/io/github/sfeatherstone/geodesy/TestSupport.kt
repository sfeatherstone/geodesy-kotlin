package io.github.sfeatherstone.geodesy

import io.github.sfeatherstone.geodesy.ellipsoidal.EllipsoidalPoint
import io.github.sfeatherstone.geodesy.internal.Decimal
import io.github.sfeatherstone.geodesy.internal.toFixed
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Short named tests, which all run even if some of them fail:
 *
 * ```
 * @Test
 * fun distance() = cases {
 *     "to Paris" { assertEquals(...) }
 * }
 * ```
 *
 * Tests ported from the JavaScript library keep their original names; see docs/test-mapping.md.
 */
fun cases(define: Cases.() -> Unit) {
    val tests = Cases().apply(define).tests
    assertTrue(tests.isNotEmpty(), "no cases")
    val failures = tests.mapNotNull { (name, test) ->
        try {
            test()
            null
        } catch (e: Throwable) {
            name to e
        }
    }
    if (failures.isNotEmpty()) {
        val details = failures.joinToString("\n") { (name, e) -> "‘$name’: ${e.message ?: e}" }
        throw AssertionError("${failures.size} of ${tests.size} cases failed:\n$details").apply {
            failures.forEach { (_, e) -> addSuppressed(e) } // for their stack traces
        }
    }
}

class Cases {
    val tests = mutableListOf<Pair<String, () -> Unit>>()

    operator fun String.invoke(test: () -> Unit) {
        tests += this to test
    }
}

val D = DmsFormat.DEGREES
val DM = DmsFormat.DEGREES_MINUTES
val DMS = DmsFormat.DEGREES_MINUTES_SECONDS

/** Bearings of the cardinal points. */
const val N = 0.0
const val E = 90.0
const val S = 180.0
const val W = 270.0

/** Area of a hemisphere of the default sphere. */
const val HEMISPHERE_AREA = 2 * PI * EARTH_RADIUS_METRES * EARTH_RADIUS_METRES

// Tests are easier without any separator between degrees, minutes and seconds.

fun toDms(degrees: Double, format: DmsFormat = D, decimals: Int = format.defaultDecimals) =
    Dms.format(degrees, format, decimals, separator = "")

fun toLat(degrees: Double, format: DmsFormat = D, decimals: Int = format.defaultDecimals) =
    Dms.formatLatitude(degrees, format, decimals, separator = "")

fun toLon(degrees: Double, format: DmsFormat = D, decimals: Int = format.defaultDecimals) =
    Dms.formatLongitude(degrees, format, decimals, separator = "")

fun toBrng(degrees: Double?, format: DmsFormat = D, decimals: Int = format.defaultDecimals) =
    Dms.formatBearing(degrees!!, format, decimals, separator = "")

fun LatLon.toText(format: DmsFormat = D, decimals: Int = format.defaultDecimals) =
    format(format, decimals, separator = "")

fun EllipsoidalPoint.toText(format: DmsFormat = D, decimals: Int = format.defaultDecimals, heightDecimals: Int? = null) =
    format(format, decimals, heightDecimals, separator = "")

/** As JavaScript's `toPrecision`: a number of significant digits, with an exponent if that is too few. */
fun Double.toPrecision(digits: Int): String {
    val (_, exponent) = significant(digits)
    return if (exponent in -6 until digits) toFixed(digits - 1 - exponent) else toExponential(digits - 1)
}

/** As JavaScript's `toExponential`. */
fun Double.toExponential(decimals: Int): String {
    val (digits, exponent) = significant(decimals + 1)
    val mantissa = if (decimals == 0) digits else digits.take(1) + "." + digits.drop(1)
    return (if (this < 0) "-" else "") + mantissa + "e" + (if (exponent < 0) "-" else "+") + abs(exponent)
}

/** The first [count] digits, rounded, and the power of ten of the first of them. */
private fun Double.significant(count: Int): Pair<String, Int> {
    require(this != 0.0)
    val text = Decimal.exact(this).toString()
    val digits = text.replace(".", "")
    val first = digits.indexOfFirst { it != '0' }
    val exponent = text.substringBefore('.').length - 1 - first
    val following = digits.drop(first).padEnd(count + 1, '0')
    val rounded = (following.take(count).toLong() + if (following[count] >= '5') 1 else 0).toString()
    return if (rounded.length > count) rounded.dropLast(1) to exponent + 1 else rounded to exponent
}
