package io.github.sfeatherstone.geodesy.ellipsoidal

import io.github.sfeatherstone.geodesy.D
import io.github.sfeatherstone.geodesy.DM
import io.github.sfeatherstone.geodesy.DMS
import io.github.sfeatherstone.geodesy.LatLon
import io.github.sfeatherstone.geodesy.cases
import io.github.sfeatherstone.geodesy.toText
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GeodeticPointTest {
    @Test
    fun constructor() = cases {
        "@example" { assertEquals("51.4779°N, 000.0015°W +17.00m", GeodeticPoint(51.47788, -0.00147, 17.0).toText(D, 4, 2)) }
    }

    @Test
    fun parse() = cases {
        "@example p2" { assertEquals("51.4778°N, 000.0014°W", GeodeticPoint.parse("51°28′40″N, 000°00′05″W", 17.0).toText()) }
        "string lat, long d" { assertEquals("51.4779°N, 000.0015°W", GeodeticPoint.parse("51.47788", "-0.00147").toText()) }
        "string lat, long d, h" { assertEquals("51.4779°N, 000.0015°W +99m", GeodeticPoint.parse("51.47788", "-0.00147", height = 99.0).toText(D, 4, 0)) }
        "string lat, long dm" { assertEquals("51°28.67′N, 000°00.09′E", GeodeticPoint.parse("51°28.67′N, 000°00.09′E").toText(DM)) }
        "string lat, long dm, h" { assertEquals("51°28.67′N, 000°00.09′E +99m", GeodeticPoint.parse("51°28.67′N, 000°00.09′E", height = 99.0).toText(DM, 2, 0)) }
        "string lat, long dms" { assertEquals("51°28′40″N, 000°00′05″E", GeodeticPoint.parse("51°28′40″N, 000°00′05″E").toText(DMS)) }
        "string lat, long dms, h" { assertEquals("51°28′40″N, 000°00′05″E +99m", GeodeticPoint.parse("51°28′40″N, 000°00′05″E", height = 99.0).toText(DMS, 0, 0)) }
        "comma-separated" { assertEquals("51.4779°N, 000.0015°W", GeodeticPoint.parse("51.47788, -0.00147").toText()) }
        "comma-separated, h" { assertEquals("51.4779°N, 000.0015°W +99m", GeodeticPoint.parse("51.47788, -0.00147", 99.0).toText(D, 4, 0)) }
        "comma-separated, h-str" { assertEquals("51.4779°N, 000.0015°W +99m", GeodeticPoint.parse("51.47788, -0.00147", height = 99.0).toText(D, 4, 0)) }
    }

    @Test
    fun `parse fail`() = cases {
        "single arg str" { assertFailsWith<IllegalArgumentException> { GeodeticPoint.parse("London") } }
        "single arg str + h" { assertFailsWith<IllegalArgumentException> { GeodeticPoint.parse("London", 99.0) } }
        "invalid comma arg" { assertFailsWith<IllegalArgumentException> { GeodeticPoint.parse("London,UK") } }
        "invalid comma arg + h" { assertFailsWith<IllegalArgumentException> { GeodeticPoint.parse("London,UK", 99.0) } }
    }

    @Test
    fun `string formats`() = cases {
        "default" { assertEquals("01.0000°N, 002.0000°W", GeodeticPoint(1.0, -2.0).toText()) }
        "d" { assertEquals("01.0000°N, 002.0000°W", GeodeticPoint(1.0, -2.0).toText(D)) }
        "dm" { assertEquals("01°00.00′N, 002°00.00′W", GeodeticPoint(1.0, -2.0).toText(DM)) }
        "dms" { assertEquals("01°00′00″N, 002°00′00″W", GeodeticPoint(1.0, -2.0).toText(DMS)) }
        "d,6" { assertEquals("01.000000°N, 002.000000°W", GeodeticPoint(1.0, -2.0).toText(D, 6)) }
        "dm,4" { assertEquals("01°00.0000′N, 002°00.0000′W", GeodeticPoint(1.0, -2.0).toText(DM, 4)) }
        "dms,2" { assertEquals("01°00′00.00″N, 002°00′00.00″W", GeodeticPoint(1.0, -2.0).toText(DMS, 2)) }
        "d,6,2" { assertEquals("01.000000°N, 002.000000°W +0.00m", GeodeticPoint(1.0, -2.0).toText(D, 6, 2)) }
        "dm,4,2" { assertEquals("01°00.0000′N, 002°00.0000′W +0.00m", GeodeticPoint(1.0, -2.0).toText(DM, 4, 2)) }
        "dms,2,2" { assertEquals("01°00′00.00″N, 002°00′00.00″W +0.00m", GeodeticPoint(1.0, -2.0).toText(DMS, 2, 2)) }
        "d6+m" { assertEquals("01.000000°N, 002.000000°W +99.00m", GeodeticPoint(1.0, -2.0, 99.0).toText(D, 6, 2)) }
        "dm4+m" { assertEquals("01°00.0000′N, 002°00.0000′W +99.00m", GeodeticPoint(1.0, -2.0, 99.0).toText(DM, 4, 2)) }
        "dms2+m" { assertEquals("01°00′00.00″N, 002°00′00.00″W +99.00m", GeodeticPoint(1.0, -2.0, 99.0).toText(DMS, 2, 2)) }
        "d6-m" { assertEquals("01.000000°N, 002.000000°W -99.00m", GeodeticPoint(1.0, -2.0, -99.0).toText(D, 6, 2)) }
        "dm4-m" { assertEquals("01°00.0000′N, 002°00.0000′W -99.00m", GeodeticPoint(1.0, -2.0, -99.0).toText(DM, 4, 2)) }
        "dms2-m" { assertEquals("01°00′00.00″N, 002°00′00.00″W -99.00m", GeodeticPoint(1.0, -2.0, -99.0).toText(DMS, 2, 2)) }
        "n" { assertEquals("1.0000, -2.0000", GeodeticPoint(1.0, -2.0).formatNumeric()) }
        "n,6" { assertEquals("1.000000, -2.000000", GeodeticPoint(1.0, -2.0).formatNumeric(6)) }
        "n,6,0" { assertEquals("1.000000, -2.000000 +0m", GeodeticPoint(1.0, -2.0).formatNumeric(6, 0)) }
        "n,6,2" { assertEquals("1.000000, -2.000000 +0.00m", GeodeticPoint(1.0, -2.0).formatNumeric(6, 2)) }
        "n,6,2+h" { assertEquals("1.000000, -2.000000 +99.00m", GeodeticPoint(1.0, -2.0, 99.0).formatNumeric(6, 2)) }
        "n,6,2-h" { assertEquals("1.000000, -2.000000 -99.00m", GeodeticPoint(1.0, -2.0, -99.0).formatNumeric(6, 2)) }
    }

    @Test
    fun `getters setters`() = cases {
        val p = GeodeticPoint(51.47788, -0.00147, 99.0)
        "get lat" { assertEquals(51.47788, p.lat) }
        "get lon" { assertEquals(-0.00147, p.lon) }
        "get height" { assertEquals(99.0, p.height) }
    }

    @Test
    fun equality() = cases {
        val p1 = GeodeticPoint(51.47788, -0.00147)
        val p2 = GeodeticPoint(51.47788, -0.00147)
        "JS equals" { assertNotSame(p1, p2) }
        "LL equals" { assertTrue(p1 == p2) }
        "LL neq lat" { assertFalse(p1 == GeodeticPoint(0.0, -0.00147)) }
        "LL neq lon" { assertFalse(p1 == GeodeticPoint(51.47788, 0.0)) }
        "LL neq h" { assertFalse(p1 == GeodeticPoint(51.47788, -0.00147, 99.0)) }
    }

    @Test
    fun cartesian() = cases {
        val p = GeodeticPoint(45.0, 45.0)
        "toCartesian" { assertEquals("[3194419,3194419,4487348]", p.toCartesian().format()) }
        val c = Cartesian(3194419.0, 3194419.0, 4487348.0)
        "toLatLon" { assertEquals("45.0000°N, 045.0000°E", c.toGeodeticPoint().toText()) }
    }

    @Test
    fun `value semantics`() = cases {
        val p = GeodeticPoint(51.0, -1.0, 10.0, Datum.OSGB36)
        "equal hash codes" { assertEquals(p.hashCode(), GeodeticPoint(51.0, -1.0, 10.0, Datum.OSGB36).hashCode()) }
        "negative zero" {
            assertEquals(GeodeticPoint(0.0, 0.0), GeodeticPoint(-0.0, -0.0, -0.0))
            assertEquals(GeodeticPoint(0.0, 0.0).hashCode(), GeodeticPoint(-0.0, -0.0, -0.0).hashCode())
        }
        "not equal to other types" { assertNotEquals<Any>(GeodeticPoint(51.0, -1.0), LatLon(51.0, -1.0)) }
        "destructured" {
            val (lat, lon, height, datum) = p
            assertEquals(listOf(51.0, -1.0, 10.0, Datum.OSGB36), listOf(lat, lon, height, datum))
        }
        "copy" {
            assertEquals(p, p.copy())
            assertEquals(GeodeticPoint(52.0, -1.0, 10.0, Datum.OSGB36), p.copy(lat = 52.0))
        }
        "toString" { assertEquals("51.0000° N, 001.0000° W".replace(' ', '\u202f').replace(",\u202f", ", "), p.toString()) }
        "close" {
            assertTrue(p.isCloseTo(p.copy(lat = 51 + 1e-10, height = 10.00001)))
            assertTrue(p.isCloseTo(p.copy(lat = 51.001, height = 10.5), toleranceDegrees = 0.01, toleranceMetres = 1.0))
        }
        "not close" {
            assertFalse(p.isCloseTo(p.copy(lat = 51 + 1e-8)))
            assertFalse(p.isCloseTo(p.copy(height = 10.001)))
            assertFalse(p.isCloseTo(p.copy(datum = Datum.WGS84)))
        }
    }

    @Test
    fun `limits and conversions`() = cases {
        "wrapped" { assertEquals(GeodeticPoint(89.0, -1.0), GeodeticPoint(91.0, 359.0)) }
        "latitude not finite" { assertFailsWith<IllegalArgumentException> { GeodeticPoint(Double.NaN, 0.0) } }
        "longitude not finite" { assertFailsWith<IllegalArgumentException> { GeodeticPoint(0.0, Double.POSITIVE_INFINITY) } }
        "height not finite" { assertFailsWith<IllegalArgumentException> { GeodeticPoint(0.0, 0.0, Double.NaN) } }
        "parseOrNull" {
            assertEquals(GeodeticPoint(51.5, -1.5, 7.0, Datum.ED50), GeodeticPoint.parseOrNull("51.5, -1.5", 7.0, Datum.ED50))
            assertNull(GeodeticPoint.parseOrNull("London"))
        }
        "from LatLon" { assertEquals(GeodeticPoint(51.0, -1.0, 5.0, Datum.ED50), LatLon(51.0, -1.0).toGeodeticPoint(5.0, Datum.ED50)) }
        "to LatLon" { assertEquals(LatLon(51.0, -1.0), GeodeticPoint(51.0, -1.0, 5.0, Datum.ED50).toLatLon()) }
        "cartesian toString" { assertEquals("[1,2,3]", Cartesian(1.0, 2.0, 3.0).toString()) }
        "cartesian decimals" { assertEquals("[1.00,2.00,3.00]", Cartesian(1.0, 2.0, 3.0).format(2)) }
    }

    @Test
    fun `on the polar axis`() = cases {
        val b = Ellipsoid.WGS84.b
        "north pole" { assertTrue(GeodeticPoint(90.0, 0.0).isCloseTo(Cartesian(0.0, 0.0, b).toGeodeticPoint())) }
        "south pole" { assertTrue(GeodeticPoint(-90.0, 0.0).isCloseTo(Cartesian(0.0, 0.0, -b).toGeodeticPoint())) }
        "above north pole" { assertTrue(GeodeticPoint(90.0, 0.0, 100.0).isCloseTo(Cartesian(0.0, 0.0, b + 100).toGeodeticPoint())) }
        "below south pole" { assertTrue(GeodeticPoint(-90.0, 0.0, -100.0).isCloseTo(Cartesian(0.0, 0.0, -b + 100).toGeodeticPoint())) }
        "on equator" { assertTrue(GeodeticPoint(0.0, 90.0, 7.0).isCloseTo(Cartesian(0.0, Ellipsoid.WGS84.a + 7, 0.0).toGeodeticPoint())) }
    }

    @Test
    fun `to cartesian and back`() {
        val random = Random(1)
        repeat(2000) {
            val p = GeodeticPoint(
                random.nextDouble(-90.0, 90.0),
                random.nextDouble(-180.0, 180.0),
                random.nextDouble(-10_000.0, 100_000.0),
                Datum.entries.random(random),
            )
            // Bowring’s formula is accurate to a couple of micrometres
            assertTrue(p.isCloseTo(p.toCartesian().toGeodeticPoint(), toleranceDegrees = 2e-11, toleranceMetres = 1e-6), "$p")
        }
    }
}
