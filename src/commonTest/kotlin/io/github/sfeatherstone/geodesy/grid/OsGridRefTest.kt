package io.github.sfeatherstone.geodesy.grid

import io.github.sfeatherstone.geodesy.DMS
import io.github.sfeatherstone.geodesy.cases
import io.github.sfeatherstone.geodesy.ellipsoidal.Cartesian
import io.github.sfeatherstone.geodesy.ellipsoidal.Datum
import io.github.sfeatherstone.geodesy.ellipsoidal.GeodeticPoint
import io.github.sfeatherstone.geodesy.internal.toFixed
import io.github.sfeatherstone.geodesy.toText
import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OsGridRefTest {
    @Test
    fun examples() = cases {
        "Constructor" { OsGridRef(651409.0, 313177.0).run { assertEquals(listOf(651409.0, 313177.0), listOf(easting, northing)) } }
        "toLatLon" { assertEquals("52°39′28.723″N, 001°42′57.787″E", OsGridRef(651409.903, 313177.270).toGeodeticPoint().toText(DMS, 3)) }
        "toLatLon OSGB36" { assertEquals("52°39′27.253″N, 001°43′04.518″E", OsGridRef(651409.903, 313177.270).toGeodeticPoint(Datum.OSGB36).toText(DMS, 3)) }
        "parse" { assertEquals(OsGridRef(651409.0, 313177.0), OsGridRef.parse("TG 51409 13177")) }
        "toString" { assertEquals("TG 5140 1317", OsGridRef(651409.0, 313177.0).format(8)) }
        "toString" { assertEquals("651409,313177", OsGridRef(651409.0, 313177.0).formatNumeric()) }
    }

    @Test
    fun `examples GeodeticPoint`() = cases {
        "toOsGrid" { assertEquals("TG 51409 13177", GeodeticPoint(52.65798, 1.71605).toOsGridRef().format()) }
        "toOsGrid" { assertEquals("TG 51409 13177", GeodeticPoint(52.65757, 1.71791, 0.0, Datum.OSGB36).toOsGridRef().format()) }
    }

    @Test
    fun `constructor fail`() = cases {
        "Invalid northing" { assertFailsWith<IllegalArgumentException> { OsGridRef(0.0, 1301000.0) } }
        "Invalid easting" { assertFailsWith<IllegalArgumentException> { OsGridRef(701000.0, 0.0) } }
    }

    @Test
    fun `parse fail`() = cases {
        "text" { assertFailsWith<IllegalArgumentException> { OsGridRef.parse("Cambridge") } }
        "outside range" { assertFailsWith<IllegalArgumentException> { OsGridRef.parse("AA 1 2") } }
        "unbalanced numerics" { assertFailsWith<IllegalArgumentException> { OsGridRef.parse("SV 1 20") } }
    }

    @Test
    fun `toString fail`() = cases {
        "1bad precision" { assertFailsWith<IllegalArgumentException> { OsGridRef(651409.0, 313177.0).format(20) } }
    }

    @Test
    fun `Caister water tower`() = cases {
        // OS Guide to coordinate systems in Great Britain C.1, C.2; Caister water tower

        val osgb = GeodeticPoint.parse("52°39′27.2531″N, 1°43′4.5177″E", 0.0, Datum.OSGB36)
        val gridref = osgb.toOsGridRef()
        "C1 E" { assertEquals("651409.903", gridref.easting.toFixed(3)) }
        "C1 N" { assertEquals("313177.270", gridref.northing.toFixed(3)) }
        val osgb2 = gridref.toGeodeticPoint(Datum.OSGB36)
        "C1 round-trip" { assertEquals("52°39′27.2531″N, 001°43′04.5177″E", osgb2.toText(DMS, 4)) }

        val gridrefʹ = OsGridRef(651409.903, 313177.270)
        val osgbʹ = gridrefʹ.toGeodeticPoint(Datum.OSGB36)
        "C2" { assertEquals("52°39′27.2531″N, 001°43′04.5177″E", osgbʹ.toText(DMS, 4)) }
        val gridref2 = osgb.toOsGridRef()
        "C2 E round-trip" { assertEquals("651409.903", gridref2.easting.toFixed(3)) }
        "C2 N round-trip" { assertEquals("313177.270", gridref2.northing.toFixed(3)) }

        "parse 100km origin" { assertEquals("SU 00000 00000", OsGridRef.parse("SU00").format()) }
        "parse 100km origin" { assertEquals("SU 00000 00000", OsGridRef.parse("SU 0 0").format()) }
        "parse no whitespace" { assertEquals("SU 38700 14800", OsGridRef.parse("SU387148").format()) }
        "parse 6-digit" { assertEquals("SU 38700 14800", OsGridRef.parse("SU 387 148").format()) }
        "parse 10-digit" { assertEquals("SU 38700 14800", OsGridRef.parse("SU 38700 14800").format()) }
        "parse numeric" { assertEquals("SU 38700 14800", OsGridRef.parse("438700,114800").format()) }
    }

    @Test
    fun `DG round-trip`() = cases {
        val dgGridRef = OsGridRef.parse("TQ 44359 80653")

        // round-tripping OSGB36 works perfectly
        val dgOsgb = dgGridRef.toGeodeticPoint(Datum.OSGB36)
        "DG round-trip OSGB36" { assertEquals(dgGridRef.format(), dgOsgb.toOsGridRef().format()) }
        "DG round-trip OSGB36 numeric" { assertEquals("544359,180653", dgOsgb.toOsGridRef().formatNumeric()) }

        // reversing Helmert transform (OSGB->WGS->OSGB) introduces small error (≈ 3mm in UK), so WGS84
        // round-trip is not quite perfect: test needs to incorporate 3mm error to pass
        val dgWgs = dgGridRef.toGeodeticPoint().copy(height = 0.0) // default is WGS84
        "DG round-trip WGS84 numeric" { assertEquals("544358.997,180653", dgWgs.toOsGridRef().formatNumeric()) }
    }

    @Test
    fun `extremities`() = cases {
        "LE>" { assertEquals("50.0682°N, 005.7152°W", OsGridRef.parse("SW 34240 25290").toGeodeticPoint().toText()) }
        "LE<" { assertEquals("SW 34240 25290", GeodeticPoint(50.0682, -5.7152).toOsGridRef().format()) }
        "NF>" { assertEquals("51.3749°N, 001.4451°E", OsGridRef.parse("TR 39859 69616").toGeodeticPoint().toText()) }
        "NF<" { assertEquals("TR 39859 69616", GeodeticPoint(51.3749, 1.4451).toOsGridRef().format()) }
        "HP>" { assertEquals("58.9687°N, 002.9555°W", OsGridRef.parse("HY 45153 09450").toGeodeticPoint().toText()) }
        "HP<" { assertEquals("HY 45153 09450", GeodeticPoint(58.9687, -2.9555).toOsGridRef().format()) }
        "RH>" { assertEquals("60.5339°N, 001.4461°W", OsGridRef.parse("HU 30497 83497").toGeodeticPoint().toText()) }
        "RH<" { assertEquals("HU 30497 83497", GeodeticPoint(60.5339, -1.4461).toOsGridRef().format()) }
    }

    @Test
    fun `Extra-UK lat lon fail`() = cases {
        "0,0" { assertFailsWith<IllegalArgumentException> { GeodeticPoint(0.00, 0.00).toOsGridRef() } }
        "Dublin" { assertFailsWith<IllegalArgumentException> { GeodeticPoint(53.35, 6.26).toOsGridRef() } }
    }

    @Test
    fun `parse and format`() = cases {
        "toString" { assertEquals("TG 51409 13177", OsGridRef(651409.903, 313177.27).toString()) }
        "below a metre" { assertEquals("TG 51409903 13177270", OsGridRef(651409.903, 313177.27).format(16)) }
        "parse below a metre" { assertEquals(OsGridRef(651409.903, 313177.27), OsGridRef.parse("TG 51409903 13177270")) }
        "parse numeric below a metre" { assertEquals(OsGridRef(651409.903, 313177.27), OsGridRef.parse("651409.903,313177.27")) }
        "parse lower case" { assertEquals(OsGridRef(651409.0, 313177.0), OsGridRef.parse("tg5140913177")) }
        "numeric is padded" { assertEquals("000001,000020.5", OsGridRef(1.0, 20.5).formatNumeric()) }
        for (text in listOf("", "TG", "TI 1 1", "AA 1 1", "SV 1 20", "SU 123", "800000,0", "0,1300001", "1,2,3", "-1,1", "HA 1 1 1")) {
            "parseOrNull ‘$text’" { assertNull(OsGridRef.parseOrNull(text)) }
        }
        for (digits in listOf(0, 3, 18)) {
            "$digits digits" { assertFailsWith<IllegalArgumentException> { OsGridRef(0.0, 0.0).format(digits) } }
        }
        "not a number" { assertFailsWith<IllegalArgumentException> { OsGridRef(Double.NaN, 0.0) } }
    }

    // docs.os.uk/more-than-maps/a-guide-to-coordinate-systems-in-great-britain: ‘Converting between 3D Cartesian and
    // ellipsoidal …’ and ‘Helmert transformation worked example’ (Caister water tower, above, is in ‘Converting between grid …’)
    @Test
    fun `OS guide worked examples`() = cases {
        val etrs89 = GeodeticPoint.parse("53°36′43.1653″N, 001°39′51.9920″W", 299.8, Datum.ETRS89)
        val cartesian = Cartesian(3790644.900, -110149.210, 5111482.970, Datum.ETRS89)
        "geodetic to cartesian" { assertEquals("[3790644.900,-110149.210,5111482.970]", etrs89.toCartesian().format(3)) }
        "cartesian to geodetic" {
            assertEquals("53°36′43.1653″N, 001°39′51.9920″W +299.800m", cartesian.toGeodeticPoint().toText(DMS, 4, 3))
        }
        val osgb36 = cartesian.toDatum(Datum.OSGB36)
        "Helmert transformation" { assertEquals("[3790269.549,-110038.064,5111050.261]", osgb36.format(3)) }
        "transformed to geodetic" {
            assertEquals("53°36′42.2972″N, 001°39′46.5416″W +249.950m", osgb36.toGeodeticPoint().toText(DMS, 4, 3))
        }
        "transformed to grid" { assertEquals("422297.792,412878.741", osgb36.toGeodeticPoint().toOsGridRef().formatNumeric()) }
        "geodetic to grid" {
            // latitude and longitude are given to 0.0001″, which is 3 mm
            val gridRef = etrs89.toOsGridRef()
            assertEquals(422297.792, gridRef.easting, 0.003)
            assertEquals(412878.741, gridRef.northing, 0.003)
        }
    }

    @Test
    fun `every 100 km square`() = cases {
        for (n in 0..12) {
            for (e in 0..6) {
                val corner = OsGridRef(e * 100_000.0, n * 100_000.0)
                corner.format(2).invoke { for (digits in 2..16 step 2) assertEquals(corner, OsGridRef.parse(corner.format(digits))) }
            }
        }
    }

    @Test
    fun `there and back`() {
        val random = Random(1)
        repeat(5000) {
            val gridRef = OsGridRef(random.nextInt(700_000_001) / 1000.0, random.nextInt(1_300_000_001) / 1000.0)
            val same = gridRef.toGeodeticPoint(Datum.OSGB36).toOsGridRef()
            // the formulae are exact to the millimetre around Great Britain, and less so far from the central meridian
            val tolerance = if (gridRef.easting in 150e3..650e3) 1e-6 else 0.0105
            assertTrue(abs(gridRef.easting - same.easting) < tolerance, "$gridRef $same")
            assertTrue(abs(gridRef.northing - same.northing) < tolerance, "$gridRef $same")
            assertEquals(gridRef, OsGridRef.parse(gridRef.format(16)))
            assertEquals(gridRef, OsGridRef.parse(gridRef.formatNumeric()))
        }
    }
}
