package io.github.sfeatherstone.geodesy.ellipsoidal

import io.github.sfeatherstone.geodesy.D
import io.github.sfeatherstone.geodesy.DMS
import io.github.sfeatherstone.geodesy.cases
import io.github.sfeatherstone.geodesy.toText
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertTrue

class DatumTest {
    @Test
    fun examples() = cases {
        "constructor" { assertEquals("53.3444°N, 006.2577°W", GeodeticPoint(53.3444, -6.2577, 17.0, Datum.IRL_1975).toText()) }
        "ellipsoids" { assertContains(Ellipsoid.entries.map { it.name }, "Airy1830") }
        "datums" { assertContains(Datum.entries.map { it.name }, "OSGB36") }
        "parse" { assertEquals("51.4774°N, 000.0000°E", GeodeticPoint.parse("51.47736, 0.0000", 0.0, Datum.OSGB36).toText()) }
        "convertDatum" { assertEquals("51.4774°N, 000.0001°E", GeodeticPoint(51.47788, -0.00147).toDatum(Datum.OSGB36).toText()) }
        "Cartesian.toLatLon" { assertEquals("50.7971°N, 004.3612°E", Cartesian(4027893.924, 307041.993, 4919474.294).toGeodeticPoint().toDatum(Datum.OSGB36).toText()) }
    }

    @Test
    fun getter() = cases {
        "ellipsoid getter" { assertContains(Ellipsoid.entries, Ellipsoid.WGS84) }
    }

    @Test
    fun `convert datum – Greenwich`() = cases {
        val greenwichWGS84 = GeodeticPoint(51.47788, -0.00147) // default WGS84
        val greenwichOSGB36 = greenwichWGS84.toDatum(Datum.OSGB36)
        // greenwichOSGB36.height = 0;
        "convert WGS84 -> OSGB36" { assertEquals("51.477364°N, 000.000150°E", greenwichOSGB36.toText(D, 6)) } // TODO: huh? should be 0°E? out by c. 10 metres / 0.5″! am I missing something?
        "convert round-trip" { assertEquals("51.47788°N, 000.00147°W", greenwichOSGB36.toDatum(Datum.WGS84).toText(D, 5)) }
    }

    @Test
    fun `convert datum – Petroleum Operations Notices`() = cases {
        // https://www.gov.uk/guidance/oil-and-gas-petroleum-operations-notices#test-point-using-osgb-petroleum-transformation-parameters
        "convert WGS84 -> OSGB36" { assertEquals("52°59′58.719″N, 001°00′06.490″E +3.99m", GeodeticPoint(53.0, 1.0, 50.0).toDatum(Datum.OSGB36).toText(DMS, 3, 2)) }
        // https://www.gov.uk/guidance/oil-and-gas-petroleum-operations-notices#test-point-using-common-offshore-transformation-parameters
        "convert WGS84 -> ED50" { assertEquals("53°00′02.887″N, 001°00′05.101″E +2.72m", GeodeticPoint(53.0, 1.0, 50.0).toDatum(Datum.ED50).toText(DMS, 3, 2)) }
        "convert round-trip" { assertEquals("53.0000°N, 001.0000°E +50.0m", GeodeticPoint(53.0, 1.0, 50.0).toDatum(Datum.OSGB36).toDatum(Datum.ED50).toDatum(Datum.WGS84).toText(D, 4, 1)) }
    }

    @Test
    fun equality() = cases {
        val p1 = GeodeticPoint(51.47788, -0.00147, 1.0, Datum.WGS84)
        val p2 = GeodeticPoint(51.47788, -0.00147, 1.0, Datum.WGS84)
        "JS equals" { assertNotSame(p1, p2) }
        "LL equals" { assertTrue(p1 == p2) }
        "LL neq (lat)" { assertFalse(p1 == GeodeticPoint(0.0, -0.00147, 1.0, Datum.WGS84)) }
        "LL neq (lon)" { assertFalse(p1 == GeodeticPoint(51.47788, 0.0, 1.0, Datum.WGS84)) }
        "LL neq (height)" { assertFalse(p1 == GeodeticPoint(51.47788, -0.00147, 99.0, Datum.WGS84)) }
        "LL neq (datum)" { assertFalse(p1 == GeodeticPoint(51.47788, -0.00147, 1.0, Datum.IRL_1975)) }
    }

    @Test
    fun cartesian() = cases {
        val p = GeodeticPoint.parse("45N, 45E")
        "toCartesian" { assertEquals("[3194419,3194419,4487348]", p.toCartesian().format()) }
        val c = Cartesian(3194419.0, 3194419.0, 4487348.0)
        "toLatLon" { assertEquals("45.0000°N, 045.0000°E", c.toGeodeticPoint().toText()) }
    }

    @Test
    fun `custom datum`() = cases {
        val shifted = Datum("Shifted", Ellipsoid.WGS84, HelmertTransform(100.0, 200.0, 300.0))
        "to" { assertEquals(Cartesian(101.0, 202.0, 303.0, shifted), Cartesian(1.0, 2.0, 3.0).toDatum(shifted)) }
        "from" { assertEquals(Cartesian(1.0, 2.0, 3.0), Cartesian(101.0, 202.0, 303.0, shifted).toDatum(Datum.WGS84)) }
        "toString" { assertEquals("Shifted WGS84", "$shifted ${shifted.ellipsoid}") }
    }

    @Test
    fun `there and back`() = cases {
        for (from in Datum.entries) {
            for (to in Datum.entries) {
                "$from to $to" {
                    val p = GeodeticPoint(53.0, 1.0, 50.0, from)
                    val q = p.toDatum(to)
                    assertEquals(to, q.datum)
                    // reversing a transformation by negating its parameters is approximate
                    assertTrue(p.isCloseTo(q.toDatum(from), toleranceDegrees = 1e-6, toleranceMetres = 0.05))
                }
            }
        }
    }
}
