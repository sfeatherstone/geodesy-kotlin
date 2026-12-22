package geodesy.reference

import geodesy.ellipsoidal.destination
import geodesy.ellipsoidal.distanceTo
import geodesy.ellipsoidal.finalBearingTo
import geodesy.ellipsoidal.geodesicTo
import geodesy.ellipsoidal.initialBearingTo
import geodesy.ellipsoidal.intermediatePointTo

class VincentyReferenceTest : ReferenceTest("vincenty") {
    init {
        // Convergence is to 1e-12 radians, or 6 µm.
        checkEach("inverse", { each(withinAbsolute(1e-5), bearing(), bearing()) }) {
            geodetic(0, datumOrWgs84(2)).geodesicTo(geodetic(1))?.run { listOf(distance, initialBearing, finalBearing) }
        }
        check("direct", each(withinAbsolute(DEGREES), bearingWithin(DEGREES), bearingWithin(DEGREES))) {
            geodetic(0, datumOrWgs84(3)).destination(double(1), double(2)).run { listOf(point.lat, point.lon, finalBearing) }
        }
        check("intermediatePointTo", pointWithin(DEGREES)) {
            geodetic(0, datumOrWgs84(3)).intermediatePointTo(geodetic(1), double(2))?.toLatLon()
        }
        // JavaScript rounds distance to 1 mm and bearings to 7 decimals; Kotlin leaves that to formatting.
        check("rounded", each(withinAbsolute(0.00051), bearingWithin(0.51e-7), bearingWithin(0.51e-7))) {
            val (p, q) = geodetic(0) to geodetic(1)
            listOf(p.distanceTo(q), p.initialBearingTo(q), p.finalBearingTo(q))
        }
    }

    private fun Values.bearing() = bearingWithin(degreesAtSeparation(separation(0, 1)))
}
