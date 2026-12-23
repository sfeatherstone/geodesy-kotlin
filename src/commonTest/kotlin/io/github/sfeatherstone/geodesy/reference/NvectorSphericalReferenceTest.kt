package io.github.sfeatherstone.geodesy.reference

import io.github.sfeatherstone.geodesy.heading
import io.github.sfeatherstone.geodesy.nvector.Range
import io.github.sfeatherstone.geodesy.nvector.alongTrackDistanceTo
import io.github.sfeatherstone.geodesy.nvector.areaOf
import io.github.sfeatherstone.geodesy.nvector.centreOf
import io.github.sfeatherstone.geodesy.nvector.crossTrackDistanceTo
import io.github.sfeatherstone.geodesy.nvector.destinationPoint
import io.github.sfeatherstone.geodesy.nvector.distanceTo
import io.github.sfeatherstone.geodesy.nvector.finalBearingTo
import io.github.sfeatherstone.geodesy.nvector.greatCircle
import io.github.sfeatherstone.geodesy.nvector.initialBearingTo
import io.github.sfeatherstone.geodesy.nvector.intermediatePointOnChordTo
import io.github.sfeatherstone.geodesy.nvector.intermediatePointTo
import io.github.sfeatherstone.geodesy.nvector.intersection
import io.github.sfeatherstone.geodesy.nvector.isEnclosedBy
import io.github.sfeatherstone.geodesy.nvector.isWithinExtentOf
import io.github.sfeatherstone.geodesy.nvector.meanOf
import io.github.sfeatherstone.geodesy.nvector.midpointTo
import io.github.sfeatherstone.geodesy.nvector.nearestPointOn
import io.github.sfeatherstone.geodesy.nvector.segmentIntersection
import io.github.sfeatherstone.geodesy.nvector.toLatLon
import io.github.sfeatherstone.geodesy.nvector.toNvector
import io.github.sfeatherstone.geodesy.nvector.triangulate
import io.github.sfeatherstone.geodesy.nvector.trilaterate
import io.github.sfeatherstone.geodesy.towards

class NvectorSphericalReferenceTest : ReferenceTest("nvector-spherical") {
    init {
        check("toNvector", vectorWithin(1e-15)) { point(0).toNvector() }
        check("nvectorToLatLon", pointWithin(DEGREES)) { vector(0).toLatLon() }
        check("nvectorToString", exactly) { vector(0).unit().format(int(1)) }
        check("greatCircle", vectorWithin(1e-15)) { point(0).greatCircle(double(1)) }
        check("nvectorGreatCircle", vectorWithin(1e-15)) { point(0).toNvector().greatCircle(double(1)) }

        checkEach("distanceTo", { distanceWithinMicrometre(double(2)) }) { point(0).distanceTo(point(1), double(2)) }
        checkEach("initialBearingTo", { bearingWithin(degreesAtSeparation(separation(0, 1))) }) { point(0).initialBearingTo(point(1)) }
        checkEach("finalBearingTo", { bearingWithin(degreesAtSeparation(separation(0, 1))) }) { point(0).finalBearingTo(point(1)) }
        check("midpointTo", pointWithin(DEGREES)) { point(0).midpointTo(point(1)) }
        check("intermediatePointTo", pointWithin(DEGREES)) { point(0).intermediatePointTo(point(1), double(2)) }
        check("intermediatePointOnChordTo", pointWithin(DEGREES)) {
            point(0).intermediatePointOnChordTo(point(1), double(2))
        }
        check("destinationPoint", pointWithin(DEGREES)) { point(0).destinationPoint(double(1), double(2), double(3)) }

        check("intersectionByBearings", pointWithin(DEGREES)) {
            intersection(point(0) heading double(1), point(2) heading double(3))
        }
        check("intersectionMixed", pointWithin(DEGREES)) {
            intersection(point(0) towards point(1), point(2) heading double(3))
        }
        check("intersectionLimited", pointWithin(DEGREES)) {
            segmentIntersection(point(0) towards point(1), point(2) towards point(3))
        }
        check("intersectionUnlimited", pointWithin(DEGREES)) {
            intersection(point(0) towards point(1), point(2) towards point(3))
        }

        checkEach("crossTrackDistanceTo", { distanceWithinMicrometre(double(3)) }) {
            point(0).crossTrackDistanceTo(point(1) towards point(2), double(3))
        }
        checkEach("alongTrackDistanceTo", { distanceWithinMicrometre(double(3)) }) {
            point(0).alongTrackDistanceTo(point(1) towards point(2), double(3))
        }
        checkEach("crossTrackDistanceToBearing", { distanceWithinMicrometre(double(3)) }) {
            point(0).crossTrackDistanceTo(point(1) heading double(2), double(3))
        }
        checkEach("alongTrackDistanceToBearing", { distanceWithinMicrometre(double(3)) }) {
            point(0).alongTrackDistanceTo(point(1) heading double(2), double(3))
        }
        check("nearestPointOnSegment", pointWithin(DEGREES)) { point(0).nearestPointOn(point(1) towards point(2)) }
        check("isWithinExtent", exactly) { point(0).isWithinExtentOf(point(1) towards point(2)) }

        check("triangulate", pointWithin(DEGREES)) {
            triangulate(point(0) heading double(1), point(2) heading double(3))
        }
        check("trilaterate", pointWithin(DEGREES)) {
            trilaterate(Range(point(0), double(1)), Range(point(2), double(3)), Range(point(4), double(5)), double(6))
        }

        check("isEnclosedBy", exactly) { point(0).isEnclosedBy(points(1)) }
        // sums and subtracts angles of about π to give an area, so the error is a fixed (tiny) solid angle
        checkEach("areaOf", { withinAbsolute(1e-14 * double(1) * double(1)) }) { areaOf(points(0), double(1)) }
        checkEach("centreOf", { pointWithin(degreesAtSeparation(areaOf(points(0), radius = 1.0))) }) { centreOf(points(0)) }
        check("meanOf", pointWithin(DEGREES)) { meanOf(points(0)) }
    }
}
