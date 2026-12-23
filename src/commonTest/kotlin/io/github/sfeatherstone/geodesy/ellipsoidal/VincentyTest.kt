package io.github.sfeatherstone.geodesy.ellipsoidal

import io.github.sfeatherstone.geodesy.D
import io.github.sfeatherstone.geodesy.DMS
import io.github.sfeatherstone.geodesy.Dms
import io.github.sfeatherstone.geodesy.cases
import io.github.sfeatherstone.geodesy.internal.roundTo
import io.github.sfeatherstone.geodesy.internal.toDegrees
import io.github.sfeatherstone.geodesy.internal.toFixed
import io.github.sfeatherstone.geodesy.toBrng
import io.github.sfeatherstone.geodesy.toText
import kotlin.math.sin
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class VincentyTest {
    /** Results are rounded as they are by the JavaScript library: distances to 1 mm, and bearings to 7 decimals. */
    private fun Double?.rounded(decimals: Int) = this!!.roundTo(decimals)

    private class Line(φ1: String, φ2: String, L: String, val s: Double, α1: String, datum: Datum) {
        val p1 = GeodeticPoint.parse(φ1, "0", datum = datum)
        val p2 = GeodeticPoint.parse(φ2, L, datum = datum)
        val α1 = Dms.parse(α1)
    }

    @Test
    fun examples() = cases {
        "distanceTo" { assertEquals("969954.166", GeodeticPoint(50.06632, -5.71475).distanceTo(GeodeticPoint(58.64402, -3.07009))?.toFixed(3)) }
        "initialBearingTo" { assertEquals("9.1419", GeodeticPoint(50.06632, -5.71475).initialBearingTo(GeodeticPoint(58.64402, -3.07009))?.toFixed(4)) }
        "finalBearingTo" { assertEquals("11.2972", GeodeticPoint(50.06632, -5.71475).finalBearingTo(GeodeticPoint(58.64402, -3.07009))?.toFixed(4)) }
        "destinationPoint" { assertEquals("37.6528°S, 143.9265°E", GeodeticPoint(-37.95103, 144.42487).destinationPoint(54972.271, 306.86816).toText()) }
        "finalBearingOn" { assertEquals("307.1736", GeodeticPoint(-37.95103, 144.42487).finalBearingOn(54972.271, 306.86816)?.toFixed(4)) }
        "intermediatePointTo" { assertEquals("54.3639°N, 004.5304°W", GeodeticPoint(50.06632, -5.71475).intermediatePointTo(GeodeticPoint(58.64402, -3.07009), 0.5)?.toText()) }
    }

    @Test
    fun `Rainsford – from TV Direct and Inverse Solutions`() = cases {
        // Rainsford analysed errors in the order of the fifth digit of a second, and of the millimeter
        val a = Line("55°45′00.00000″N", "33°26′00.00000″S", "108°13′00.00000″", 14110526.170, "096°36′08.79960″", Datum.POTSDAM)
        val b = Line("37°19′54.95367″N", "26°07′42.83946″N", "041°28′35.50729″", 4085966.703, "095°27′59.63089″", Datum.ED50)
        val c = Line("35°16′11.24862″N", "67°22′14.77638″N", "137°47′28.31435″", 8084823.839, "015°44′23.74850″", Datum.ED50)
        val d = Line("1°00′00.00000″N", "00°59′53.83076″S", "179°17′48.02997″", 19960000.000, "089°00′OO.00000″", Datum.ED50)
        val e = Line("01°00′00.00000″N", "01°01′15.18952″N", "179°46′17.84244″", 19780006.558, "004°59′59.99995″", Datum.ED50)
        // "The first example is on the Bessel Ellipsoid and the remaining ones are on the International"
        "a direct dest" { assertEquals("33°26′00.00001″S, 108°13′00.00001″E", a.p1.destinationPoint(a.s, a.α1).toText(DMS, 5)) } // δ0.00001″
        "a inverse dist" { assertEquals(a.s, a.p1.distanceTo(a.p2).rounded(3)) }                                                                 // δ-
        "a inverse brng1" { assertEquals("096°36′08.79948″", toBrng(a.p1.initialBearingTo(a.p2).rounded(7), DMS, 5)) }                                 // δ0.00012″
        "a inverse brng2" { assertEquals("137°52′22.01448″", toBrng(a.p1.finalBearingTo(a.p2).rounded(7), DMS, 5)) }                                   // δ0.00006″
        "b direct dest" { assertEquals("26°07′42.83945″N, 041°28′35.50730″E", b.p1.destinationPoint(b.s, b.α1).toText(DMS, 5)) } // δ0.00001″
        "b inverse dist" { assertEquals(b.s, b.p1.distanceTo(b.p2).rounded(3)) }                                                                 // δ-
        "b inverse brng1" { assertEquals("095°27′59.63076″", toBrng(b.p1.initialBearingTo(b.p2).rounded(7), DMS, 5)) }                                 // δ0.00013″
        "b inverse brng2" { assertEquals("118°05′58.96176″", toBrng(b.p1.finalBearingTo(b.p2).rounded(7), DMS, 5)) }                                   // δ0.00015″
        "c direct dest" { assertEquals("67°22′14.77636″N, 137°47′28.31438″E", c.p1.destinationPoint(c.s, c.α1).toText(DMS, 5)) } // δ0.00003″
        "c inverse dist" { assertEquals("8084823.838", c.p1.distanceTo(c.p2)?.toFixed(3)) }                                                       // δ1mm
        "c inverse brng1" { assertEquals("015°44′23.74836″", toBrng(c.p1.initialBearingTo(c.p2).rounded(7), DMS, 5)) }                                 // δ0.00014″
        "c inverse brng2" { assertEquals("144°55′39.92160″", toBrng(c.p1.finalBearingTo(c.p2).rounded(7), DMS, 5)) }                                   // δ0.00013″
        "d direct dest" { assertEquals("00°59′53.83076″S, 179°17′48.02998″E", d.p1.destinationPoint(d.s, d.α1).toText(DMS, 5)) } // δ0.00001″
        "d inverse dist" { assertEquals(d.s, d.p1.distanceTo(d.p2).rounded(3)) }                                                                 // δ-
        "d inverse brng1" { assertEquals("088°59′59.99892″", toBrng(d.p1.initialBearingTo(d.p2).rounded(7), DMS, 5)) }                                 // δ0.00108″
        "d inverse brng2" { assertEquals("091°00′06.11820″", toBrng(d.p1.finalBearingTo(d.p2).rounded(7), DMS, 5)) }                                   // δ0.00087″
        "e direct dest" { assertEquals("01°01′15.18955″N, 179°46′17.84244″E", e.p1.destinationPoint(e.s, e.α1).toText(DMS, 5)) } // δ0.00003″
        "e inverse dist" { assertEquals("19780006.559", e.p1.distanceTo(e.p2)?.toFixed(3)) }                                                      // δ1mm
        "e inverse brng1" { assertEquals("005°00′00.00000″", toBrng(e.p1.initialBearingTo(e.p2).rounded(7), DMS, 5)) }                                 // δ0.00005″
        "e inverse brng2" { assertEquals("174°59′59.88480″", toBrng(e.p1.finalBearingTo(e.p2).rounded(7), DMS, 5)) }                                   // δ0.00001″
    }

    @Test
    fun `Land’s End to John o’Groats`() = cases {
        val le = GeodeticPoint(50.06632, -5.71475)
        val jog = GeodeticPoint(58.64402, -3.07009)
        val dist = 969954.166
        val brngInit = 9.1418775
        val brngFinal = 11.2972204
        "inverse distance" { assertEquals(dist, le.distanceTo(jog).rounded(3)) }
        "inverse initial bearing" { assertEquals(brngInit, le.initialBearingTo(jog).rounded(7)) }
        "inverse final bearing" { assertEquals(brngFinal, le.finalBearingTo(jog).rounded(7)) }
        "direct destination" { assertEquals(jog.toText(D), le.destinationPoint(dist, brngInit).toText(D)) }
        "direct final bearing" { assertEquals(brngFinal, le.finalBearingOn(dist, brngInit).rounded(7)) }
        "intermediate point 0" { assertEquals(le, le.intermediatePointTo(jog, 0.0)) }
        "intermediate point 1" { assertEquals(jog, le.intermediatePointTo(jog, 1.0)) }
    }

    @Test
    fun `Geoscience Australia`() = cases {
        val flindersPeak = GeodeticPoint.parse("37°57′03.72030″S, 144°25′29.52440W″")
        val buninyong = GeodeticPoint.parse("37°39′10.15610″S, 143°55′35.38390W″")
        val dist = 54972.271
        val azFwd = "306°52′05.37″"
        val azRev = "127°10′25.07″"
        "inverse distance" { assertEquals(dist,  flindersPeak.distanceTo(buninyong).rounded(3)) }
        "inverse initial bearing" { assertEquals(azFwd, toBrng(flindersPeak.initialBearingTo(buninyong), DMS, 2)) }
        "inverse final bearing" { assertEquals(azRev, toBrng(flindersPeak.finalBearingTo(buninyong)!! - 180.0, DMS, 2)) }
        "direct destination" { assertEquals(buninyong.toText(D),  flindersPeak.destinationPoint(dist, Dms.parse(azFwd)).toText(D)) }
        "direct final brng" { assertEquals(azRev, toBrng(flindersPeak.finalBearingOn(dist, Dms.parse(azFwd))!! - 180.0, DMS, 2)) }
    }

    @Test
    fun antipodal() = cases {
        val circMeridional = 40007862.918
        "near-antipodal distance" { assertEquals(19936288.579, GeodeticPoint(0.0, 0.0).distanceTo(GeodeticPoint(0.5, 179.5)).rounded(3)) }
        "antipodal convergence failure dist" { assertNull(GeodeticPoint(0.0, 0.0).distanceTo(GeodeticPoint(0.5, 179.7))) }
        "antipodal convergence failure brng i" { assertNull(GeodeticPoint(0.0, 0.0).initialBearingTo(GeodeticPoint(0.5, 179.7))) }
        "antipodal convergence failure brng f" { assertNull(GeodeticPoint(0.0, 0.0).finalBearingTo(GeodeticPoint(0.5, 179.7))) }
        "antipodal distance equatorial" { assertEquals(circMeridional / 2.0, GeodeticPoint(0.0, 0.0).distanceTo(GeodeticPoint(0.0, 180.0)).rounded(3)) }
        "antipodal brng equatorial" { assertEquals(0.0, GeodeticPoint(0.0, 0.0).initialBearingTo(GeodeticPoint(0.0, 180.0)).rounded(7)) }
        "antipodal distance meridional" { assertEquals(circMeridional / 2.0, GeodeticPoint(90.0, 0.0).distanceTo(GeodeticPoint(-90.0, 0.0)).rounded(3)) }
        "antipodal brng meridional" { assertEquals(0.0, GeodeticPoint(90.0, 0.0).initialBearingTo(GeodeticPoint(-90.0, 0.0)).rounded(7)) }
    }

    @Test
    fun `small dist – to 2mm`() = cases {
        val p = GeodeticPoint(0.0, 0.0)
        "1e-5°" { assertEquals(1.569, p.distanceTo(GeodeticPoint(0.000010000, 0.000010000)).rounded(3)) }
        "1e-6°" { assertEquals(0.157, p.distanceTo(GeodeticPoint(0.000001000, 0.000001000)).rounded(3)) }
        "1e-7°" { assertEquals(0.016, p.distanceTo(GeodeticPoint(0.000000100, 0.000000100)).rounded(3)) }
        "1e-8°" { assertEquals(0.002, p.distanceTo(GeodeticPoint(0.000000010, 0.000000010)).rounded(3)) }
        "1e-9°" { assertEquals(0.000, p.distanceTo(GeodeticPoint(0.000000001, 0.000000001)).rounded(3)) }
    }

    @Test
    fun coincident() = cases {
        val le = GeodeticPoint(50.06632, -5.71475)
        "inverse coincident distance" { assertEquals(0.0, le.distanceTo(le).rounded(3)) }
        "inverse coincident initial bearing" { assertNull(le.initialBearingTo(le)) }
        "inverse coincident final bearing" { assertNull(le.finalBearingTo(le)) }
        "inverse equatorial distance" { assertEquals(111319.491, GeodeticPoint(0.0, 0.0).distanceTo(GeodeticPoint(0.0, 1.0)).rounded(3)) }
        "direct coincident destination" { assertEquals(le.toText(D, 6), le.destinationPoint(0.0, 0.0).toText(D, 6)) }
    }

    @Test
    fun antimeridian() = cases {
        "crossing antimeridian" { assertEquals(10825924.089, GeodeticPoint(30.0, 120.0).distanceTo(GeodeticPoint(30.0, -120.0)).rounded(3)) }
    }

    @Test
    fun quadrants() = cases {
        "Q1 a" { assertEquals(4015703.021, GeodeticPoint(30.0, 30.0).distanceTo(GeodeticPoint(60.0, 60.0)).rounded(3)) }
        "Q1 b" { assertEquals(4015703.021, GeodeticPoint(60.0, 60.0).distanceTo(GeodeticPoint(30.0, 30.0)).rounded(3)) }
        "Q1 c" { assertEquals(4015703.021, GeodeticPoint(30.0, 60.0).distanceTo(GeodeticPoint(60.0, 30.0)).rounded(3)) }
        "Q1 d" { assertEquals(4015703.021, GeodeticPoint(60.0, 30.0).distanceTo(GeodeticPoint(30.0, 60.0)).rounded(3)) }
        "Q2 a" { assertEquals(4015703.021, GeodeticPoint(30.0, -30.0).distanceTo(GeodeticPoint(60.0, -60.0)).rounded(3)) }
        "Q2 b" { assertEquals(4015703.021, GeodeticPoint(60.0, -60.0).distanceTo(GeodeticPoint(30.0, -30.0)).rounded(3)) }
        "Q2 c" { assertEquals(4015703.021, GeodeticPoint(30.0, -60.0).distanceTo(GeodeticPoint(60.0, -30.0)).rounded(3)) }
        "Q2 d" { assertEquals(4015703.021, GeodeticPoint(60.0, -30.0).distanceTo(GeodeticPoint(30.0, -60.0)).rounded(3)) }
        "Q3 a" { assertEquals(4015703.021, GeodeticPoint(-30.0, -30.0).distanceTo(GeodeticPoint(-60.0, -60.0)).rounded(3)) }
        "Q3 b" { assertEquals(4015703.021, GeodeticPoint(-60.0, -60.0).distanceTo(GeodeticPoint(-30.0, -30.0)).rounded(3)) }
        "Q3 c" { assertEquals(4015703.021, GeodeticPoint(-30.0, -60.0).distanceTo(GeodeticPoint(-60.0, -30.0)).rounded(3)) }
        "Q3 d" { assertEquals(4015703.021, GeodeticPoint(-60.0, -30.0).distanceTo(GeodeticPoint(-30.0, -60.0)).rounded(3)) }
        "Q4 a" { assertEquals(4015703.021, GeodeticPoint(-30.0, 30.0).distanceTo(GeodeticPoint(-60.0, 60.0)).rounded(3)) }
        "Q4 b" { assertEquals(4015703.021, GeodeticPoint(-60.0, 60.0).distanceTo(GeodeticPoint(-30.0, 30.0)).rounded(3)) }
        "Q4 c" { assertEquals(4015703.021, GeodeticPoint(-30.0, 60.0).distanceTo(GeodeticPoint(-60.0, 30.0)).rounded(3)) }
        "Q4 d" { assertEquals(4015703.021, GeodeticPoint(-60.0, 30.0).distanceTo(GeodeticPoint(-30.0, 60.0)).rounded(3)) }
    }

    @Test
    fun `surface only`() = cases {
        val le = GeodeticPoint(50.06632, -5.71475, 1.0)
        val jog = GeodeticPoint(58.64402, -3.07009)
        "distanceTo (fail)" { assertFailsWith<IllegalArgumentException> { le.distanceTo(jog) } }
        "initialBearingTo (fail)" { assertFailsWith<IllegalArgumentException> { le.initialBearingTo(jog) } }
        "finalBearingTo (fail)" { assertFailsWith<IllegalArgumentException> { le.finalBearingTo(jog) } }
        "destinationPoint (fail)" { assertFailsWith<IllegalArgumentException> { le.destinationPoint(1.0, 0.0) } }
        "finalBearingOn (fail)" { assertFailsWith<IllegalArgumentException> { le.finalBearingOn(1.0, 0.0) } }
    }

    @Test
    fun convergence() = cases {
        "vincenty antipodal λ > π" { assertNull(GeodeticPoint(0.0, 0.0).distanceTo(GeodeticPoint(0.5, 179.7))) }
        "vincenty antipodal convergence" { assertNull(GeodeticPoint(5.0, 0.0).distanceTo(GeodeticPoint(-5.1, 179.4))) }
    }

    @Test
    fun `direct returns LatLonEllipsoidal_Vincenty object`() = cases {
        val p1 = GeodeticPoint(1.0, 1.0)
        val p2 = p1.destinationPoint(1.0, 0.0)
        "dest pt has distanceTo() method" { assertEquals(1.0, p2.distanceTo(p1).rounded(3)) }
    }

    @Test
    fun `OSGB36 datum using Airy1830 ellipsoid`() = cases {
        val le = GeodeticPoint(50.065716, -5.713824, datum = Datum.OSGB36) // source point determines ellipsoid to use
        val jog = GeodeticPoint(58.644399, -3.068521) // in OSGB-36
        val dist = 969982.014 // 27.848m more than on WGS-84 ellipsoid; Airy1830 has a smaller flattening, hence larger distance at higher latitudes
        val brngInit = 9.1428517
        "inverse distance" { assertEquals(dist, le.distanceTo(jog).rounded(3)) }
        "inverse bearing" { assertEquals(brngInit, le.initialBearingTo(jog).rounded(7)) }
        "direct destination" { assertEquals("58.644399°N, 003.068521°W", le.destinationPoint(dist, brngInit).toText(D, 6)) }
    }

    @Test
    fun `constructor with strings`() = cases {
        "distanceTo d" { assertEquals(404607.806, GeodeticPoint.parse("52.205", "0.119").distanceTo(GeodeticPoint.parse("48.857", "2.351")).rounded(3)) }
    }

    @Test
    fun `published bearings unrounded`() = cases {
        val arcsecond = 1 / 3600.0
        fun check(line: Line, initial: String, final: String) {
            val geodesic = line.p1.geodesicTo(line.p2)!!
            assertEquals(Dms.parse(initial), geodesic.initialBearing!!, 0.0011 * arcsecond)
            assertEquals(Dms.parse(final), geodesic.finalBearing!!, 0.0011 * arcsecond)
        }
        "a" {
            val line = Line("55°45′00.00000″N", "33°26′00.00000″S", "108°13′00.00000″", 0.0, "0", Datum.POTSDAM)
            check(line, "096°36′08.79960″", "137°52′22.01454″")
        }
        "c" {
            val line = Line("35°16′11.24862″N", "67°22′14.77638″N", "137°47′28.31435″", 0.0, "0", Datum.ED50)
            check(line, "015°44′23.74850″", "144°55′39.92147″")
        }
        "d" {
            val line = Line("1°00′00.00000″N", "00°59′53.83076″S", "179°17′48.02997″", 0.0, "0", Datum.ED50)
            check(line, "089°00′00.00000″", "091°00′06.11733″")
        }
    }

    @Test
    fun `no result`() = cases {
        val p = GeodeticPoint(0.0, 0.0)
        val nearAntipode = GeodeticPoint(0.5, 179.7)
        "geodesic near antipode" { assertNull(p.geodesicTo(nearAntipode)) }
        "intermediate point near antipode" { assertNull(p.intermediatePointTo(nearAntipode, 0.5)) }
        "geodesic between coincident points" { assertEquals(Geodesic(0.0, null, null), p.geodesicTo(p)) }
        "intermediate point of coincident points" { assertEquals(p, p.intermediatePointTo(p, 0.5)) }
        "destination at zero distance" { assertEquals(GeodesicDestination(p, null), p.destination(0.0, 45.0)) }
        "final bearing at zero distance" { assertNull(p.finalBearingOn(0.0, 45.0)) }
        "other point not on surface" { assertFailsWith<IllegalArgumentException> { p.distanceTo(p.copy(height = 1.0)) } }
        "distance not finite" { assertFailsWith<IllegalArgumentException> { p.destinationPoint(Double.NaN, 0.0) } }
        "bearing not finite" { assertFailsWith<IllegalArgumentException> { p.destinationPoint(1.0, Double.NaN) } }
        "fraction not finite" { assertFailsWith<IllegalArgumentException> { p.intermediatePointTo(p, Double.NaN) } }
    }

    @Test
    fun `destination keeps datum`() {
        val p = GeodeticPoint(50.065716, -5.713824, datum = Datum.OSGB36)
        assertEquals(Datum.OSGB36, p.destinationPoint(1000.0, 9.0).datum)
        assertEquals(Datum.OSGB36, p.intermediatePointTo(p.copy(lat = 51.0), 0.5)?.datum)
    }

    @Test
    fun `inverse of direct`() {
        val random = Random(1)
        repeat(2000) {
            val datum = Datum.entries.random(random)
            val p = GeodeticPoint(random.nextDouble(-89.0, 89.0), random.nextDouble(-180.0, 180.0), datum = datum)
            val distance = random.nextDouble(1000.0, 19_000_000.0)
            val bearing = random.nextDouble(0.0, 360.0)
            val (q, finalBearing) = p.destination(distance, bearing)
            val geodesic = assertNotNull(p.geodesicTo(q))
            assertEquals(distance, geodesic.distance, 1e-4, "$p to $q")
            // a sideways error of 0.1 mm at either end
            val tolerance = (1e-4 / (6_300_000 * sin(distance / 6_371_000))).toDegrees()
            assertEquals(0.0, Dms.wrap180(bearing - geodesic.initialBearing!!), tolerance, "$p to $q")
            assertEquals(0.0, Dms.wrap180(finalBearing!! - geodesic.finalBearing!!), tolerance, "$p to $q")
        }
    }
}
