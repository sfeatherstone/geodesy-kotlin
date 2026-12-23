package io.github.sfeatherstone.geodesy.reference

import io.github.sfeatherstone.geodesy.Dms
import io.github.sfeatherstone.geodesy.DmsFormat
import io.github.sfeatherstone.geodesy.EARTH_RADIUS_METRES
import io.github.sfeatherstone.geodesy.LatLon
import io.github.sfeatherstone.geodesy.Vector3d
import io.github.sfeatherstone.geodesy.cases
import io.github.sfeatherstone.geodesy.ellipsoidal.Cartesian
import io.github.sfeatherstone.geodesy.ellipsoidal.Datum
import io.github.sfeatherstone.geodesy.ellipsoidal.Ellipsoid
import io.github.sfeatherstone.geodesy.ellipsoidal.FramePoint
import io.github.sfeatherstone.geodesy.ellipsoidal.destinationPoint
import io.github.sfeatherstone.geodesy.ellipsoidal.toNvector
import io.github.sfeatherstone.geodesy.grid.Mgrs
import io.github.sfeatherstone.geodesy.grid.OsGridRef
import io.github.sfeatherstone.geodesy.grid.Utm
import io.github.sfeatherstone.geodesy.grid.toUtm
import io.github.sfeatherstone.geodesy.nvector.centreOf
import io.github.sfeatherstone.geodesy.nvector.toNvector
import io.github.sfeatherstone.geodesy.spherical.destinationPoint
import io.github.sfeatherstone.geodesy.spherical.distanceTo
import io.github.sfeatherstone.geodesy.towards
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sign
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import io.github.sfeatherstone.geodesy.nvector.intersection as nvectorIntersection

/**
 * Cases where the JavaScript library gives wrong results, and this one is meant to differ. For each, this checks both
 * the result recorded from JavaScript, so that it is known if that is ever fixed, and the right one from Kotlin.
 *
 * Keys are the number of the difference in docs/differences-from-js.md.
 */
class KnownDivergencesTest {
    private val checks = mutableMapOf<String, Case.() -> Unit>()

    private fun difference(key: String, check: Case.() -> Unit) {
        checks[key] = check
    }

    init {
        difference("1-nvector-drops-height") {
            assertEquals(0.0, number)
            assertEquals(values.values(0).double(2), values.geodetic(0).toNvector().height)
        }
        difference("2-vincenty-destination-datum") {
            assertEquals(JsonNull, output)
            val start = values.geodetic(0, values.datum(3))
            assertEquals(start.datum, start.destinationPoint(values.double(1), values.double(2)).datum)
        }
        difference("3-mgrs-datum") {
            assertEquals("WGS84", text)
            val utm = values.utm(0, datum = 4)
            assertEquals(Datum.ED50, utm.toMgrs().datum)
        }
        difference("4-zone-override-range-check") {
            assertContains(error, "invalid UTM")
            assertUsesZone()
        }
        difference("5-frame-label-not-updated") {
            assertEquals(values.string(0), text)
            assertConvertsFrame()
        }
        difference("6-frame-conversion-crashes") {
            assertContains(error, "Cannot read properties of undefined")
            assertConvertsFrame()
        }
        difference("7-intersection-midpoint") {
            val (a1, a2, b1, b2) = (0..3).map(values::point)
            val middle = listOf(a1, a2, b1, b2).map { it.toNvector() }.reduce(Vector3d::plus)
            val js = Values(output.jsonArray).run { LatLon(double(0), double(1)) }.toNvector()
            val kotlin = nvectorIntersection(a1 towards a2, b1 towards b2)!!.toNvector()
            // great circles intersect at two antipodal points; JavaScript picks the one further from the segments
            assertTrue(js dot middle < 0)
            assertTrue(kotlin dot middle > 0)
            assertEquals(0.0, (js + kotlin).length, 1e-9)
        }
        difference("8-cartesian-on-polar-axis") {
            assertEquals(listOf(0.0, 0.0, -Ellipsoid.WGS84.a), Values(output.jsonArray).run { listOf(double(0), double(1), double(2)) })
            val (x, y, z) = values.vector(0)
            val point = Cartesian(x, y, z).toGeodeticPoint()
            assertEquals(90 * z.sign, point.lat)
            assertEquals(abs(z) - Ellipsoid.WGS84.b, point.height, MICROMETRE)
        }
        difference("9-haversine-nan-at-antipodes") {
            assertEquals(JsonNull, output)
            // the haversine formula is this imprecise here: rounding its last digit changes the distance by 0.134 m
            assertEquals(PI * EARTH_RADIUS_METRES, values.point(0).distanceTo(values.point(1)), 0.15)
        }
        difference("10-destination-at-pole-throws") {
            assertContains(error, "NaN")
            val point = values.point(0).destinationPoint(values.double(1), values.double(2), values.double(3))
            assertEquals(90.0, abs(point.lat), 1e-6)
        }
        difference("13-locale-converts-first-number-only") {
            val (function, original, language) = (0..2).map(values::string)
            val (decimal, grouping) = separators.getValue(language)
            val convert = if (function == "toLocale") Dms::toSeparators else Dms::fromSeparators
            val kotlin = convert(original, decimal, grouping)
            val (from, to) = if (function == "toLocale") '.' to ',' else ',' to '.'
            val (first, second) = original.split(", ")
            assertEquals("${first.replace(from, to)}, $second", text)
            assertEquals("${first.replace(from, to)}, ${second.replace(from, to)}", kotlin)
        }
        difference("14-utm-at-180-degrees") {
            assertContains(error, "invalid UTM zone ‘61’")
            val point = values.geodetic(0)
            assertEquals(1, point.toUtm().zone)
            assertEquals(point.copy(lon = -180.0).toUtm(), point.toUtm())
        }
        difference("15-northing-limit-at-svalbard") {
            assertContains(error, "invalid UTM northing")
            val utm = values.geodetic(0).toUtm()
            assertTrue(values.geodetic(0).isCloseTo(utm.toGeodeticPoint()))
            assertEquals(utm, Utm(utm.zone, utm.hemisphere, utm.easting, utm.northing))
            assertEquals(utm.toMgrs(), utm.toMgrs().toUtm().toMgrs())
        }
        difference("16-os-grid-squares-j-and-o") {
            assertContains(error, "invalid grid reference")
            val reference = values.string(0)
            assertEquals(reference.filterNot { it == ' ' }, OsGridRef.parse(reference).format(reference.count(Char::isDigit)).filterNot { it == ' ' })
        }
        difference("17-bearing-containing-360") {
            val degrees = values.double(0)
            val format = dmsFormat(values.string(1))
            val decimals = values.intOrNull(2) ?: format.defaultDecimals
            val kotlin = Dms.formatBearing(degrees, format, decimals, separator = values.string(3))
            assertNotEquals(text, kotlin)
            val unit = when (format) {
                DmsFormat.DEGREES -> 1.0
                DmsFormat.DEGREES_MINUTES -> 1 / 60.0
                DmsFormat.DEGREES_MINUTES_SECONDS -> 1 / 3600.0
            }
            assertTrue(Regex("[0-3]\\d\\d°.*|[0-3]\\d\\d(\\.\\d+)?°").matches(kotlin), kotlin)
            assertEquals(0.0, Dms.wrap180(Dms.parse(kotlin) - degrees), 0.5001 * unit * 0.1.pow(decimals), kotlin)
        }
        difference("18-parse-ignores-leading-text") {
            assertTrue(number < 1)
            assertNull(Dms.parseOrNull(values.string(0)))
        }
        difference("19-os-grid-digits-below-a-metre") {
            val (easting, northing) = listOf(values.double(0), values.double(1))
            val digits = values.int(2)
            val square = 10.0.pow(5 - digits / 2)
            fun contains(text: String) = OsGridRef.parse(text).let {
                easting - it.easting in -1e-6..square - 1e-6 && northing - it.northing in -1e-6..square - 1e-6
            }
            assertFalse(contains(text))
            assertTrue(contains(OsGridRef(easting, northing).format(digits)))
        }
        difference("20-zone-override-ignored-in-norway-and-svalbard") {
            assertNotEquals(values.int(1), Values(output.jsonArray).int(0))
            assertUsesZone()
        }
        difference("21-mgrs-parse-accepts-malformed-text") {
            assertEquals(31, Values(output.jsonArray).int(0))
            assertNull(Mgrs.parseOrNull(values.string(0)))
        }
        difference("23-conversion-to-the-same-datum-moves-point") {
            val point = values.cartesian(0, values.datum(1))
            val js = Values(JsonArray(listOf(output))).vector(0)
            assertTrue((js - point.toVector()).length in 0.005..0.02)
            assertEquals(point, point.toDatum(point.datum))
            assertEquals(point.toGeodeticPoint(), point.toGeodeticPoint().toDatum(point.datum))
        }
        difference("24-centre-of-wide-polygon") {
            val inside = values.point(1).toNvector()
            val js = Values(output.jsonArray).run { LatLon(double(0), double(1)) }.toNvector()
            val kotlin = centreOf(values.points(0)).toNvector()
            assertTrue(js dot inside < 0)
            assertTrue(kotlin dot inside > 0)
            assertEquals(0.0, (js + kotlin).length, 1e-9)
        }
        difference("22-equals-across-antimeridian") {
            assertEquals("false", text)
            assertTrue(values.point(0).isCloseTo(values.point(1)))
        }
    }

    private val Case.number get() = Values(JsonArray(listOf(output))).double(0)
    private val Case.text get() = output.jsonPrimitive.content

    private fun Case.assertUsesZone() {
        val point = values.geodetic(0)
        val utm = point.toUtm(values.int(1))
        assertEquals(values.int(1), utm.zone)
        assertTrue(point.isCloseTo(utm.toGeodeticPoint(), toleranceDegrees = 1e-6), "$point $utm ${utm.toGeodeticPoint()}")
    }

    private fun Case.assertConvertsFrame() {
        val point = FramePoint(50.0, 1.0, 0.0, values.frame(0))
        val converted = point.toFrame(values.frame(1))
        assertEquals(values.frame(1), converted.frame)
        // frames are all within a few metres
        assertTrue((converted.toCartesian().toVector() - point.toCartesian().toVector()).length < 5)
    }

    @Test
    fun `known differences`() = cases {
        val recorded = loadReference("divergences")
        assertEquals(recorded.keys, checks.keys, "each recorded difference is checked")
        for ((key, cases) in recorded) {
            for (case in cases) "$key ${case.input}" { case.run(checks.getValue(key)) }
        }
    }
}
