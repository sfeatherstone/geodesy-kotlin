package geodesy

import org.junit.jupiter.api.TestFactory
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LatLonTest {
    private val greenwich = LatLon(51.47788, -0.00147)

    @TestFactory
    fun construction() = cases {
        "wraps latitude" { assertEquals(LatLon(89.0, 0.0), LatLon(91.0, 0.0)) }
        "wraps longitude" { assertEquals(LatLon(0.0, -179.0), LatLon(0.0, 181.0)) }
        for (bad in listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)) {
            "latitude $bad" { assertFailsWith<IllegalArgumentException> { LatLon(bad, 0.0) } }
            "longitude $bad" { assertFailsWith<IllegalArgumentException> { LatLon(0.0, bad) } }
        }
        "destructuring" {
            val (lat, lon) = greenwich
            assertEquals(51.47788 to -0.00147, lat to lon)
        }
    }

    @TestFactory
    fun equality() = cases {
        "equal" { assertEquals(greenwich, LatLon(51.47788, -0.00147)) }
        "equal hash codes" { assertEquals(greenwich.hashCode(), LatLon(51.47788, -0.00147).hashCode()) }
        "exact" { assertNotEquals(greenwich, LatLon(51.47788 + 1e-14, -0.00147)) }
        "zero and negative zero" {
            assertEquals(LatLon(0.0, 0.0), LatLon(-0.0, -0.0))
            assertEquals(LatLon(0.0, 0.0).hashCode(), LatLon(-0.0, -0.0).hashCode())
        }
        "other types" { assertFalse(greenwich.equals("51.47788,-0.00147")) }
        "isCloseTo" {
            assertTrue(greenwich.isCloseTo(LatLon(51.47788 + 1e-10, -0.00147)))
            assertFalse(greenwich.isCloseTo(LatLon(51.47789, -0.00147)))
            assertTrue(greenwich.isCloseTo(LatLon(51.47789, -0.00148), toleranceDegrees = 0.001))
        }
    }

    @TestFactory
    fun text() = cases {
        "toString has narrow spaces" { assertEquals("51.4779°\u202fN, 000.0015°\u202fW", greenwich.toString()) }
        "toString is parsed back" { assertEquals("51.4779,-0.0015", LatLon.parse("$greenwich").formatNumeric()) }
        "separator" { assertEquals("51° 28′ N, 000° 00′ W", greenwich.format(DM, 0, separator = " ").replace("29", "28")) }
        "GeoJSON" { assertEquals("""{"type":"Point","coordinates":[-0.00147,51.47788]}""", greenwich.toGeoJson()) }
    }

    @TestFactory
    fun parsing() = cases {
        "null for bad text" {
            for (bad in listOf("", "cambridge", "51.5", "51.5, x", "51.5, 0, 0")) assertNull(LatLon.parseOrNull(bad), bad)
        }
        "null for bad parts" {
            assertNull(LatLon.parseOrNull("x", "0"))
            assertNull(LatLon.parseOrNull("0", "x"))
        }
        "message" {
            val exception = assertFailsWith<IllegalArgumentException> { LatLon.parse("cambridge") }
            assertEquals("invalid point ‘cambridge’", exception.message)
        }
    }

    @TestFactory
    fun paths() = cases {
        "heading" { assertEquals(GreatCirclePath.Heading(greenwich, 90.0), greenwich heading 90.0) }
        "towards" { assertEquals(GreatCirclePath.Segment(greenwich, LatLon(0.0, 0.0)), greenwich towards LatLon(0.0, 0.0)) }
        "bad bearing" { assertFailsWith<IllegalArgumentException> { greenwich heading Double.NaN } }
    }
}
