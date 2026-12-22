package geodesy

import geodesy.ellipsoidal.Datum
import geodesy.ellipsoidal.FramePoint
import geodesy.ellipsoidal.GeodeticPoint
import geodesy.ellipsoidal.ReferenceFrame
import geodesy.ellipsoidal.distanceTo
import geodesy.ellipsoidal.geodesicTo
import geodesy.grid.Mgrs
import geodesy.grid.OsGridRef
import geodesy.grid.toOsGridRef
import geodesy.grid.toUtm
import geodesy.spherical.crossTrackDistanceTo
import geodesy.spherical.destinationPoint
import geodesy.spherical.distanceTo
import geodesy.spherical.initialBearingTo
import geodesy.spherical.intersection
import geodesy.spherical.midpointTo
import org.junit.jupiter.api.TestFactory
import java.io.File
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Runs the examples in README.md, and checks that they are the same as here. */
class ReadmeTest {
    @TestFactory
    fun examples() = cases {
        val cambridge = LatLon(52.205, 0.119)
        val paris = LatLon.parse("48°51′25″N, 002°21′04″E")
        example("404288") { cambridge.distanceTo(paris).roundToInt() }
        example("156") { cambridge.initialBearingTo(paris)?.roundToInt() }
        example("50.5363° N, 001.2747° E") { cambridge.midpointTo(paris) }
        example("52.2407° N, 000.0206° E") { cambridge.destinationPoint(7794.0, 300.7) }
        val stansted = LatLon(51.8853, 0.2545)
        val charlesDeGaulle = LatLon(49.0034, 2.5735)
        example("50.9078° N, 004.5084° E") { intersection(stansted heading 108.547, charlesDeGaulle heading 32.435) }
        example("-308") { LatLon(53.2611, -0.7972).crossTrackDistanceTo(LatLon(53.3206, -1.7297) towards LatLon(53.1887, 0.1334)).roundToInt() }
        val landsEnd = GeodeticPoint(50.06632, -5.71475)
        val johnOGroats = GeodeticPoint(58.64402, -3.07009)
        example("969954") { landsEnd.distanceTo(johnOGroats)?.roundToInt() }
        example("11") { landsEnd.geodesicTo(johnOGroats)?.finalBearing?.roundToInt() }
        example("50.0657° N, 005.7138° W") { landsEnd.toDatum(Datum.OSGB36) }
        example("[4081822,-408481,4867527]") { landsEnd.toCartesian() }
        example("51.47787826° N, 000.00147125° W") { FramePoint(51.47788, -0.00147, frame = ReferenceFrame.ITRF2000).toFrame(ReferenceFrame.ETRF2000).format(decimals = 8) }
        val eiffelTower = GeodeticPoint(48.8582, 2.2945)
        example("31 N 448252 5411933") { eiffelTower.toUtm() }
        example("31U DQ 48251 11932") { eiffelTower.toUtm().toMgrs() }
        example("48.8582° N, 002.2945° E") { Mgrs.parse("31U DQ 48251 11932").toUtm().toGeodeticPoint() }
        example("TG 51409 13177") { GeodeticPoint(52.65798, 1.71605).toOsGridRef() }
        example("52.6580° N, 001.7160° E") { OsGridRef.parse("TG 51409 13177").toGeodeticPoint() }
        example("51.47788055555556") { Dms.parse("51° 28′ 40.37″ N") }
        example("051° 28′ 40″") { Dms.format(51.47788, DmsFormat.DEGREES_MINUTES_SECONDS) }
        example("NNE") { Dms.compassPoint(24.0) }
    }

    @Test
    fun `every example is checked`() {
        val source = File("src/test/kotlin/geodesy/ReadmeTest.kt").readText()
        val lines = Regex("```kotlin\n(.*?)```", RegexOption.DOT_MATCHES_ALL).findAll(File("README.md").readText())
            .flatMap { it.groupValues[1].lines() }.filter { it.isNotBlank() && !it.startsWith("import ") }.toList()
        assertTrue(lines.size > 20)
        for (line in lines) {
            val (code, result) = line.split(Regex("\\s+// ")).let { it[0] to it.getOrNull(1) }
            assertContains(source, if (result == null) "$code\n" else "example(\"$result\") { $code }\n")
        }
    }

    private fun Cases.example(expected: String, code: () -> Any?) {
        // the README has ordinary spaces in place of narrow ones, which look the same but can’t be typed
        expected.invoke { assertEquals(expected, code().toString().replace('\u202f', ' ')) }
    }
}
