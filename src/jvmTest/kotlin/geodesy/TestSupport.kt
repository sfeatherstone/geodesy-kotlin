package geodesy

import geodesy.ellipsoidal.EllipsoidalPoint
import geodesy.internal.toFixed
import org.junit.jupiter.api.DynamicTest
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.PI

/**
 * Short named tests, for use with `@TestFactory`:
 *
 * ```
 * @TestFactory
 * fun distance() = cases {
 *     "to Paris" { assertEquals(...) }
 * }
 * ```
 *
 * Tests ported from the JavaScript library keep their original names; see docs/test-mapping.md.
 */
fun cases(define: Cases.() -> Unit): List<DynamicTest> = Cases().apply(define).tests

class Cases {
    val tests = mutableListOf<DynamicTest>()

    operator fun String.invoke(test: () -> Unit) {
        tests += DynamicTest.dynamicTest(this, test)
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
    val rounded = BigDecimal(this).round(MathContext(digits, RoundingMode.HALF_UP))
    val exponent = rounded.precision() - rounded.scale() - 1
    return if (exponent in -6 until digits) rounded.toPlainString() else toExponential(digits - 1)
}

/** As JavaScript's `toExponential`. */
fun Double.toExponential(decimals: Int): String {
    val rounded = BigDecimal(this).round(MathContext(decimals + 1, RoundingMode.HALF_UP))
    val exponent = rounded.precision() - rounded.scale() - 1
    val mantissa = rounded.scaleByPowerOfTen(-exponent).toDouble().toFixed(decimals)
    return mantissa + "e" + (if (exponent < 0) "-" else "+") + kotlin.math.abs(exponent)
}
