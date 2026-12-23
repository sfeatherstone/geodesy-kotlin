package io.github.sfeatherstone.geodesy.ellipsoidal

import io.github.sfeatherstone.geodesy.D
import io.github.sfeatherstone.geodesy.DMS
import io.github.sfeatherstone.geodesy.cases
import io.github.sfeatherstone.geodesy.toText
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FramePointTest {
    @Test
    fun constructor() = cases {
        "TRF" { assertEquals("00.0000°N, 000.0000°E", FramePoint(0.0, 0.0, 0.0, ReferenceFrame.ITRF2014, 2000.0).toText()) }
    }

    @Test
    fun examples() = cases {
        "constructor" { assertEquals("51.4779°N, 000.0015°W", FramePoint(51.47788, -0.00147, 0.0, ReferenceFrame.ITRF2000).toText()) }
        "parse p2" { assertEquals("51.4779°N, 000.0015°W", FramePoint.parse("51.47788, -0.00147", 17.0, ReferenceFrame.ETRF2000).toText()) }
        val pItrf = FramePoint(51.47788000, -0.00147000, 0.0, ReferenceFrame.ITRF2000)
        "convertReferenceFrame" { assertEquals("51.47787826°N, 000.00147125°W", pItrf.toFrame(ReferenceFrame.ETRF2000).toText(D, 8)) }
        "toString 1" { assertEquals("51.4779°N, 000.0015°W", FramePoint(51.47788, -0.00147, 0.0, ReferenceFrame.ITRF2014).toText()) }
        "toString 2" { assertEquals("51°28′40″N, 000°00′05″W", FramePoint(51.47788, -0.00147, 0.0, ReferenceFrame.ITRF2014).toText(DMS)) }
        "toString 3" { assertEquals("51°28′40″N, 000°00′05″W +42m", FramePoint(51.47788, -0.00147, 42.0, ReferenceFrame.ITRF2014).toText(DMS, 0, 0)) }
        "Cartesian.toLatLon" { assertEquals("50.7978°N, 004.3592°E", FrameCartesian(4027893.924, 307041.993, 4919474.294, ReferenceFrame.ITRF2000).toFramePoint().toText()) }
        "Cartesian.convertReferenceFrame" { assertEquals("[3980574.395,-102.214,4966829.941](ETRF2000@1997.0)", FrameCartesian(3980574.247, -102.127, 4966830.065, ReferenceFrame.ITRF2000).toFrame(ReferenceFrame.ETRF2000).format(3)) }
    }

    @Test
    fun parse() = cases {
        "parse latlon" { assertEquals("51.4779°N, 000.0015°W (ITRF2000)", FramePoint.parse("51.47788, -0.00147", 17.0, ReferenceFrame.ITRF2000).formatWithFrame(separator = "")) }
        "parse latlon+epoch" { assertEquals("51.4779°N, 000.0015°W (ITRF2000@2012.0)", FramePoint.parse("51.47788, -0.00147", 17.0, ReferenceFrame.ITRF2000, 2012.0).formatWithFrame(separator = "")) }
    }

    @Test
    fun `getters setters`() = cases {
        "referenceFrame" { assertEquals("ITRF2014", FramePoint(0.0, 0.0).frame.name) }
        "epoch" { assertEquals(2010.0, FramePoint(0.0, 0.0).epoch) }
        "ellipsoids" { assertEquals(setOf(Ellipsoid.WGS84, Ellipsoid.GRS80), ReferenceFrame.entries.map { it.ellipsoid }.toSet()) }
        "referenceFrames" { assertContains(ReferenceFrame.entries.map { it.label }, "ITRF2014") }
        "transformParameters" { assertContains(frameTransforms.map { "${it.from}→${it.to}" }, "ITRF2014→ITRF2008") }
    }

    @Test
    fun convertReferenceFrame() = cases {
        "geod no-op" { assertEquals("00.0000°N, 000.0000°E", FramePoint(0.0, 0.0, 0.0, ReferenceFrame.ITRF2000).toFrame(ReferenceFrame.ITRF2000).toText()) }
        "cart no-op" { assertEquals("[1,2,3](ITRF2000)", FrameCartesian(1.0, 2.0, 3.0, ReferenceFrame.ITRF2000).toFrame(ReferenceFrame.ITRF2000).format()) }
        "chained conversion round-trip" {
            val nad83 = FramePoint(0.0, 0.0, 0.0, ReferenceFrame.NAD83)
            val itrf2014 = nad83.toFrame(ReferenceFrame.ITRF2014) // goes via ITRF2000
            assertEquals("00.00000000°N, 000.00000000°W", itrf2014.toFrame(ReferenceFrame.NAD83).toText(D, 8))
        }
    }

    @Test
    fun `Dawson and Woods 2010`() = cases {
        val itrf2005 = FramePoint.parse("23°40′12.41482″S, 133°53′7.86712″E", 603.2562, ReferenceFrame.ITRF2005, 2010.4559)
        val gda94 = itrf2005.toFrame(ReferenceFrame.GDA94)
        "Appendix A cartesian" { assertEquals("[-4052051.7614,4212836.1945,-2545106.0146](GDA94@2010.4559)", gda94.toCartesian().format(4)) }
        "Appendix A geodetic" { assertEquals("23°40′12.44582″S, 133°53′07.84795″E +603.3361m (GDA94@2010.4559)", gda94.formatWithFrame(DMS, 5, 4, separator = "")) }
        // note variations in final decimal for gda94ˣ, gda94ᶻ, gda94ᵠ – difference in rounding and/or FrameCartesian.toFramePoint()?
        val itrf2005ʹ = gda94.toFrame(ReferenceFrame.ITRF2005)
        "Appendix A roundtrip" { assertEquals("23°40′12.41482″S, 133°53′07.86712″E +603.2562m (ITRF2005@2010.4559)", itrf2005ʹ.formatWithFrame(DMS, 5, 4, separator = "")) }
    }

    @Test
    fun `Proj4 Onsala observatory`() = cases {
        val cITRF2000 = FrameCartesian(3370658.37800, 711877.31400, 5349787.08600, ReferenceFrame.ITRF2000, 2017.0)
        "from GNSStrans" { assertEquals("[3370658.18892,711877.42369,5349787.12430](ITRF93@2017.0)", cITRF2000.toFrame(ReferenceFrame.ITRF93).format(5)) }
        // accurate to within 0.02mm
    }

    @Test
    fun `NGS Data Sheet Meades Ranch`() = cases {
        val nad83_2011 = FramePoint.parse("39 13 26.71220(N), 098 32 31.74540(W)", 573.961, ReferenceFrame.NAD83, 2010.0)
        "cartesian" { assertEquals("[-734972.563,4893188.492,4011982.811](NAD83@2010.0)", nad83_2011.toCartesian().format(3)) }
    }

    @Test
    fun `EUREF Permanent Network`() = cases {
        "Ex1: ITRF2005(2007.0)->ITRF91(2007.0)" {
            val orbITRF2005 = FrameCartesian(4027894.006, 307045.600, 4919474.910, ReferenceFrame.ITRF2005, 2007.0)
            val orbITRF91 = orbITRF2005.toFrame(ReferenceFrame.ITRF91)
            assertEquals("[4027894.0444,307045.6209,4919474.8613](ITRF91@2007.0)", orbITRF91.format(4))
        }
        "Ex2: ITRF2005(2007.0)->ITRF91(1999.0)" {
            val orbITRF2005 = FrameCartesian(4027894.006, 307045.600, 4919474.910, ReferenceFrame.ITRF2005, 2007.0)
            val orbITRF91 = orbITRF2005.toFrame(ReferenceFrame.ITRF91)
            assertEquals("[4027894.0444,307045.6209,4919474.8613](ITRF91@2007.0)", orbITRF91.format(4))
        }
        "Ex4: ITRF2000(2012.0)->ETRF2000(2012.0)" {
            val orbITRF2000 = FrameCartesian(4027894.006, 307045.600, 4919474.910, ReferenceFrame.ITRF2000, 2012.0)
            val orbETRF2000 = orbITRF2000.toFrame(ReferenceFrame.ETRF2000)
            assertEquals("[4027894.3559,307045.2508,4919474.6447](ETRF2000@2012.0)", orbETRF2000.format(4))
        }
        "Ex5: ITRF2014(2012.0)->ETRF2000(2012.0)" {
            val orbITRF2014 = FrameCartesian(4027894.006, 307045.600, 4919474.910, ReferenceFrame.ITRF2014, 2012.0)
            val orbETRF2000 = orbITRF2014.toFrame(ReferenceFrame.ETRF2000)
            assertEquals("[4027894.3662,307045.2530,4919474.6263](ETRF2000@2012.0)", orbETRF2000.format(4))
        }
    }

    @Test
    fun `value semantics`() = cases {
        val p = FramePoint(51.0, -1.0, 10.0, ReferenceFrame.ITRF2000, 2012.0)
        "equal" {
            assertEquals(p, FramePoint(51.0, -1.0, 10.0, ReferenceFrame.ITRF2000, 2012.0))
            assertEquals(p.hashCode(), FramePoint(51.0, -1.0, 10.0, ReferenceFrame.ITRF2000, 2012.0).hashCode())
            assertEquals(FramePoint(0.0, 0.0), FramePoint(-0.0, -0.0))
        }
        "not equal" {
            assertNotEquals(p, FramePoint(51.1, -1.0, 10.0, ReferenceFrame.ITRF2000, 2012.0))
            assertNotEquals(p, FramePoint(51.0, -1.1, 10.0, ReferenceFrame.ITRF2000, 2012.0))
            assertNotEquals(p, FramePoint(51.0, -1.0, 10.1, ReferenceFrame.ITRF2000, 2012.0))
            assertNotEquals(p, FramePoint(51.0, -1.0, 10.0, ReferenceFrame.ITRF2005, 2012.0))
            assertNotEquals(p, FramePoint(51.0, -1.0, 10.0, ReferenceFrame.ITRF2000))
            assertNotEquals<Any>(p, GeodeticPoint(51.0, -1.0, 10.0))
        }
        "toString" { assertEquals(p.format() + " (ITRF2000@2012.0)", p.toString()) }
        "cartesian toString" { assertEquals("[1,2,3](ITRF2014@2020.5)", FrameCartesian(1.0, 2.0, 3.0, epoch = 2020.5).toString()) }
        "wrapped" { assertEquals(FramePoint(89.0, -1.0), FramePoint(91.0, 359.0)) }
        "parseOrNull" {
            assertEquals(FramePoint(51.0, -1.0, 2.0), FramePoint.parseOrNull("51, -1", 2.0))
            assertNull(FramePoint.parseOrNull("London"))
        }
        "parse fails" { assertFailsWith<IllegalArgumentException> { FramePoint.parse("London") } }
        "epoch not finite" {
            assertFailsWith<IllegalArgumentException> { FramePoint(0.0, 0.0, epoch = Double.NaN) }
            assertFailsWith<IllegalArgumentException> { FrameCartesian(0.0, 0.0, 0.0, epoch = Double.NaN) }
        }
    }

    @Test
    fun `every pair of frames`() = cases {
        val p = FramePoint(51.5, -0.1, 100.0, ReferenceFrame.ITRF2014, 2015.5).toCartesian()
        for (from in ReferenceFrame.entries) {
            for (to in ReferenceFrame.entries) {
                "${from.label} to ${to.label}" {
                    val start = p.copy(frame = from)
                    val end = start.toFrame(to)
                    assertEquals(to, end.frame)
                    assertEquals(2015.5, end.epoch)
                    // frames are all within a few metres
                    assertTrue((end.toVector() - start.toVector()).length < 5)
                    // reversing a transformation by negating its parameters is approximate
                    assertTrue((end.toFrame(from).toVector() - start.toVector()).length < 1e-4)
                }
            }
        }
    }

    @Test
    fun `routes between frames`() = cases {
        fun route(from: ReferenceFrame, to: ReferenceFrame) = frameTransforms(from, to).map { "${it.from}→${it.to}" }
        "none" { assertEquals(emptyList(), route(ReferenceFrame.NAD83, ReferenceFrame.NAD83)) }
        "ITRF and WGS84 are equal" {
            assertEquals(emptyList(), route(ReferenceFrame.ITRF2014, ReferenceFrame.WGS84_G1762))
            assertEquals(emptyList(), route(ReferenceFrame.WGS84_G1762, ReferenceFrame.ITRF2014))
        }
        "direct" { assertEquals(listOf("ITRF2014→ITRF2008"), route(ReferenceFrame.ITRF2014, ReferenceFrame.ITRF2008)) }
        "reversed" { assertEquals(listOf("ITRF2008→ITRF2014"), route(ReferenceFrame.ITRF2008, ReferenceFrame.ITRF2014)) }
        "through another" {
            assertEquals(listOf("ITRF2014→ITRF2000", "ITRF2000→NAD83"), route(ReferenceFrame.ITRF2014, ReferenceFrame.NAD83))
            assertEquals(listOf("NAD83→ITRF2000", "ITRF2000→GDA94"), route(ReferenceFrame.NAD83, ReferenceFrame.GDA94))
        }
        "WGS84 as its ITRF frame" {
            assertEquals(listOf("ITRF2008→GDA94"), route(ReferenceFrame.WGS84_G1762, ReferenceFrame.GDA94))
            assertEquals(listOf("ITRF2000→NAD83"), route(ReferenceFrame.WGS84_G1150, ReferenceFrame.NAD83))
        }
    }
}
