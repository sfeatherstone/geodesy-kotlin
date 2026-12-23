package io.github.sfeatherstone.geodesy.reference

import io.github.sfeatherstone.geodesy.Vector3d
import io.github.sfeatherstone.geodesy.ellipsoidal.Ned
import io.github.sfeatherstone.geodesy.ellipsoidal.Nvector
import io.github.sfeatherstone.geodesy.ellipsoidal.deltaTo
import io.github.sfeatherstone.geodesy.ellipsoidal.destinationPoint
import io.github.sfeatherstone.geodesy.ellipsoidal.toNvector
import kotlinx.serialization.json.jsonArray

class NvectorEllipsoidalReferenceTest : ReferenceTest("nvector-ellipsoidal") {
    init {
        // the difference of positions which are 6,400 km from the centre of the earth
        check("deltaTo", nedWithin(1e-8)) { geodetic(0).deltaTo(geodetic(1)) }
        check("destinationPoint", geodeticWithin(DEGREES, HEIGHT)) { geodetic(0).destinationPoint(ned(1)) }
        check("toNvector", vectorWithin(RELATIVE)) { geodetic(0).toNvector().vector }
        check("nvectorToLatLon", geodeticWithin(DEGREES, HEIGHT)) { Nvector(vector(0), double(1)).toGeodeticPoint() }
        check("nvectorToCartesian", vectorWithin(RELATIVE)) {
            Nvector(vector(0), double(1), datum(2)).toCartesian().toVector()
        }
        check("cartesianToNvector", each(within(RELATIVE), within(RELATIVE), within(RELATIVE), withinAbsolute(HEIGHT))) {
            cartesian(0, datum(1)).toNvector().run { listOf(vector.x, vector.y, vector.z, height) }
        }
        check("nvectorToString", exactly) { Nvector(vector(0), double(1)).format(int(2), intOrNull(3)) }
        check("ned", each(within(RELATIVE), bearingWithin(DEGREES), within(DEGREES))) {
            ned(0).run { listOf(length, bearing, elevation) }
        }
        check("nedFromDistanceBearingElevation", nedWithin(1e-8)) {
            Ned.fromDistanceBearingElevation(double(0), double(1), double(2))
        }
        check("nedToString", exactly) { ned(0).format(int(1)) }
    }

    private fun Values.ned(i: Int) = vector(i).let { (north, east, down) -> Ned(north, east, down) }

    private fun nedWithin(metres: Double) = Comparison { actual, expected ->
        val (north, east, down) = actual as Ned
        val e = Values(expected.jsonArray)
        (Vector3d(north, east, down) - Vector3d(e.double(0), e.double(1), e.double(2))).length / metres
    }
}
