package geodesy.internal

import geodesy.cases
import org.junit.jupiter.api.TestFactory
import kotlin.math.PI
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class NumbersTest {
    // expected values are from JavaScript's Number.prototype.toFixed()
    @TestFactory
    fun toFixed() = cases {
        "rounds the binary value, which is below 1.005" { assertEquals("1.00", 1.005.toFixed(2)) }
        "rounds the binary value, which is above 8.345" { assertEquals("8.35", 8.345.toFixed(2)) }
        "exact halves round away from zero" {
            assertEquals(listOf("1", "3", "-3"), listOf(0.5, 2.5, -2.5).map { it.toFixed(0) })
        }
        "keeps the sign of small negative numbers" { assertEquals("-0.0000", (-0.00001).toFixed(4)) }
        "negative zero has no sign" { assertEquals("0.0", (-0.0).toFixed(1)) }
        "pads with zeros" { assertEquals("1.500", 1.5.toFixed(3)) }
        "does not use an exponent" { assertEquals("123456789012.0", 123456789012.0.toFixed(1)) }
        "not finite" { assertEquals("NaN", Double.NaN.toFixed(2)) }
        "negative decimals" { assertFailsWith<IllegalArgumentException> { 1.0.toFixed(-1) } }
    }

    @TestFactory
    fun toTrimmed() = cases {
        "drops trailing zeros" { assertEquals("2010.4559", 2010.4559.toTrimmed(1, 20)) }
        "keeps minimum decimals" { assertEquals("2012.0", 2012.0.toTrimmed(1, 20)) }
        "limits maximum decimals" { assertEquals("651409.903", 651409.9031.toTrimmed(0, 3)) }
        "whole numbers ending in zero" { assertEquals("400000", 400000.0.toTrimmed(0, 3)) }
        "zero" { assertEquals("0", 0.0.toTrimmed(0, 3)) }
    }

    @TestFactory
    fun truncatedDigits() = cases {
        "drops higher digits" { assertEquals("234567", 12345.678.truncatedDigits(4, 2)) }
        "drops integer digits" { assertEquals("12", 12999.0.truncatedDigits(5, -3)) }
        "pads with zeros" { assertEquals("00012", 1.2.truncatedDigits(4, 1)) }
        "not below the right number" { assertEquals("3", 0.3.truncatedDigits(0, 1)) } // 0.3 / 0.1 is 2.9999999999999996
        "very small" { assertEquals("00000", 1e-10.truncatedDigits(5, 0)) }
    }

    @TestFactory
    fun toDecimalOrNull() = cases {
        for ((text, value) in listOf("1" to 1.0, " -1.5 " to -1.5, "+.5" to 0.5, "5." to 5.0, "1e3" to 1000.0)) {
            "‘$text’" { assertEquals(value, text.toDecimalOrNull()) }
        }
        for (text in listOf("", " ", ".", "NaN", "Infinity", "1f", "1d", "0x1p3", "1,5", "1e999", "1 2")) {
            "‘$text’ is not a number" { assertNull(text.toDecimalOrNull()) }
        }
    }

    @TestFactory
    fun other() = cases {
        "radians" { assertEquals(PI, 180.0.toRadians()) }
        "degrees" { assertEquals(180.0, PI.toDegrees()) }
        "padInteger" { assertEquals("007.25", "7.25".padInteger(3)) }
        "padInteger leaves long numbers" { assertEquals("1234", "1234".padInteger(3)) }
        "roundTo" { assertEquals(1.235, 1.23456.roundTo(3)) }
    }
}
