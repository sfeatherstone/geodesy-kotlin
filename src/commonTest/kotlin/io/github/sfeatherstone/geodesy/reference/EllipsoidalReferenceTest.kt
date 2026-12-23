package io.github.sfeatherstone.geodesy.reference

import io.github.sfeatherstone.geodesy.ellipsoidal.Cartesian
import io.github.sfeatherstone.geodesy.ellipsoidal.Datum
import io.github.sfeatherstone.geodesy.ellipsoidal.Ellipsoid
import io.github.sfeatherstone.geodesy.ellipsoidal.EllipsoidalPoint
import io.github.sfeatherstone.geodesy.ellipsoidal.GeodeticPoint

const val MICROMETRE = 1e-6

/** Heights are the difference of numbers of around 6,400 km, so are less precise than positions. */
const val HEIGHT = 1e-7

fun Values.cartesian(i: Int, datum: Datum = Datum.WGS84): Cartesian {
    val (x, y, z) = vector(i)
    return Cartesian(x, y, z, datum)
}

/** Formats as the JavaScript toString(), from format, decimals and height decimals at [i] onwards. */
fun Values.formatted(point: EllipsoidalPoint, i: Int): String = when (string(i)) {
    "n" -> point.formatNumeric(intOrNull(i + 1) ?: 4, intOrNull(i + 2))

    else -> {
        val format = dmsFormat(string(i))
        point.format(format, intOrNull(i + 1) ?: format.defaultDecimals, intOrNull(i + 2), separator = "")
    }
}

class EllipsoidalReferenceTest : ReferenceTest("ellipsoidal") {
    init {
        check("parse", geodeticWithin(DEGREES, HEIGHT)) { GeodeticPoint.parse(string(0)) }
        check("toCartesian", vectorWithin(RELATIVE)) { geodetic(0).toCartesian().toVector() }
        check("cartesianToLatLon", geodeticWithin(DEGREES, HEIGHT)) { cartesian(0).toGeodeticPoint() }
        check("cartesianToString", exactly) { cartesian(0).format(int(1)) }
        check("toString", exactly) { formatted(geodetic(0), 1) }
    }
}

class DatumReferenceTest : ReferenceTest("datum") {
    init {
        check("ellipsoids", exactly) { Ellipsoid.entries.single { it.name == string(0) }.run { listOf(a, b, f) } }
        check("datums", exactly) { datum(0).run { fromWgs84.run { listOf(ellipsoid.name, tx, ty, tz, s, rx, ry, rz) } } }
        check("toCartesian", vectorWithin(RELATIVE)) { geodetic(0, datum(1)).toCartesian().toVector() }
        check("cartesianToLatLon", geodeticWithin(DEGREES, HEIGHT)) { cartesian(0, datum(1)).toGeodeticPoint() }
        check("convertDatum", geodeticWithin(DEGREES, HEIGHT)) { geodetic(0, datum(1)).toDatum(datum(2)) }
        check("cartesianConvertDatum", vectorWithin(RELATIVE)) { cartesian(0, datum(1)).toDatum(datum(2)).toVector() }
    }
}
