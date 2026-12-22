package geodesy.grid

import geodesy.DMS
import geodesy.cases
import geodesy.ellipsoidal.Datum
import geodesy.ellipsoidal.GeodeticPoint
import geodesy.toText
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UtmMgrsTest {
    @TestFactory
    fun `@examples UTM`() = cases {
        "constructor" { assertEquals("31 N 448251 5411932", Utm(31, Hemisphere.NORTH, 448251.0, 5411932.0).format()) }
        "toLatLon" { assertEquals("48.8582°N, 002.2945°E", Utm(31, Hemisphere.NORTH, 448251.795, 5411932.678).toGeodeticPoint().toText()) }
        "parse" { assertEquals("31 N 448251 5411932", Utm.parse("31 N 448251 5411932").format()) }
        "toString" { assertEquals("31 N 448251.0000 5411932.0000", Utm(31, Hemisphere.NORTH, 448251.0, 5411932.0).format(4)) }
        "README" { assertEquals("48 N 377298.745 1483034.794", Utm.parse("48 N 377298.745 1483034.794").toGeodeticPoint().toUtm().format(3)) }
    }

    @TestFactory
    fun `@examples MGRS`() = cases {
        "constructor" { assertEquals("31U DQ 48251 11932", Mgrs(31, 'U', 'D', 'Q', 48251, 11932).format()) }
        "toUtm" { assertEquals("31 N 448251 5411932", Mgrs.parse("31U DQ 48251 11932").toUtm().format()) }
        "parse" { assertEquals("31U DQ 48251 11932", Mgrs.parse("31U DQ 48251 11932").format()) }
        "parse military-style" { assertEquals("31U DQ 48251 11932", Mgrs.parse("31UDQ4825111932").format()) }
    }

    @TestFactory
    fun `@examples GeodeticPoint`() = cases {
        "toUtm" { assertEquals("31 N 448252 5411933", GeodeticPoint(48.8582, 2.2945).toUtm().format()) }
    }

    @TestFactory
    fun `UTM constructor fail`() = cases {
        "zone fail" { assertFailsWith<IllegalArgumentException> { Utm(0, Hemisphere.NORTH, 0.0, 0.0) } }
        "zone fail" { assertFailsWith<IllegalArgumentException> { Utm(61, Hemisphere.NORTH, 0.0, 0.0) } }
        "easting fail" { assertFailsWith<IllegalArgumentException> { Utm(1, Hemisphere.NORTH, 1001000.0, 0.0) } }
        "northing N fail" { assertFailsWith<IllegalArgumentException> { Utm(1, Hemisphere.NORTH, 0.0, 9340000.0) } }
        "northing S fail" { assertFailsWith<IllegalArgumentException> { Utm(1, Hemisphere.SOUTH, 0.0, 1116000.0) } }
    }

    @TestFactory
    fun `MGRS constructor fail`() = cases {
        "bad zone" { assertFailsWith<IllegalArgumentException> { Mgrs(0, 'C', 'A', 'A', 0, 0) } }
        "bad band" { assertFailsWith<IllegalArgumentException> { Mgrs(1, 'A', 'A', 'A', 0, 0) } }
        "bad grid sq easting" { assertFailsWith<IllegalArgumentException> { Mgrs(1, 'C', 'I', 'A', 0, 0) } }
        "bad grid sq northing" { assertFailsWith<IllegalArgumentException> { Mgrs(1, 'C', 'A', 'I', 0, 0) } }
        "invalid grid sq e" { assertFailsWith<IllegalArgumentException> { Mgrs(2, 'C', 'A', 'A', 0, 0) } }
        "big easting" { assertFailsWith<IllegalArgumentException> { Mgrs(1, 'C', 'A', 'A', 999999, 0) } }
        "big northing" { assertFailsWith<IllegalArgumentException> { Mgrs(1, 'C', 'A', 'A', 0, 999999) } }
        "bad multiples" { assertFailsWith<IllegalArgumentException> { Mgrs(1, 'A', 'A', 'I', 0, 0) } }
    }

    @TestFactory
    fun `UTM parse`() = cases {
        "parse fail" { assertFailsWith<IllegalArgumentException> { Utm.parse("Cambridge") } }
    }

    @TestFactory
    fun `string formats`() = cases {
        "toString fail" { assertFailsWith<IllegalArgumentException> { Mgrs(1, 'C', 'A', 'A', 0, 0).format(3) } }
    }

    @TestFactory
    fun `MGRS parse`() = cases {
        // note Wikipedia considers 4Q & 4Q FJ to be valid MGRS values; this library expects easting & northing;
        "Wikipedia 4Q FJ 1 6" { assertEquals("04Q FJ 1 6", Mgrs.parse("4Q FJ 1 6").format(2)) }
        "Wikipedia 4Q FJ 12 67" { assertEquals("04Q FJ 12 67", Mgrs.parse("4Q FJ 12 67").format(4)) }
        "Wikipedia 4Q FJ 123 678" { assertEquals("04Q FJ 123 678", Mgrs.parse("4Q FJ 123 678").format(6)) }
        "Wikipedia 4Q FJ 1234 6789" { assertEquals("04Q FJ 1234 6789", Mgrs.parse("4Q FJ 1234 6789").format(8)) }
        "Wikipedia 4Q FJ 12345 67890" { assertEquals("04Q FJ 12345 67890", Mgrs.parse("4Q FJ 12345 67890").format(10)) }
        // Defense Mapping Agency Technical Manual 8358.1: Datums, Ellipsoids, Grids, and Grid Reference Systems 3-4
        "DMA 18SUU80" { assertEquals("18S UU 8 0", Mgrs.parse("18SUU80").format(2)) }
        "DMA 18SUU8401" { assertEquals("18S UU 84 01", Mgrs.parse("18SUU8401").format(4)) }
        "DMA 18SUU8360140" { assertEquals("18S UU 836 014", Mgrs.parse("18SUU836014").format(6)) }
        "parse fail 2" { assertFailsWith<IllegalArgumentException> { Mgrs.parse("Cambridge") } }
        "parse fail 3" { assertFailsWith<IllegalArgumentException> { Mgrs.parse("New York") } }
    }

    @TestFactory
    fun `latitude longitude to UTM`() = cases {
        "0,0" { assertEquals("31 N 166021.443081 0.000000", GeodeticPoint(0.0, 0.0).toUtm().format(6)) }
        "1,1" { assertEquals("31 N 277438.26352 110597.97252", GeodeticPoint(1.0, 1.0).toUtm().format(5)) }
        "-1,-1" { assertEquals("30 S 722561.73648 9889402.02748", GeodeticPoint(-1.0, -1.0).toUtm().format(5)) }
        "1,1 Z31" { assertEquals("30 N 945396.68398 110801.83255", GeodeticPoint(1.0, 1.0).toUtm(30).format(5)) }
        "eiffel tower" { assertEquals("31 N 448251.898 5411943.794", GeodeticPoint(48.8583, 2.2945).toUtm().format(3)) }
        "sidney o/h" { assertEquals("56 S 334873.199 6252266.092", GeodeticPoint(-33.857, 151.215).toUtm().format(3)) }
        "white house" { assertEquals("18 N 323394.296 4307395.634", GeodeticPoint(38.8977, -77.0365).toUtm().format(3)) }
        "rio christ" { assertEquals("23 S 683466.254 7460687.433", GeodeticPoint(-22.9519, -43.2106).toUtm().format(3)) }
        "bergen" { assertEquals("32 N 297508.41 6700645.30", GeodeticPoint(60.39135, 5.3249).toUtm().format(2)) }
        "bergen convergence" { assertEquals(-3.196281440, GeodeticPoint(60.39135, 5.3249).toUtm().convergence) }
        "bergen scale" { assertEquals(1.000102473211, GeodeticPoint(60.39135, 5.3249).toUtm().scale) }
    }

    @TestFactory
    fun `UTM to latitude longitude`() = cases {
        "0,0" { assertEquals(GeodeticPoint(0.0, 0.0).toText(), Utm.parse("31 N 166021.443081 0.000000").toGeodeticPoint().toText()) }
        "1,1" { assertEquals(GeodeticPoint(1.0, 1.0).toText(), Utm.parse("31 N 277438.263521 110597.972524").toGeodeticPoint().toText()) }
        "-1,-1" { assertEquals(GeodeticPoint(-1.0, -1.0).toText(), Utm.parse("30 S 722561.736479 9889402.027476").toGeodeticPoint().toText()) }
        "eiffel tower" { assertEquals(GeodeticPoint(48.8583, 2.2945).toText(), Utm.parse("31 N 448251.898 5411943.794").toGeodeticPoint().toText()) }
        "sidney o/h" { assertEquals(GeodeticPoint(-33.857, 151.215).toText(), Utm.parse("56 S 334873.199 6252266.092").toGeodeticPoint().toText()) }
        "white house" { assertEquals(GeodeticPoint(38.8977, -77.0365).toText(), Utm.parse("18 N 323394.296 4307395.634").toGeodeticPoint().toText()) }
        "rio christ" { assertEquals(GeodeticPoint(-22.9519, -43.2106).toText(), Utm.parse("23 S 683466.254 7460687.433").toGeodeticPoint().toText()) }
        "bergen" { assertEquals(GeodeticPoint(60.39135, 5.3249).toText(), Utm.parse("32 N 297508.410 6700645.296").toGeodeticPoint().toText()) }
        "bergen convergence" { assertEquals(-3.196281443, Utm.parse("32 N 297508.410 6700645.296").convergence) }
        "bergen scale" { assertEquals(1.000102473212, Utm.parse("32 N 297508.410 6700645.296").scale) }
    }

    @TestFactory
    fun `UTM to MGRS`() = cases {
        "0,0" { assertEquals("31N AA 66021 00000", Utm.parse("31 N 166021.443081 0.000000").toMgrs().format()) }
        "1,1" { assertEquals("31N BB 77438 10597", Utm.parse("31 N 277438.263521 110597.972524").toMgrs().format()) }
        "-1,-1" { assertEquals("30M YD 22561 89402", Utm.parse("30 S 722561.736479 9889402.027476").toMgrs().format()) }
        "eiffel tower" { assertEquals("31U DQ 48251 11943", Utm.parse("31 N 448251.898 5411943.794").toMgrs().format()) }
        "sidney o/h" { assertEquals("56H LH 34873 52266", Utm.parse("56 S 334873.199 6252266.092").toMgrs().format()) }
        "white house" { assertEquals("18S UJ 23394 07395", Utm.parse("18 N 323394.296 4307395.634").toMgrs().format()) }
        "rio christ" { assertEquals("23K PQ 83466 60687", Utm.parse("23 S 683466.254 7460687.433").toMgrs().format()) }
        "bergen" { assertEquals("32V KN 97508 00645", Utm.parse("32 N 297508.410 6700645.296").toMgrs().format()) }
    }

    @TestFactory
    fun `MGRS to UTM`() = cases {
        "0,0" { assertEquals("31 N 166021 0", Mgrs.parse("31N AA 66021 00000").toUtm().format()) }
        "1,1" { assertEquals("31 N 277438 110597", Mgrs.parse("31N BB 77438 10597").toUtm().format()) }
        "-1,-1" { assertEquals("30 S 722561 9889402", Mgrs.parse("30M YD 22561 89402").toUtm().format()) }
        "eiffel tower" { assertEquals("31 N 448251 5411943", Mgrs.parse("31U DQ 48251 11943").toUtm().format()) }
        "sidney o/h" { assertEquals("56 S 334873 6252266", Mgrs.parse("56H LH 34873 52266").toUtm().format()) }
        "white house" { assertEquals("18 N 323394 4307395", Mgrs.parse("18S UJ 23394 07395").toUtm().format()) }
        "rio christ" { assertEquals("23 S 683466 7460687", Mgrs.parse("23K PQ 83466 60687").toUtm().format()) }
        "bergen" { assertEquals("32 N 297508 6700645", Mgrs.parse("32V KN 97508 00645").toUtm().format()) }
        // forgiving parsing of 100km squares spanning bands
        "01P ≡ UTM 01Q" { assertEquals("01 N 500000 1768935", Mgrs.parse("01P ET 00000 68935").toUtm().format()) }
        "01Q ≡ UTM 01P" { assertEquals("01 N 500000 1768935", Mgrs.parse("01Q ET 00000 68935").toUtm().format()) }
        // use correct latitude band base northing [#73]
        "nBand @ 3°" { assertEquals("31 N 500000 7097014", Utm.parse("31 N 500000 7097014").toMgrs().toUtm().format()) }
    }

    @TestFactory
    fun `round-tripping`() = cases {
        "David Smith (CCS) N-0°" { assertEquals("64.0000°N, 000.0000°W", GeodeticPoint(64.0, 0.0).toUtm().toMgrs().toUtm().toGeodeticPoint().toText()) }
        "David Smith (CCS) N-3°" { assertEquals("64.0000°N, 003.0000°E", GeodeticPoint(64.0, 3.0).toUtm().toMgrs().toUtm().toGeodeticPoint().toText()) }
        "David Smith (CCS) S-0°" { assertEquals("64.0000°S, 000.0000°W", GeodeticPoint(-64.0, 0.0).toUtm().toMgrs().toUtm().toGeodeticPoint().toText()) }
        "David Smith (CCS) S-3°" { assertEquals("64.0000°S, 003.0000°E", GeodeticPoint(-64.0, 3.0).toUtm().toMgrs().toUtm().toGeodeticPoint().toText()) }
        "Rounding error @ 80°S" { assertEquals("80.0000°S, 000.0000°W", GeodeticPoint(-80.0, 0.0).toUtm().toMgrs().toUtm().toGeodeticPoint().toText()) }
    }

    @TestFactory
    fun `ED50 conversion`() = cases {
        val helmertturm = Utm(33, Hemisphere.NORTH, 368381.402, 5805291.614, Datum.ED50) // epsg.io/23033
        val llED50 = helmertturm.toGeodeticPoint()
        val llWGS84 = llED50.toDatum(Datum.WGS84)

        "helmertturm ED50" { assertEquals("52°22′51.446″N, 013°03′58.741″E", llED50.toText(DMS, 3)) } // earth-info.nga.mil/GandG/coordsys/datums/datumorigins.html
        "helmertturm WGS84" { assertEquals("52°22′48.931″N, 013°03′54.824″E", llWGS84.toText(DMS, 3)) }
    }

    @TestFactory
    fun `IBM coordconvert`() = cases {
        // https://www.ibm.com/developerworks/library/j-coordconvert/#listing7 (note UTM/MGRS confusion; UTM is rounded, MGRS is truncated; UPS not included)
        "#01 UTM->LL" { assertEquals("00.0000°N, 000.0000°W", Utm.parse("31 N 166021 0").toGeodeticPoint().toText()) }
        "#02 UTM->LL" { assertEquals("00.1300°N, 000.2324°W", Utm.parse("30 N 808084 14385").toGeodeticPoint().toText()) }
        "#03 UTM->LL" { assertEquals("45.6456°S, 023.3545°E", Utm.parse("34 S 683473 4942631").toGeodeticPoint().toText()) }
        "#04 UTM->LL" { assertEquals("12.7650°S, 033.8765°W", Utm.parse("25 S 404859 8588690").toGeodeticPoint().toText()) }
        "#09 UTM->LL" { assertEquals("23.4578°N, 135.4545°W", Utm.parse("08 N 453580 2594272").toGeodeticPoint().toText()) }
        "#10 UTM->LL" { assertEquals("77.3450°N, 156.9876°E", Utm.parse("57 N 450793 8586116").toGeodeticPoint().toText()) }
        "#01 LL->UTM" { assertEquals("31 N 166021 0", GeodeticPoint(0.0000, 0.0000).toUtm().format()) }
        "#01 LL->MGRS" { assertEquals("31N AA 66021 00000", GeodeticPoint(0.0000, 0.0000).toUtm().toMgrs().format()) }
        "#02 LL->UTM" { assertEquals("30 N 808084 14386", GeodeticPoint(0.1300, -0.2324).toUtm().format()) }
        "#02 LL->MGRS" { assertEquals("30N ZF 08084 14385", GeodeticPoint(0.1300, -0.2324).toUtm().toMgrs().format()) }
        "#03 LL->UTM" { assertEquals("34 S 683474 4942631", GeodeticPoint(-45.6456, 23.3545).toUtm().format()) }
        "#03 LL->MGRS" { assertEquals("34G FQ 83473 42631", GeodeticPoint(-45.6456, 23.3545).toUtm().toMgrs().format()) }
        "#04 LL->UTM" { assertEquals("25 S 404859 8588691", GeodeticPoint(-12.7650, -33.8765).toUtm().format()) }
        "#04 LL->MGRS" { assertEquals("25L DF 04859 88691", GeodeticPoint(-12.7650, -33.8765).toUtm().toMgrs().format()) }
        "#09 LL->UTM" { assertEquals("08 N 453580 2594273", GeodeticPoint(23.4578, -135.4545).toUtm().format()) }
        "#09 LL->MGRS" { assertEquals("08Q ML 53580 94272", GeodeticPoint(23.4578, -135.4545).toUtm().toMgrs().format()) }
        "#10 LL->UTM" { assertEquals("57 N 450794 8586116", GeodeticPoint(77.3450, 156.9876).toUtm().format()) }
        "#10 LL->MGRS" { assertEquals("57X VF 50793 86116", GeodeticPoint(77.3450, 156.9876).toUtm().toMgrs().format()) }
    }

    @TestFactory
    fun `MGRS varying resolution`() = cases {
        "MGRS 4-digit -> UTM" { assertEquals("12 N 252000 3786000", Mgrs.parse("12S TC 52 86").toUtm().format()) }
        "MGRS 10-digit -> UTM" { assertEquals("12 N 252000 3786000", Mgrs.parse("12S TC 52000 86000").toUtm().format()) }
        "MGRS 10-digit+decimals" { assertEquals("12 N 252000.000 3786000.000", Mgrs.parse("12S TC 52000.123 86000.123").toUtm().format(3)) }
        "MGRS truncate" { assertEquals("12S TC 529 869", Mgrs.parse("12S TC 52999.999 86999.999").format(6)) }
        "MGRS-UTM truncate" { assertEquals("12 N 252999 3786999", Mgrs.parse("12S TC 52999.999 86999.999").toUtm().format()) }
    }

    @TestFactory
    fun `UTM fail`() = cases {
        "zone fail" { assertFailsWith<IllegalArgumentException> { GeodeticPoint(85.0, 0.0).toUtm() } }
    }

    @TestFactory
    fun `Norway and Svalbard adjustment`() = cases {
        "Norway 31->32" { assertEquals(32, GeodeticPoint(60.0, 4.0).toUtm().zone) }
        "Svalbard 32->31" { assertEquals(31, GeodeticPoint(75.0, 8.0).toUtm().zone) }
        "Svalbard 32->33" { assertEquals(33, GeodeticPoint(75.0, 10.0).toUtm().zone) }
        "Svalbard 34->33" { assertEquals(33, GeodeticPoint(75.0, 20.0).toUtm().zone) }
        "Svalbard 34->35" { assertEquals(35, GeodeticPoint(75.0, 22.0).toUtm().zone) }
        "Svalbard 36->35" { assertEquals(35, GeodeticPoint(75.0, 32.0).toUtm().zone) }
        "Svalbard 36->37" { assertEquals(37, GeodeticPoint(75.0, 34.0).toUtm().zone) }
    }

    @TestFactory
    fun `UTM values`() = cases {
        val utm = Utm(31, Hemisphere.NORTH, 448251.0, 5411932.0, Datum.ED50)
        "equal" {
            assertEquals(utm, Utm(31, Hemisphere.NORTH, 448251.0, 5411932.0, Datum.ED50))
            assertEquals(utm.hashCode(), Utm(31, Hemisphere.NORTH, 448251.0, 5411932.0, Datum.ED50).hashCode())
        }
        "not equal" {
            assertNotEquals(utm, Utm(32, Hemisphere.NORTH, 448251.0, 5411932.0, Datum.ED50))
            assertNotEquals(utm, Utm(31, Hemisphere.SOUTH, 448251.0, 5411932.0, Datum.ED50))
            assertNotEquals(utm, Utm(31, Hemisphere.NORTH, 448252.0, 5411932.0, Datum.ED50))
            assertNotEquals(utm, Utm(31, Hemisphere.NORTH, 448251.0, 5411933.0, Datum.ED50))
            assertNotEquals(utm, Utm(31, Hemisphere.NORTH, 448251.0, 5411932.0))
            assertNotEquals<Any>(utm, "31 N 448251 5411932")
        }
        "toString" { assertEquals("31 N 448251 5411932", utm.toString()) }
        "parse with datum" { assertEquals(utm, Utm.parse("31 n 448251 5411932", Datum.ED50)) }
        "parse South" { assertEquals(Hemisphere.SOUTH, Utm.parse("56 S 334873.199 6252266.092").hemisphere) }
        for (text in listOf("", "31 N 448251", "x N 1 1", "31 E 1 1", "31 North 1 1", "31 N x 1", "31 N 1 x", "61 N 1 1", "31 N 1 9999999")) {
            "parseOrNull ‘$text’" { assertNull(Utm.parseOrNull(text)) }
        }
        "invalid zone override" {
            assertFailsWith<IllegalArgumentException> { GeodeticPoint(0.0, 0.0).toUtm(0) }
            assertFailsWith<IllegalArgumentException> { GeodeticPoint(0.0, 0.0).toUtm(61) }
        }
        "outside MGRS limits" {
            assertFailsWith<IllegalArgumentException> { Utm(31, Hemisphere.NORTH, 50_000.0, 0.0).toMgrs() }
            assertFailsWith<IllegalArgumentException> { Utm(31, Hemisphere.NORTH, 950_000.0, 0.0).toMgrs() }
            assertFailsWith<IllegalArgumentException> { Utm(31, Hemisphere.SOUTH, 500_000.0, 1_116_915.0).toMgrs() }
        }
    }

    @TestFactory
    fun `MGRS values`() = cases {
        val mgrs = Mgrs(31, 'U', 'D', 'Q', 48251, 11932)
        "toString" { assertEquals("31U DQ 48251 11932", mgrs.toString()) }
        "parse lower case" { assertEquals(mgrs, Mgrs.parse("31u dq 48251 11932")) }
        "parse military-style lower case" { assertEquals(mgrs, Mgrs.parse("31udq4825111932")) }
        "parse with datum" { assertEquals(mgrs.copy(datum = Datum.ED50), Mgrs.parse("31U DQ 48251 11932", Datum.ED50)) }
        for (text in listOf("", "31U DQ", "31U DQ 1 23", "31UDQ123", "31U DQ 123456 123456", "31U DQX 1 2", "131U DQ 1 2", "31U DQ -1 -2")) {
            "parseOrNull ‘$text’" { assertNull(Mgrs.parseOrNull(text)) }
        }
        "all errors are reported" {
            val message = assertFailsWith<IllegalArgumentException> { Mgrs(1, 'A', 'Z', 'I', -1, 100_000) }.message!!
            for (error in listOf("band ‘A’", "column ‘Z’ for zone 1", "row ‘I’", "easting ‘-1’", "northing ‘100000’")) assertTrue(error in message, message)
        }
        "datum is kept" {
            val utm = Utm(31, Hemisphere.NORTH, 448251.0, 5411932.0, Datum.ED50)
            assertEquals(Datum.ED50, utm.toMgrs().datum)
            assertEquals(utm, utm.toMgrs().toUtm())
        }
    }

    @Test
    fun `there and back`() {
        val random = Random(1)
        repeat(5000) {
            val datum = Datum.entries.random(random)
            val p = GeodeticPoint(random.nextDouble(-80.0, 84.0), random.nextDouble(-180.0, 180.0), datum = datum)
            val utm = p.toUtm()
            assertTrue(p.isCloseTo(utm.toGeodeticPoint(), toleranceDegrees = 1e-12), "$p")
            // a grid reference is the metre square containing the point
            val corner = utm.toMgrs().toUtm()
            assertTrue(utm.easting - corner.easting in 0.0..<1.0 && utm.northing - corner.northing in 0.0..<1.0, "$p $utm $corner")
            assertEquals(listOf(utm.zone, utm.hemisphere, utm.datum), listOf(corner.zone, corner.hemisphere, corner.datum))
            assertEquals(utm.toMgrs(), Mgrs.parse(utm.toMgrs().toString(), datum))
            assertEquals(utm.toMgrs(), Mgrs.parse(utm.toMgrs().toString().replace(" ", ""), datum))
        }
    }

    @Test
    fun `neighbouring zones`() {
        val random = Random(1)
        repeat(1000) {
            val p = GeodeticPoint(random.nextDouble(-80.0, 84.0), random.nextDouble(-174.0, 174.0))
            for (zone in p.toUtm().zone.let { listOf(it - 1, it + 1) }.filter { it in 1..60 }) {
                val utm = p.toUtm(zone)
                assertEquals(zone, utm.zone)
                assertTrue(p.isCloseTo(utm.toGeodeticPoint(), toleranceDegrees = 1e-10), "$p in zone $zone")
            }
        }
    }
}
