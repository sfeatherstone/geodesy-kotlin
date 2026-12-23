package io.github.sfeatherstone.geodesy.reference

import io.github.sfeatherstone.geodesy.ellipsoidal.FrameCartesian
import io.github.sfeatherstone.geodesy.ellipsoidal.FrameParameters
import io.github.sfeatherstone.geodesy.ellipsoidal.FramePoint
import io.github.sfeatherstone.geodesy.ellipsoidal.frameTransforms
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray

class ReferenceFrameReferenceTest : ReferenceTest("referenceframe") {
    init {
        check("referenceFrames", exactly) { frame(0).run { listOf(label, epoch, ellipsoid.name) } }
        check("transformParameters", exactly) {
            frameTransforms.single { "${it.from}→${it.to}" == string(0) }.run { listOf(epoch) + params.toList() + rates.toList() }
        }
        // For ITRF to WGS84, JavaScript leaves the frame as it was. Here it is changed, and so is the ellipsoid that
        // latitude and height refer to: the polar radius of WGS84 is 0.1 mm longer than that of GRS80.
        checkEach("convertReferenceFrame", {
            if (frame(1).ellipsoid == frame(3).ellipsoid) frameWithin(DEGREES, HEIGHT) else frameWithin(2e-9, 1.1e-4)
        }) { framePoint(0, 1).toFrame(frame(3)) }
        check("cartesianConvertReferenceFrame", cartesianWithin(RELATIVE)) { frameCartesian(0, 1).toFrame(frame(3)) }
        check("toString", exactly) {
            val point = framePoint(0, 1)
            val label = point.formatWithFrame().substringAfterLast(' ')
            when (string(3)) {
                "n" -> "${point.formatNumeric(3, 2)} $label"
                else -> point.formatWithFrame(dmsFormat(string(3)), 3, 2, separator = "")
            }
        }
        check("cartesianToString", exactly) { frameCartesian(0, 1).format(int(3)) }
    }

    private fun FrameParameters.toList() = listOf(tx, ty, tz, s, rx, ry, rz)

    /** Point at [i], frame at [j], followed by epoch. */
    private fun Values.framePoint(i: Int, j: Int) =
        values(i).run { FramePoint(double(0), double(1), double(2), this@framePoint.frame(j), this@framePoint.epoch(j)) }

    private fun Values.frameCartesian(i: Int, j: Int) = vector(i).let { (x, y, z) -> FrameCartesian(x, y, z, frame(j), epoch(j)) }

    private fun Values.epoch(j: Int) = doubleOrNull(j + 1) ?: frame(j).epoch

    private fun epochError(actual: Double, expected: JsonElement) =
        if (actual == Values(expected.jsonArray).double(3)) 0.0 else Double.POSITIVE_INFINITY

    private fun frameWithin(degrees: Double, metres: Double) = Comparison { actual, expected ->
        maxOf(geodeticWithin(degrees, metres).error(actual, expected), epochError((actual as FramePoint).epoch, expected))
    }

    private fun cartesianWithin(tolerance: Double) = Comparison { actual, expected ->
        val cartesian = actual as FrameCartesian
        maxOf(vectorWithin(tolerance).error(cartesian.toVector(), expected), epochError(cartesian.epoch, expected))
    }
}
