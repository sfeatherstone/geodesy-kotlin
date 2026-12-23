package io.github.sfeatherstone.geodesy.nvector

import io.github.sfeatherstone.geodesy.D
import io.github.sfeatherstone.geodesy.DM
import io.github.sfeatherstone.geodesy.DMS
import io.github.sfeatherstone.geodesy.Dms
import io.github.sfeatherstone.geodesy.E
import io.github.sfeatherstone.geodesy.HEMISPHERE_AREA
import io.github.sfeatherstone.geodesy.LatLon
import io.github.sfeatherstone.geodesy.N
import io.github.sfeatherstone.geodesy.S
import io.github.sfeatherstone.geodesy.Vector3d
import io.github.sfeatherstone.geodesy.W
import io.github.sfeatherstone.geodesy.cases
import io.github.sfeatherstone.geodesy.heading
import io.github.sfeatherstone.geodesy.internal.EPSILON
import io.github.sfeatherstone.geodesy.internal.toFixed
import io.github.sfeatherstone.geodesy.toExponential
import io.github.sfeatherstone.geodesy.toPrecision
import io.github.sfeatherstone.geodesy.toText
import io.github.sfeatherstone.geodesy.towards
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LatLonNvectorSphericalTest {
    @Test
    fun examples() = cases {
        "constructor" { assertEquals("52.2050°N, 000.1190°E", LatLon(52.205, 0.119).toText()) }
        "toNvector" { assertEquals("[0.500,0.500,0.707]", LatLon(45.0, 45.0).toNvector().format()) }
        "greatCircle" { assertEquals("[-0.794,0.129,0.594]", LatLon(53.3206, -1.7297).greatCircle(96.0).format()) }
        "distanceTo" { assertEquals("404279", LatLon(52.205, 0.119).distanceTo(LatLon(48.857, 2.351)).toFixed(0)) }
        "initialBearingTo" { assertEquals("156.2", LatLon(52.205, 0.119).initialBearingTo(LatLon(48.857, 2.351))?.toFixed(1)) }
        "finalBearingTo" { assertEquals("157.9", LatLon(52.205, 0.119).finalBearingTo(LatLon(48.857, 2.351))?.toFixed(1)) }
        "midpointTo" { assertEquals("50.5363°N, 001.2746°E", LatLon(52.205, 0.119).midpointTo(LatLon(48.857, 2.351)).toText()) }
        "intermediatePointTo" { assertEquals("51.3721°N, 000.7073°E", LatLon(52.205, 0.119).intermediatePointTo(LatLon(48.857, 2.351), 0.25).toText()) }
        "intermediatePointOnChordTo" { assertEquals("51.3723°N, 000.7072°E", LatLon(52.205, 0.119).intermediatePointOnChordTo(LatLon(48.857, 2.351), 0.25).toText()) }
        "destinationPoint" { assertEquals("51.5136°N, 000.0983°W", LatLon(51.47788, -0.00147).destinationPoint(7794.0, 300.7).toText()) }
        "intersection" { assertEquals("50.9078°N, 004.5084°E", intersection(LatLon(51.8853, 0.2545) heading 108.547, LatLon(49.0034, 2.5735) heading 32.435)?.toText()) }
        "crossTrackDistanceTo" { assertEquals("-307.5", LatLon(53.2611, -0.7972).crossTrackDistanceTo(LatLon(53.3206, -1.7297) towards LatLon(53.1887, 0.1334)).toFixed(1)) }
        "alongTrackDistanceTo" { assertEquals("62331", LatLon(53.2611, -0.7972).alongTrackDistanceTo(LatLon(53.3206, -1.7297) towards LatLon(53.1887, 0.1334)).toFixed(0)) }
        "nearestPointOnSegment 1" { assertEquals("51.0004°N, 001.9000°E", LatLon(51.0, 1.9).nearestPointOn(LatLon(51.0, 1.0) towards LatLon(51.0, 2.0)).toText()) }
        "nearestPointOnSegment 2" { assertEquals("51.0000°N, 002.0000°E", LatLon(51.0, 2.1).nearestPointOn(LatLon(51.0, 1.0) towards LatLon(51.0, 2.0)).toText()) }
        "isWithinExtent t" { assertTrue(LatLon(52.0, 1.0).isWithinExtentOf(LatLon(51.0, 1.0) towards LatLon(52.0, 2.0))) }
        "isWithinExtent f" { assertFalse(LatLon(51.0, 0.0).isWithinExtentOf(LatLon(51.0, 1.0) towards LatLon(52.0, 2.0))) }
        "triangulate" { assertEquals("51.1297°N, 001.3214°E", triangulate(LatLon(50.7175, 1.65139) heading 333.3508, LatLon(50.9250, 1.7094) heading 310.1414).toText()) }
        "trilaterate" { assertEquals("00.9985°N, 000.9986°E", trilaterate(Range(LatLon(0.0, 0.0), 157000.0), Range(LatLon(0.0, 1.0), 111000.0), Range(LatLon(1.0, 0.0), 111000.0))?.toText()) }
        val bounds = listOf(LatLon(45.0, 1.0), LatLon(45.0, 2.0), LatLon(46.0, 2.0), LatLon(46.0, 1.0))
        "isEnclosedBy" { assertTrue(LatLon(45.1, 1.1).isEnclosedBy(bounds)) }
        "areaOf" { assertEquals("6.18e+9", areaOf(listOf(LatLon(0.0, 0.0), LatLon(1.0, 0.0), LatLon(0.0, 1.0))).toExponential(2)) }
        "centreOf" { assertEquals("00.5000°N, 000.5000°E", centreOf(listOf(LatLon(0.0, 0.0), LatLon(1.0, 0.0), LatLon(1.0, 1.0), LatLon(0.0, 1.0))).toText()) }
        "meanOf" { assertEquals("02.0001°N, 002.0000°E", meanOf(listOf(LatLon(1.0, 1.0), LatLon(4.0, 2.0), LatLon(1.0, 3.0))).toText()) }
        "equals" { assertTrue(LatLon(52.205, 0.119) == LatLon(52.205, 0.119)) }
        val greenwich = LatLon(51.47788, -0.00147)
        "toString d" { assertEquals("51.4779°N, 000.0015°W", greenwich.toText()) }
        "toString dms" { assertEquals("51°28′40.37″N, 000°00′05.29″W", greenwich.toText(DMS, 2)) }
        "toString lat,lon" { assertEquals(listOf("51.4779", "-0.0015"), greenwich.formatNumeric().split(",")) }
    }

    @Test
    fun `examples – NvectorSpherical`() = cases {
        "constructor/toString" { assertEquals("[0.500,0.500,0.707]", Vector3d(0.5000, 0.5000, 0.7071).format()) }
        "toLatLon" { assertEquals("45.0°N, 045.0°E", Vector3d(0.5000, 0.5000, 0.7071).toLatLon().toText(D, 1)) }
    }

    @Test
    fun `constructor with strings`() = cases {
        "distanceTo d" { assertEquals("404279", LatLon.parse("52.205", "0.119").distanceTo(LatLon.parse("48.857", "2.351")).toFixed(0)) }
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
    fun `great circle`() = cases {
        "great circle" { assertEquals("[-0.794,0.129,0.594]", LatLon(53.3206, -1.7297).greatCircle(96.0).format()) }
        "gc from vector" { assertEquals("[-0.794,0.129,0.594]", LatLon(53.3206, -1.7297).toNvector().greatCircle(96.0).format()) }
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
        "int.pt" { assertEquals("22.5000°N, 090.0000°E", LatLon(90.0, 0.0).intermediatePointTo(LatLon(0.0, 90.0), 0.75).toText()) }
        "int.pt chord" { assertEquals("18.4349°N, 090.0000°E", LatLon(90.0, 0.0).intermediatePointOnChordTo(LatLon(0.0, 90.0), 0.75).toText()) }
        val greenwich = LatLon(51.47788, -0.00147)
        val dist = 7794.0
        val brng = 300.7
        "destination" { assertEquals("51.5136°N, 000.0983°W", greenwich.destinationPoint(dist, brng).toText()) }
        "destination r" { assertEquals("51.5136°N, 000.0983°W", greenwich.destinationPoint(dist, brng, 6371000.0).toText()) }
    }

    @Test
    fun `intersection by bearings`() = cases {
        val N = 0.0
        val E = 90.0
        val S = 180.0
        val W = 270.0
        "toward 1,1 N,E nearest" { assertEquals("00.9998°N, 001.0000°E", intersection(LatLon(0.0, 1.0) heading N, LatLon(1.0, 0.0) heading E)?.toText()) }
        "toward 1,1 E,N nearest" { assertEquals("00.9998°N, 001.0000°E", intersection(LatLon(1.0, 0.0) heading E, LatLon(0.0, 1.0) heading N)?.toText()) }
        "toward 1,1 N,E antipodal" { assertEquals("00.9998°S, 179.0000°W", intersection(LatLon(2.0, 1.0) heading N, LatLon(1.0, 0.0) heading E)?.toText()) }
        "toward/away 1,1 N,W antipodal" { assertEquals("00.9998°S, 179.0000°W", intersection(LatLon(0.0, 1.0) heading N, LatLon(1.0, 0.0) heading W)?.toText()) }
        "toward/away 1,1 W,N antipodal" { assertEquals("00.9998°S, 179.0000°W", intersection(LatLon(1.0, 0.0) heading W, LatLon(0.0, 1.0) heading N)?.toText()) }
        "toward/away 1,1 S,E antipodal" { assertEquals("00.9998°S, 179.0000°W", intersection(LatLon(0.0, 1.0) heading S, LatLon(1.0, 0.0) heading E)?.toText()) }
        "toward/away 1,1 E,S antipodal" { assertEquals("00.9998°S, 179.0000°W", intersection(LatLon(1.0, 0.0) heading E, LatLon(0.0, 1.0) heading S)?.toText()) }
        "away 1,1 S,W antipodal" { assertEquals("00.9998°S, 179.0000°W", intersection(LatLon(0.0, 1.0) heading S, LatLon(1.0, 0.0) heading W)?.toText()) }
        "away 1,1 W,S antipodal" { assertEquals("00.9998°S, 179.0000°W", intersection(LatLon(1.0, 0.0) heading W, LatLon(0.0, 1.0) heading S)?.toText()) }

        "1E/90E N,E antipodal" { assertEquals("00.0175°S, 179.0000°W", intersection(LatLon(0.0, 1.0) heading N, LatLon(1.0, 90.0) heading E)?.toText()) }
        "1E/90E N,E nearest" { assertEquals("00.0175°N, 179.0000°W", intersection(LatLon(0.0, 1.0) heading N, LatLon(1.0, 92.0) heading E)?.toText()) }

        "brng+end 1a" { assertEquals("01.0003°N, 002.0000°E", intersection(LatLon(1.0, 0.0) towards LatLon(1.0, 3.0), LatLon(2.0, 2.0) heading S)?.toText()) }
        "brng+end 1b" { assertEquals("01.0003°N, 002.0000°E", intersection(LatLon(2.0, 2.0) heading S, LatLon(1.0, 0.0) towards LatLon(1.0, 3.0))?.toText()) }
        "brng+end 2a" { assertEquals("01.0003°S, 178.0000°W", intersection(LatLon(1.0, 0.0) towards LatLon(1.0, 3.0), LatLon(2.0, 2.0) heading N)?.toText()) }
        "brng+end 2b" { assertEquals("01.0003°S, 178.0000°W", intersection(LatLon(2.0, 2.0) heading N, LatLon(1.0, 0.0) towards LatLon(1.0, 3.0))?.toText()) }

        "end+end in limits" { assertEquals("02.4994°N, 002.5000°E", intersection(LatLon(1.0, 1.0) towards LatLon(2.0, 2.0), LatLon(1.0, 4.0) towards LatLon(2.0, 3.0))?.toText()) }
        "end+end beyond limits" { assertNull(segmentIntersection(LatLon(1.0, 1.0) towards LatLon(2.0, 2.0), LatLon(1.0, 4.0) towards LatLon(2.0, 3.0))) }

        "coincident" { assertEquals("01.0000°N, 001.0000°E", intersection(LatLon(1.0, 1.0) heading N, LatLon(1.0, 1.0) heading E)?.toText()) }

        val stn = LatLon(51.8853, 0.2545)
        val cdg = LatLon(49.0034, 2.5735)
        "stn-cdg-bxl" { assertEquals("50.9078°N, 004.5084°E", intersection(stn heading 108.547, cdg heading 32.435)?.toText()) }

        "rounding errors" { assertEquals("50.4921°N, 001.3612°E", intersection(LatLon(51.0, 0.0) heading 120.0, LatLon(50.0, 0.0) heading 60.0)?.toText()) }
    }

    @Test
    fun `intersection by endpoints`() = cases {
        "standard" { assertEquals("42.95°N, 007.08°W", segmentIntersection(LatLon(70.0, 0.0) towards LatLon(10.0, -10.0), LatLon(30.0, -40.0) towards LatLon(45.0, 10.0))?.toText(D, 2)) }
        "flipped (antipode)" { assertEquals("42.95°N, 007.08°W", segmentIntersection(LatLon(10.0, -10.0) towards LatLon(70.0, 0.0), LatLon(30.0, -40.0) towards LatLon(45.0, 10.0))?.toText(D, 2)) }
        "no intersection" { assertNull(segmentIntersection(LatLon(30.0, -40.0) towards LatLon(10.0, -10.0), LatLon(70.0, 0.0) towards LatLon(45.0, 10.0))) }
        "points far apart" { assertEquals("00.00°N, 000.00°E", segmentIntersection(LatLon(89.99, 0.0) towards LatLon(-89.99, 0.0), LatLon(0.0, -89.99) towards LatLon(0.0, 89.99))?.toText(D, 2)) }
        "points far apart 2 (!)" { assertEquals("00.00°N, 000.00°E", segmentIntersection(LatLon(89.99, 0.0) towards LatLon(-89.99, 0.0), LatLon(0.0, 0.0) towards LatLon(0.0, -1.0))?.toText(D, 2)) }
        "B=A" { assertNull(segmentIntersection(LatLon(70.0, 0.0) towards LatLon(70.0, 0.0), LatLon(30.0, -40.0) towards LatLon(45.0, 10.0))) }
        "C=A" { assertEquals("70.00°N, 000.00°E", segmentIntersection(LatLon(70.0, 0.0) towards LatLon(10.0, -10.0), LatLon(70.0, 0.0) towards LatLon(45.0, 10.0))?.toText(D, 2)) }
        "D=A" { assertEquals("70.00°N, 000.00°E", segmentIntersection(LatLon(70.0, 0.0) towards LatLon(10.0, -10.0), LatLon(30.0, -40.0) towards LatLon(70.0, 0.0))?.toText(D, 2)) }
        "D=C" { assertNull(segmentIntersection(LatLon(70.0, 0.0) towards LatLon(10.0, -10.0), LatLon(30.0, -40.0) towards LatLon(30.0, -40.0))) }
        "C & D antipodal (!)" { assertEquals("28.01°N, 008.63°W", segmentIntersection(LatLon(70.0, 0.0) towards LatLon(10.0, -10.0), LatLon(30.0, -40.0) towards LatLon(-30.0, 140.0))?.toText(D, 2)) }
        "touching" { assertNull(segmentIntersection(LatLon(20.0, 10.016123042797354) towards LatLon(65.16582155142366, 26.74662279421412), LatLon(-20.0, 11.317794657829324) towards LatLon(39.84003041891316, 14.310519883938444))) }
        "colinear" { assertEquals("70.00°N, 000.00°E", segmentIntersection(LatLon(70.0, 0.0) towards LatLon(10.0, -10.0), LatLon(70.0, 0.0) towards LatLon(82.06656745045608, 18.279023657167595))?.toText(D, 2)) }
        "orthogonal" { assertNull(segmentIntersection(LatLon(0.0, 0.0) towards LatLon(90.0, 0.0), LatLon(0.0, 70.0) towards LatLon(0.0, 90.0))) }
        "orthogonal flipped" { assertNull(segmentIntersection(LatLon(90.0, 0.0) towards LatLon(0.0, 0.0), LatLon(0.0, 70.0) towards LatLon(0.0, 90.0))) }
    }

    @Test
    fun `cross-track along-track`() = cases {
        "cross-track end-p" { assertEquals("-1.112e+6", LatLon(10.0, 1.0).crossTrackDistanceTo(LatLon(0.0, 0.0) towards LatLon(0.0, 2.0)).toPrecision(4)) }
        "cross-track brng" { assertEquals("-1.112e+6", LatLon(10.0, 0.0).crossTrackDistanceTo(LatLon(0.0, 0.0) heading 90.0).toPrecision(4)) }
        "cross-track -" { assertEquals("1.112e+6", LatLon(10.0, 0.0).crossTrackDistanceTo(LatLon(0.0, 0.0) heading 270.0).toPrecision(4)) }

        val bradwell = LatLon(53.3206, -1.7297)
        val dunham = LatLon(53.2611, -0.7972)
        val partney = LatLon(53.1887, 0.1334)
        "cross-track" { assertEquals("-307.5", dunham.crossTrackDistanceTo(bradwell towards partney).toPrecision(4)) }
        "along-track end-p" { assertEquals("6.233e+4", dunham.alongTrackDistanceTo(bradwell towards partney).toPrecision(4)) }
        "along-track brng" { assertEquals("6.233e+4", dunham.alongTrackDistanceTo(bradwell heading 96.0).toPrecision(4)) }

        "cross-track NE" { assertEquals("-1.112e+5", LatLon(1.0, 1.0).crossTrackDistanceTo(LatLon(0.0, 0.0) towards LatLon(0.0, 2.0)).toPrecision(4)) }
        "cross-track SE" { assertEquals("1.112e+5", LatLon(-1.0, 1.0).crossTrackDistanceTo(LatLon(0.0, 0.0) towards LatLon(0.0, 2.0)).toPrecision(4)) }
        "cross-track SW?" { assertEquals("1.112e+5", LatLon(-1.0, -1.0).crossTrackDistanceTo(LatLon(0.0, 0.0) towards LatLon(0.0, 2.0)).toPrecision(4)) }
        "cross-track NW?" { assertEquals("-1.112e+5", LatLon(1.0, -1.0).crossTrackDistanceTo(LatLon(0.0, 0.0) towards LatLon(0.0, 2.0)).toPrecision(4)) }
        "along-track NE" { assertEquals("1.112e+5", LatLon(1.0, 1.0).alongTrackDistanceTo(LatLon(0.0, 0.0) towards LatLon(0.0, 2.0)).toPrecision(4)) }
        "along-track SE" { assertEquals("1.112e+5", LatLon(-1.0, 1.0).alongTrackDistanceTo(LatLon(0.0, 0.0) towards LatLon(0.0, 2.0)).toPrecision(4)) }
        "along-track SW" { assertEquals("-1.112e+5", LatLon(-1.0, -1.0).alongTrackDistanceTo(LatLon(0.0, 0.0) towards LatLon(0.0, 2.0)).toPrecision(4)) }
        "along-track NW" { assertEquals("-1.112e+5", LatLon(1.0, -1.0).alongTrackDistanceTo(LatLon(0.0, 0.0) towards LatLon(0.0, 2.0)).toPrecision(4)) }

        "cross-track brng w-e" { assertEquals("-1.112e+5", LatLon(1.0, 0.0).crossTrackDistanceTo(LatLon(0.0, 0.0) heading 90.0).toPrecision(4)) }
        "cross-track brng e-w" { assertEquals("1.112e+5", LatLon(1.0, 0.0).crossTrackDistanceTo(LatLon(0.0, 0.0) heading 270.0).toPrecision(4)) }

        "cross-track coinc" { assertEquals(0.0, LatLon(10.0, 0.0).crossTrackDistanceTo(LatLon(10.0, 0.0) heading 0.0)) }
        "along-track coinc" { assertEquals(0.0, LatLon(10.0, 0.0).crossTrackDistanceTo(LatLon(10.0, 0.0) heading 0.0)) }
    }

    @Test
    fun `nearest point`() = cases {
        "nearestPointOnSegment antip" { assertEquals("00.0000°N, 020.0000°E", LatLon(10.0, -140.0).nearestPointOn(LatLon(0.0, 20.0) towards LatLon(0.0, 40.0)).toText()) }
    }

    @Test
    fun `within extent`() = cases {
        "isWithinExtent coincident" { assertFalse(LatLon(51.0, 0.0).isWithinExtentOf(LatLon(51.0, 1.0) towards LatLon(51.0, 1.0))) }
    }

    @Test
    fun trilaterate() = cases {
        val p1 = LatLon(37.418436, -121.963477)
        val d1 = 265.710701754
        val p2 = LatLon(37.417243, -121.961889)
        val d2 = 234.592423446
        val p3 = LatLon(37.418692, -121.960194)
        val d3 = 54.8954278262
        "gis.stackexchange" { assertEquals("37.419078°N, 121.960579°W", trilaterate(Range(p1, d1), Range(p2, d2), Range(p3, d3))?.toText(D, 6)) }
        "coincident" { assertNull(trilaterate(Range(p1, d1), Range(p1, d2), Range(p1, d3))) }
    }

    @Test
    fun `area centre enclosed – polygon-based`() = cases {
        val polyTriangle = listOf(LatLon(1.0, 1.0), LatLon(2.0, 1.0), LatLon(1.0, 2.0))
        val polySquare = listOf(LatLon(1.0, 1.0), LatLon(2.0, 1.0), LatLon(2.0, 2.0), LatLon(1.0, 2.0))
        val polySquareClosed = listOf(LatLon(1.0, 1.0), LatLon(2.0, 1.0), LatLon(2.0, 2.0), LatLon(1.0, 2.0), LatLon(1.0, 1.0))
        val polyOctant = listOf(LatLon(0.0, EPSILON), LatLon(90.0, 0.0), LatLon(0.0, 90.0 - EPSILON))
        val polyOctantS = listOf(LatLon(-EPSILON, EPSILON), LatLon(90.0, 0.0), LatLon(-EPSILON, 90.0 - EPSILON))
        val polyQuadrantNE = listOf(LatLon(EPSILON, EPSILON), LatLon(90.0, EPSILON), LatLon(EPSILON, 180.0 - EPSILON), LatLon(EPSILON, 90.0))
        val polyHemiE = listOf(LatLon(EPSILON, EPSILON), LatLon(90.0 - EPSILON, 0.0), LatLon(90.0 - EPSILON, 180.0), LatLon(EPSILON, 180.0), LatLon(-EPSILON, 180.0), LatLon(-90.0 + EPSILON, 180.0), LatLon(-90.0 + EPSILON, 0.0), LatLon(-EPSILON, EPSILON))
        val polyGc = listOf(LatLon(10.0, 0.0), LatLon(10.0, 90.0), LatLon(0.0, 45.0))
        val polyPole = listOf(LatLon(89.0, 0.0), LatLon(89.0, 120.0), LatLon(89.0, -120.0))
        val polyPoleEdge = listOf(LatLon(85.0, 90.0), LatLon(85.0, 0.0), LatLon(85.0, -90.0))
        val polyConcave = listOf(LatLon(1.0, 1.0), LatLon(5.0, 1.0), LatLon(5.0, 3.0), LatLon(1.0, 3.0), LatLon(3.0, 2.0))
        val polySlice = listOf(LatLon(EPSILON, 0.0), LatLon(90.0 - EPSILON, 0.5), LatLon(EPSILON, 1.0))

        "triangle area" { assertEquals("6181527888", areaOf(polyTriangle).toFixed(0)) }
        "triangle area radius" { assertEquals("6181527888", areaOf(polyTriangle, 6371000.0).toFixed(0)) }
        "triangle area closed" { assertEquals("6181527888", areaOf(polyTriangle + polyTriangle[0]).toFixed(0)) }
        "square cw area" { assertEquals("12360230987", areaOf(polySquare).toFixed(0)) }
        "square ccw area" { assertEquals("12360230987", areaOf(polySquare.reversed()).toFixed(0)) }
        "octant area" { assertEquals(HEMISPHERE_AREA / 4, areaOf(polyOctant)) }
        "super-octant area" { assertEquals(HEMISPHERE_AREA / 4, areaOf(polyOctantS)) }
        // TODO: fails: test('quadrant area', () => LatLon.areaOf(polyQuadrantNE).should.equal(π*R*R));
        "hemisphere area" { assertEquals(HEMISPHERE_AREA.toFixed(1), areaOf(polyHemiE).toFixed(1)) }
        "pole area" { assertEquals("16063139192", areaOf(polyPole).toFixed(0)) }
        "concave area cw" { assertEquals("74042699236", areaOf(polyConcave).toFixed(0)) }
        "concave area ccw" { assertEquals("74042699236", areaOf(polyConcave.reversed()).toFixed(0)) }

        "centreOf triangle" { assertEquals("01.3334°N, 001.3334°E", centreOf(polyTriangle).toText()) }
        "centreOf square cw" { assertEquals("01.5000°N, 001.5000°E", centreOf(polySquare).toText()) }
        "centreOf square ccw" { assertEquals("01.5000°N, 001.5000°E", centreOf(polySquare.reversed()).toText()) }
        "centreOf slice" { assertEquals("32.4820°N, 000.5000°E", centreOf(polySlice).toText()) }
        "centreOf octant" { assertEquals("35.2644°N, 045.0000°E", centreOf(polyOctant).toText()) }
        "centreOf quadrant" { assertEquals("45.0000°N, 090.0000°E", centreOf(polyQuadrantNE).toText()) }

        "square enclosed y" { assertTrue(LatLon(1.5, 1.5).isEnclosedBy(polySquare)) }
        "square enclosed n" { assertFalse(LatLon(2.5, 2.5).isEnclosedBy(polySquare)) }
        "square enclosed C y" { assertTrue(LatLon(1.5, 1.5).isEnclosedBy(polySquareClosed)) }
        "square enclosed C n" { assertFalse(LatLon(2.5, 2.5).isEnclosedBy(polySquareClosed)) }
        "hemisphere enclosed y" { assertTrue(LatLon(45.0, 1.0).isEnclosedBy(polyHemiE)) }
        // TODO: fails: test('hemisphere enclosed n', () => new LatLon(45, -1).isEnclosedBy(polyHemiE).should.be.false);
        "gc enclosed y" { assertTrue(LatLon(14.0, 45.0).isEnclosedBy(polyGc)) }
        "gc enclosed n" { assertFalse(LatLon(15.0, 45.0).isEnclosedBy(polyGc)) }
        "pole enclosed" { assertTrue(LatLon(90.0, 0.0).isEnclosedBy(polyPole)) }
        "polar edge enclosed" { assertTrue(LatLon(90.0, 0.0).isEnclosedBy(polyPoleEdge)) }
        "concave enclosed y" { assertTrue(LatLon(4.0, 2.0).isEnclosedBy(polyConcave)) }
        "concave enclosed n" { assertFalse(LatLon(2.0, 2.0).isEnclosedBy(polyConcave)) }
        "enclosed by line" { assertFalse(LatLon(1.0, 1.0).isEnclosedBy(listOf(LatLon(1.0, 1.0), LatLon(2.0, 2.0)))) }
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
    fun misc() = cases {
        "equals true" { assertTrue(LatLon(52.205, 0.119) == LatLon(52.205, 0.119)) }
        "equals false" { assertFalse(LatLon(52.206, 0.119) == LatLon(52.205, 0.119)) }
    }

    // nvector.readthedocs.io/en/latest/src/overview.html#unit-tests

    @Test
    fun `Example 5 Surface distance`() = cases {
        val a = LatLon(88.0, 0.0)
        val b = LatLon(89.0, -170.0)
        val dist = a.distanceTo(b) // 332.5 km
        "dist" { assertEquals("332456", dist.toFixed(0)) }
    }

    @Test
    fun `Example 6 Interpolated position`() = cases {
        val a = LatLon(89.0, 0.0)
        val b = LatLon(89.0, 180.0)
        val i = a.intermediatePointOnChordTo(b, (16.0 - 10.0) / (20.0 - 10.0))
        "int" { assertEquals("89.7999805°N, 180.0000000°E", i.toText(D, 7)) }
    }

    @Test
    fun `Example 7 Mean position`() = cases {
        val points = listOf(LatLon(90.0, 0.0), LatLon(60.0, 10.0), LatLon(50.0, -20.0))
        val mean = meanOf(points) // 67.2362°N, 006.9175°W
        "mean" { assertEquals("67.2362°N, 006.9175°W", mean.toText()) }
    }

    @Test
    fun `Example 8 A and azimuth distance to B`() = cases {
        val a = LatLon(80.0, -90.0)
        val b = a.destinationPoint(1000.0, 200.0) // 79.9915°N, 090.0177°W
        "destination" { assertEquals("79.9915°N, 090.0177°W", b.toText()) }
    }

    @Test
    fun `Example 9 Intersection of two paths`() = cases {
        val a1 = LatLon(10.0, 20.0)
        val a2 = LatLon(30.0, 40.0)
        val b1 = LatLon(50.0, 60.0)
        val b2 = LatLon(70.0, 80.0)
        val c = intersection(a1 towards a2, b1 towards b2) // 40.3186°N, 055.9019°E
        "intersection" { assertEquals("40.3186°N, 055.9019°E", c?.toText()) }
    }

    @Test
    fun `Example 10 Cross track distance`() = cases {
        val a1 = LatLon(0.0, 0.0)
        val a2 = LatLon(10.0, 0.0)
        val b = LatLon(1.0, 0.1)
        val c = b.crossTrackDistanceTo(a1 towards a2) // 11.12 km
        "intersection" { assertEquals("11118", c.toFixed(0)) }
    }
}
