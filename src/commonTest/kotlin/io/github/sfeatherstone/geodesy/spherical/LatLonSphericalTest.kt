package io.github.sfeatherstone.geodesy.spherical

import io.github.sfeatherstone.geodesy.D
import io.github.sfeatherstone.geodesy.DM
import io.github.sfeatherstone.geodesy.DMS
import io.github.sfeatherstone.geodesy.Dms
import io.github.sfeatherstone.geodesy.E
import io.github.sfeatherstone.geodesy.HEMISPHERE_AREA
import io.github.sfeatherstone.geodesy.LatLon
import io.github.sfeatherstone.geodesy.N
import io.github.sfeatherstone.geodesy.S
import io.github.sfeatherstone.geodesy.W
import io.github.sfeatherstone.geodesy.cases
import io.github.sfeatherstone.geodesy.heading
import io.github.sfeatherstone.geodesy.internal.EPSILON
import io.github.sfeatherstone.geodesy.internal.toFixed
import io.github.sfeatherstone.geodesy.toExponential
import io.github.sfeatherstone.geodesy.toLat
import io.github.sfeatherstone.geodesy.toPrecision
import io.github.sfeatherstone.geodesy.toText
import io.github.sfeatherstone.geodesy.towards
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LatLonSphericalTest {
    @Test
    fun examples() = cases {
        "constructor" { assertEquals("52.2050°N, 000.1190°E", LatLon(52.205, 0.119).toText()) }
        "parse p2" { assertEquals("52.2050°N, 000.1190°E", LatLon.parse("52.205", "0.119").toText()) }
        "parse p3" { assertEquals("52.2050°N, 000.1190°E", LatLon.parse("52.205, 0.119").toText()) }
        "parse p4" { assertEquals("52.2050°N, 000.1190°E", LatLon.parse("52°12′18.0″N", "000°07′08.4″E").toText()) }
        "parse p5" { assertEquals("52.2050°N, 000.1190°E", LatLon.parse("52°12′18.0″N, 000°07′08.4″E").toText()) }
        "distanceTo d" { assertEquals("404279", LatLon(52.205, 0.119).distanceTo(LatLon(48.857, 2.351)).toFixed(0)) }
        "distanceTo m" { assertEquals("251.2", LatLon(52.205, 0.119).distanceTo(LatLon(48.857, 2.351), 3959.0).toFixed(1)) }
        "initialBearingTo" { assertEquals("156.2", LatLon(52.205, 0.119).initialBearingTo(LatLon(48.857, 2.351))?.toFixed(1)) }
        "finalBearingTo" { assertEquals("157.9", LatLon(52.205, 0.119).finalBearingTo(LatLon(48.857, 2.351))?.toFixed(1)) }
        "midpointTo" { assertEquals("50.5363°N, 001.2746°E", LatLon(52.205, 0.119).midpointTo(LatLon(48.857, 2.351)).toText()) }
        "intermediatePointTo" { assertEquals("51.3721°N, 000.7073°E", LatLon(52.205, 0.119).intermediatePointTo(LatLon(48.857, 2.351), 0.25).toText()) }
        "destinationPoint" { assertEquals("51.5136°N, 000.0983°W", LatLon(51.47788, -0.00147).destinationPoint(7794.0, 300.7).toText()) }
        "intersection" { assertEquals("50.9078°N, 004.5084°E", intersection(LatLon(51.8853, 0.2545) heading 108.547, LatLon(49.0034, 2.5735) heading 32.435)?.toText()) }
        "crossTrackDistanceTo" { assertEquals("-307.5", LatLon(53.2611, -0.7972).crossTrackDistanceTo(LatLon(53.3206, -1.7297) towards LatLon(53.1887, 0.1334)).toFixed(1)) }
        "alongTrackDistanceTo" { assertEquals("62331", LatLon(53.2611, -0.7972).alongTrackDistanceTo(LatLon(53.3206, -1.7297) towards LatLon(53.1887, 0.1334)).toFixed(0)) }
        "rhumbDistanceTo" { assertEquals("40308", LatLon(51.127, 1.338).rhumbDistanceTo(LatLon(50.964, 1.853)).toFixed(0)) }
        "rhumbBearingTo" { assertEquals("116.7", LatLon(51.127, 1.338).rhumbBearingTo(LatLon(50.964, 1.853))?.toFixed(1)) }
        "rhumbDestinationPoint" { assertEquals("50.9642°N, 001.8530°E", LatLon(51.127, 1.338).rhumbDestinationPoint(40300.0, 116.7).toText()) }
        "rhumbMidpointTo" { assertEquals("51.0455°N, 001.5957°E", LatLon(51.127, 1.338).rhumbMidpointTo(LatLon(50.964, 1.853)).toText()) }
        "areaOf" { assertEquals("6.18e+9", areaOf(listOf(LatLon(0.0, 0.0), LatLon(1.0, 0.0), LatLon(0.0, 1.0))).toExponential(2)) }
        "equals" { assertTrue(LatLon(52.205, 0.119) == LatLon(52.205, 0.119)) }
        val greenwich = LatLon(51.47788, -0.00147)
        "toString d" { assertEquals("51.4779°N, 000.0015°W", greenwich.toText()) }
        "toString dms" { assertEquals("51°28′40.37″N, 000°00′05.29″W", greenwich.toText(DMS, 2)) }
        "toString lat,lon" { assertEquals(listOf("51.4779", "-0.0015"), greenwich.formatNumeric().split(",")) }
    }

    @Test
    fun `constructor with strings`() = cases {
        "distanceTo d" { assertEquals("404279", LatLon.parse("52.205", "0.119").distanceTo(LatLon.parse("48.857", "2.351")).toFixed(0)) }
    }

    @Test
    fun `parse fail`() = cases {
        "invalid comma arg" { assertFailsWith<IllegalArgumentException> { LatLon.parse("cam", "bridge") } }
        "single arg str" { assertFailsWith<IllegalArgumentException> { LatLon.parse("cambridge") } }
    }

    @Test
    fun `string formats`() = cases {
        val btTower = LatLon(51.521470, -0.138833)
        "default" { assertEquals("51.5215°N, 000.1388°W", btTower.toText()) }
        "d,6" { assertEquals("51.521470°N, 000.138833°W", btTower.toText(D, 6)) }
        "dm,4" { assertEquals("51°31.2882′N, 000°08.3300′W", btTower.toText(DM, 4)) }
        "dms,2" { assertEquals("51°31′17.29″N, 000°08′19.80″W", btTower.toText(DMS, 2)) }
        "n" { assertEquals("51.5215,-0.1388", btTower.formatNumeric()) }
        "n,6" { assertEquals("51.521470,-0.138833", btTower.formatNumeric(6)) }
    }

    @Test
    fun `alternate point formats`() = cases {
        val cambg = LatLon(52.205, 0.119)
        "distance \"d\"" { assertEquals("4.043e+5", cambg.distanceTo(LatLon.parse("48.857, 2.351")).toPrecision(4)) }
        "distance \"dms\"" { assertEquals("4.043e+5", cambg.distanceTo(LatLon.parse("48°51′25.2″N, 002°21′03.6″E")).toPrecision(4)) }
    }

    @Test
    fun `dist brng dest`() = cases {
        val cambg = LatLon(52.205, 0.119)
        val paris = LatLon(48.857, 2.351)
        "distance" { assertEquals("4.043e+5", cambg.distanceTo(paris).toPrecision(4)) }
        "distance (miles)" { assertEquals("251.2", cambg.distanceTo(paris, 3959.0).toPrecision(4)) }
        "initial bearing" { assertEquals("156.2", cambg.initialBearingTo(paris)?.toFixed(1)) }
        "final bearing" { assertEquals("157.9", cambg.finalBearingTo(paris)?.toFixed(1)) }
        "initial brng coinc" { assertNull(cambg.initialBearingTo(cambg)) }
        "final brng coinc" { assertNull(cambg.finalBearingTo(cambg)) }
        "bearing (reverse)" { assertEquals("337.9", paris.initialBearingTo(cambg)?.toFixed(1)) }
        "midpoint" { assertEquals("50.5363°N, 001.2746°E", cambg.midpointTo(paris).toText()) }
        "int.point" { assertEquals("51.3721°N, 000.7073°E", cambg.intermediatePointTo(paris, 0.25).toText()) }
        "int.point coinc" { assertEquals("52.2050°N, 000.1190°E", cambg.intermediatePointTo(cambg, 0.25).toText()) }
        val greenwich = LatLon(51.47788, -0.00147)
        val dist = 7794.0
        val brng = 300.7
        "destination" { assertEquals("51.5136°N, 000.0983°W", greenwich.destinationPoint(dist, brng).toText()) }
        "destination r" { assertEquals("51.5136°N, 000.0983°W", greenwich.destinationPoint(dist, brng, 6371000.0).toText()) }
    }

    @Test
    fun intersection() = cases {
        val N = 0.0
        val E = 90.0
        val S = 180.0
        val W = 270.0
        "toward 1,1 N,E nearest" { assertEquals("00.9998°N, 001.0000°E", intersection(LatLon(0.0, 1.0) heading N, LatLon(1.0, 0.0) heading E)?.toText()) }
        "toward 1,1 E,N nearest" { assertEquals("00.9998°N, 001.0000°E", intersection(LatLon(1.0, 0.0) heading E, LatLon(0.0, 1.0) heading N)?.toText()) }
        "toward 1,1 N,E antipodal" { assertNull(intersection(LatLon(2.0, 1.0) heading N, LatLon(1.0, 0.0) heading E)) }
        "toward/away 1,1 N,W antipodal" { assertNull(intersection(LatLon(0.0, 1.0) heading N, LatLon(1.0, 0.0) heading W)) }
        "toward/away 1,1 W,N antipodal" { assertNull(intersection(LatLon(1.0, 0.0) heading W, LatLon(0.0, 1.0) heading N)) }
        "toward/away 1,1 S,E antipodal" { assertNull(intersection(LatLon(0.0, 1.0) heading S, LatLon(1.0, 0.0) heading E)) }
        "toward/away 1,1 E,S antipodal" { assertNull(intersection(LatLon(1.0, 0.0) heading E, LatLon(0.0, 1.0) heading S)) }
        "away 1,1 S,W antipodal" { assertEquals("00.9998°S, 179.0000°W", intersection(LatLon(0.0, 1.0) heading S, LatLon(1.0, 0.0) heading W)?.toText()) }
        "away 1,1 W,S antipodal" { assertEquals("00.9998°S, 179.0000°W", intersection(LatLon(1.0, 0.0) heading W, LatLon(0.0, 1.0) heading S)?.toText()) }

        "1E/90E N,E antipodal" { assertNull(intersection(LatLon(0.0, 1.0) heading N, LatLon(1.0, 90.0) heading E)) }
        "1E/90E N,E nearest" { assertEquals("00.0175°N, 179.0000°W", intersection(LatLon(0.0, 1.0) heading N, LatLon(1.0, 92.0) heading E)?.toText()) }

        // the JavaScript version rejects these mixtures, but for no reason other than its parameter types
        "brng+end 1a" { assertEquals("01.0003°N, 002.0000°E", intersection(LatLon(1.0, 0.0) towards LatLon(1.0, 3.0), LatLon(2.0, 2.0) heading S)?.toText()) }
        "brng+end 1b" { assertEquals("01.0003°N, 002.0000°E", intersection(LatLon(2.0, 2.0) heading S, LatLon(1.0, 0.0) towards LatLon(1.0, 3.0))?.toText()) }

        "coincident" { assertEquals("01.0000°N, 001.0000°E", intersection(LatLon(1.0, 1.0) heading N, LatLon(1.0, 1.0) heading E)?.toText()) }

        val stn = LatLon(51.8853, 0.2545)
        val cdg = LatLon(49.0034, 2.5735)
        "stn-cdg-bxl" { assertEquals("50.9078°N, 004.5084°E", intersection(stn heading 108.547, cdg heading 32.435)?.toText()) }

        "rounding errors" { assertEquals("50.4921°N, 001.3612°E", intersection(LatLon(51.0, 0.0) heading 120.0, LatLon(50.0, 0.0) heading 60.0)?.toText()) }
        // at the pole, where longitude is arbitrary (and depends on the last bit of the trigonometric functions)
        "rounding: φ3 requires clamp #71" { assertEquals("90.0000°S", toLat(intersection(LatLon(-77.6966041375563, 18.2812500000000) heading 179.99999999999994, LatLon(89.0, 180.0) heading 180.0)!!.lat)) }
    }

    @Test
    fun `cross-track along-track`() = cases {
        "cross-track p" { assertEquals("-1.112e+6", LatLon(10.0, 1.0).crossTrackDistanceTo(LatLon(0.0, 0.0) towards LatLon(0.0, 2.0)).toPrecision(4)) }

        val bradwell = LatLon(53.3206, -1.7297)
        val dunham = LatLon(53.2611, -0.7972)
        val partney = LatLon(53.1887, 0.1334)
        "cross-track" { assertEquals("-307.5", dunham.crossTrackDistanceTo(bradwell towards partney).toPrecision(4)) }
        "along-track" { assertEquals("6.233e+4", dunham.alongTrackDistanceTo(bradwell towards partney).toPrecision(4)) }

        "cross-track NE" { assertEquals("-1.112e+5", LatLon(1.0, 1.0).crossTrackDistanceTo(LatLon(0.0, 0.0) towards LatLon(0.0, 2.0)).toPrecision(4)) }
        "cross-track SE" { assertEquals("1.112e+5", LatLon(-1.0, 1.0).crossTrackDistanceTo(LatLon(0.0, 0.0) towards LatLon(0.0, 2.0)).toPrecision(4)) }
        "cross-track SW?" { assertEquals("1.112e+5", LatLon(-1.0, -1.0).crossTrackDistanceTo(LatLon(0.0, 0.0) towards LatLon(0.0, 2.0)).toPrecision(4)) }
        "cross-track NW?" { assertEquals("-1.112e+5", LatLon(1.0, -1.0).crossTrackDistanceTo(LatLon(0.0, 0.0) towards LatLon(0.0, 2.0)).toPrecision(4)) }

        "along-track NE" { assertEquals("1.112e+5", LatLon(1.0, 1.0).alongTrackDistanceTo(LatLon(0.0, 0.0) towards LatLon(0.0, 2.0)).toPrecision(4)) }
        "along-track SE" { assertEquals("1.112e+5", LatLon(-1.0, 1.0).alongTrackDistanceTo(LatLon(0.0, 0.0) towards LatLon(0.0, 2.0)).toPrecision(4)) }
        "along-track SW" { assertEquals("-1.112e+5", LatLon(-1.0, -1.0).alongTrackDistanceTo(LatLon(0.0, 0.0) towards LatLon(0.0, 2.0)).toPrecision(4)) }
        "along-track NW" { assertEquals("-1.112e+5", LatLon(1.0, -1.0).alongTrackDistanceTo(LatLon(0.0, 0.0) towards LatLon(0.0, 2.0)).toPrecision(4)) }

        "cross-track coinc" { assertEquals(0.0, LatLon(10.0, 0.0).crossTrackDistanceTo(LatLon(10.0, 0.0) towards LatLon(0.0, 2.0))) }
        "along-track coinc" { assertEquals(0.0, LatLon(10.0, 0.0).alongTrackDistanceTo(LatLon(10.0, 0.0) towards LatLon(0.0, 2.0))) }
    }

    @Test
    fun misc() = cases {
        "Clairaut 0°" { assertEquals(90.0, LatLon(0.0, 0.0).maxLatitude(0.0)) }
        "Clairaut 1°" { assertEquals(89.0, LatLon(0.0, 0.0).maxLatitude(1.0)) }
        "Clairaut 90°" { assertEquals(0.0, LatLon(0.0, 0.0).maxLatitude(90.0)) }

        val parallels = crossingParallels(LatLon(0.0, 0.0) towards LatLon(60.0, 30.0), 30.0)
        "parallels 1" { assertEquals("30°00′00″N, 009°35′39″E", LatLon(30.0, parallels!!.lon1).toText(DMS)) }
        "parallels 2" { assertEquals("30°00′00″N, 170°24′21″E", LatLon(30.0, parallels!!.lon2).toText(DMS)) }
        "parallels -" { assertNull(crossingParallels(LatLon(0.0, 0.0) towards LatLon(10.0, 60.0), 60.0)) }
        "parallels coinc" { assertNull(crossingParallels(LatLon(0.0, 0.0) towards LatLon(0.0, 0.0), 0.0)) }
    }

    @Test
    fun `area – polygon-based`() = cases {
        val polyTriangle = listOf(LatLon(1.0, 1.0), LatLon(2.0, 1.0), LatLon(1.0, 2.0))
        val polySquareCw = listOf(LatLon(1.0, 1.0), LatLon(2.0, 1.0), LatLon(2.0, 2.0), LatLon(1.0, 2.0))
        val polySquareCcw = listOf(LatLon(1.0, 1.0), LatLon(1.0, 2.0), LatLon(2.0, 2.0), LatLon(2.0, 1.0))
        val polyOctant = listOf(LatLon(0.0, EPSILON), LatLon(90.0, 0.0), LatLon(0.0, 90.0 - EPSILON))
        val polyOctantS = listOf(LatLon(-EPSILON, EPSILON), LatLon(90.0, 0.0), LatLon(-EPSILON, 90.0 - EPSILON))
        val polyQuadrant = listOf(LatLon(EPSILON, EPSILON), LatLon(90.0, EPSILON), LatLon(EPSILON, 180.0 - EPSILON), LatLon(EPSILON, 90.0))
        val polyHemiE = listOf(LatLon(EPSILON, EPSILON), LatLon(90.0 - EPSILON, 0.0), LatLon(90.0 - EPSILON, 180.0), LatLon(EPSILON, 180.0), LatLon(-EPSILON, 180.0), LatLon(-90.0 + EPSILON, 180.0), LatLon(-90.0 + EPSILON, 0.0), LatLon(-EPSILON, EPSILON))
        val polyPole = listOf(LatLon(89.0, 0.0), LatLon(89.0, 120.0), LatLon(89.0, -120.0))
        val polyConcave = listOf(LatLon(1.0, 1.0), LatLon(5.0, 1.0), LatLon(5.0, 3.0), LatLon(1.0, 3.0), LatLon(3.0, 2.0))

        "triangle area" { assertEquals("6181527888", areaOf(polyTriangle).toFixed(0)) }
        "triangle area radius" { assertEquals("6181527888", areaOf(polyTriangle, 6371000.0).toFixed(0)) }
        "triangle area closed" { assertEquals("6181527888", areaOf(polyTriangle + polyTriangle[0]).toFixed(0)) }
        "square cw area" { assertEquals("12360230987", areaOf(polySquareCw).toFixed(0)) }
        "square ccw area" { assertEquals("12360230987", areaOf(polySquareCcw).toFixed(0)) }
        "octant area" { assertEquals((HEMISPHERE_AREA / 4).toFixed(1), areaOf(polyOctant).toFixed(1)) }
        "super-octant area" { assertEquals((HEMISPHERE_AREA / 4).toFixed(1), areaOf(polyOctantS).toFixed(1)) }
        "quadrant area" { assertEquals(HEMISPHERE_AREA / 2, areaOf(polyQuadrant)) }
        "hemisphere area" { assertEquals(HEMISPHERE_AREA.toFixed(1), areaOf(polyHemiE).toFixed(1)) }
        "pole area" { assertEquals("16063139192", areaOf(polyPole).toFixed(0)) }
        "concave area" { assertEquals("74042699236", areaOf(polyConcave).toFixed(0)) }
    }

    @Test
    fun `Ed Williams`() = cases {
        val lax = LatLon(Dms.parse("33° 57′N"), Dms.parse("118° 24′W"))
        val jfk = LatLon(Dms.parse("40° 38′N"), Dms.parse("073° 47′W"))
        val r = 180.0 * 60.0 / PI // earth radius in nautical miles
        "distance nm" { assertEquals("2144", lax.distanceTo(jfk, r).toPrecision(4)) }
        "bearing" { assertEquals("66", lax.initialBearingTo(jfk)?.toPrecision(2)) }
        "intermediate" { assertEquals("34°37′N, 116°33′W", lax.intermediatePointTo(jfk, 100.0 / 2144.0).toText(DM, 0)) }
        val d = LatLon(Dms.parse("34:30N"), Dms.parse("116:30W"))
        "cross-track" { assertEquals("7.4523", d.crossTrackDistanceTo(lax towards jfk, r).toPrecision(5)) }
        "along-track" { assertEquals("99.588", d.alongTrackDistanceTo(lax towards jfk, r).toPrecision(5)) }
        "intermediate" { assertEquals("38°40.167′N, 101°37.570′W", lax.intermediatePointTo(jfk, 0.4).toText(DM, 3)) }
        val reo = LatLon(Dms.parse("42.600N"), Dms.parse("117.866W"))
        val bke = LatLon(Dms.parse("44.840N"), Dms.parse("117.806W"))
        "intersection" { assertEquals("43.572°N, 116.189°W", intersection(reo heading 51.0, bke heading 137.0)?.toText(D, 3)) }
    }

    @Test
    fun `rhumb lines`() = cases {
        val dov = LatLon(51.127, 1.338)
        val cal = LatLon(50.964, 1.853)
        "distance" { assertEquals("4.031e+4", dov.rhumbDistanceTo(cal).toPrecision(4)) }
        "distance r" { assertEquals("4.031e+4", dov.rhumbDistanceTo(cal, 6371000.0).toPrecision(4)) }
        "dist E-W (Δψ < 10⁻¹²)" { assertEquals("2.224e+5", LatLon(1.0, -1.0).rhumbDistanceTo(LatLon(1.0, 1.0)).toPrecision(4)) }
        "dist @ -90° (Δψ → ∞)" { assertEquals("1.001e+7", LatLon(-90.0, 0.0).rhumbDistanceTo(LatLon(0.0, 0.0)).toPrecision(4)) }
        "distance dateline E-W" { assertEquals(LatLon(1.0, 1.0).rhumbDistanceTo(LatLon(1.0, -1.0)).toFixed(6), LatLon(1.0, -179.0).rhumbDistanceTo(LatLon(1.0, 179.0)).toFixed(6)) }
        "bearing" { assertEquals("116.7", dov.rhumbBearingTo(cal)?.toFixed(1)) }
        "bearing dateline" { assertEquals(270.0, LatLon(1.0, -179.0).rhumbBearingTo(LatLon(1.0, 179.0))) }
        "bearing dateline" { assertEquals(90.0, LatLon(1.0, 179.0).rhumbBearingTo(LatLon(1.0, -179.0))) }
        "bearing coincident" { assertNull(dov.rhumbBearingTo(dov)) }
        "dest’n" { assertEquals("50.9641°N, 001.8531°E", dov.rhumbDestinationPoint(40310.0, 116.7).toText()) }
        "dest’n" { assertEquals("50.9641°N, 001.8531°E", dov.rhumbDestinationPoint(40310.0, 116.7, 6371000.0).toText()) }
        "dest’n" { assertEquals("01.0000°N, 002.0000°E", LatLon(1.0, 1.0).rhumbDestinationPoint(111178.0, 90.0).toText()) }
        "dest’n dateline" { assertEquals("01.0000°N, 179.0000°W", LatLon(1.0, 179.0).rhumbDestinationPoint(222356.0, 90.0).toText()) }
        "dest’n dateline" { assertEquals("01.0000°N, 179.0000°E", LatLon(1.0, -179.0).rhumbDestinationPoint(222356.0, 270.0).toText()) }
        "midpoint" { assertEquals("51.0455°N, 001.5957°E", dov.rhumbMidpointTo(cal).toText()) }
        "midpoint dateline" { assertEquals("01.0000°N, 179.5000°E", LatLon(1.0, -179.0).rhumbMidpointTo(LatLon(1.0, 178.0)).toText()) }
    }

    @Test
    fun equality() = cases {
        "equals true" { assertTrue(LatLon(52.205, 0.119) == LatLon(52.205, 0.119)) }
        "equals false" { assertFalse(LatLon(52.206, 0.119) == LatLon(52.205, 0.119)) }
    }
}
