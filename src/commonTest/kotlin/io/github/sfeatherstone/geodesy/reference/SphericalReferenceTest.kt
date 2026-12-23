package io.github.sfeatherstone.geodesy.reference

import io.github.sfeatherstone.geodesy.EARTH_RADIUS_METRES
import io.github.sfeatherstone.geodesy.LatLon
import io.github.sfeatherstone.geodesy.heading
import io.github.sfeatherstone.geodesy.internal.EPSILON
import io.github.sfeatherstone.geodesy.spherical.alongTrackDistanceTo
import io.github.sfeatherstone.geodesy.spherical.areaOf
import io.github.sfeatherstone.geodesy.spherical.crossTrackDistanceTo
import io.github.sfeatherstone.geodesy.spherical.crossingParallels
import io.github.sfeatherstone.geodesy.spherical.destinationPoint
import io.github.sfeatherstone.geodesy.spherical.distanceTo
import io.github.sfeatherstone.geodesy.spherical.finalBearingTo
import io.github.sfeatherstone.geodesy.spherical.initialBearingTo
import io.github.sfeatherstone.geodesy.spherical.intermediatePointTo
import io.github.sfeatherstone.geodesy.spherical.intersection
import io.github.sfeatherstone.geodesy.spherical.maxLatitude
import io.github.sfeatherstone.geodesy.spherical.midpointTo
import io.github.sfeatherstone.geodesy.spherical.rhumbBearingTo
import io.github.sfeatherstone.geodesy.spherical.rhumbDestinationPoint
import io.github.sfeatherstone.geodesy.spherical.rhumbDistanceTo
import io.github.sfeatherstone.geodesy.spherical.rhumbMidpointTo
import io.github.sfeatherstone.geodesy.towards

class SphericalReferenceTest : ReferenceTest("spherical") {
    init {
        check("parse", pointWithin(DEGREES)) { LatLon.parse(string(0)) }
        check("toString", exactly) {
            when (val format = string(1)) {
                "n" -> point(0).formatNumeric(intOrNull(2) ?: 4)
                else -> dmsFormat(format).let { point(0).format(it, intOrNull(2) ?: it.defaultDecimals, separator = "") }
            }
        }
        check("constructor", exactly) { point(0).run { listOf(lat, lon) } }
        check("equals", exactly) { point(0).isCloseTo(point(1), EPSILON) }

        checkEach("distanceTo", { distanceWithinMicrometre(double(2)) }) { point(0).distanceTo(point(1), double(2)) }
        check("distanceToNearAntipode", withinAbsolute(1e-2)) { point(0).distanceTo(point(1)) }
        checkEach("initialBearingTo", { bearingWithin(degreesAtSeparation(separation(0, 1))) }) { point(0).initialBearingTo(point(1)) }
        checkEach("finalBearingTo", { bearingWithin(degreesAtSeparation(separation(0, 1))) }) { point(0).finalBearingTo(point(1)) }
        check("midpointTo", pointWithin(DEGREES)) { point(0).midpointTo(point(1)) }
        check("intermediatePointTo", pointWithin(DEGREES)) { point(0).intermediatePointTo(point(1), double(2)) }
        check("destinationPoint", pointWithin(DEGREES)) { point(0).destinationPoint(double(1), double(2), double(3)) }
        check("intersection", pointWithin(DEGREES)) {
            intersection(point(0) heading double(1), point(2) heading double(3))
        }
        checkEach("crossTrackDistanceTo", { distanceWithinMicrometre(double(3)) }) {
            point(0).crossTrackDistanceTo(point(1) towards point(2), double(3))
        }
        // uses acos of values close to 1, which is less precise
        checkEach("alongTrackDistanceTo", { withinAbsolute(1e-5 / EARTH_RADIUS_METRES * double(3)) }) {
            point(0).alongTrackDistanceTo(point(1) towards point(2), double(3))
        }
        check("maxLatitude", withinAbsolute(DEGREES)) { point(0).maxLatitude(double(1)) }
        check("crossingParallels", each(bearingWithin(DEGREES), bearingWithin(DEGREES))) {
            crossingParallels(point(0) towards point(1), double(2))?.run { listOf(lon1, lon2) }
        }

        checkEach("rhumbDistanceTo", { distanceWithinMicrometre(double(2)) }) { point(0).rhumbDistanceTo(point(1), double(2)) }
        checkEach("rhumbBearingTo", { bearingWithin(degreesAtSeparation(separation(0, 1))) }) { point(0).rhumbBearingTo(point(1)) }
        checkEach("rhumbMidpointTo", { pointWithin(degreesAtSeparation(separation(0, 1))) }) { point(0).rhumbMidpointTo(point(1)) }
        check("rhumbDestinationPoint", pointWithin(DEGREES)) {
            point(0).rhumbDestinationPoint(double(1), double(2), double(3))
        }

        check("areaOf", within(1e-11)) { areaOf(points(0), double(1)) }
    }
}
