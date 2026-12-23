package io.github.sfeatherstone.geodesy.reference

import io.github.sfeatherstone.geodesy.ellipsoidal.Datum
import io.github.sfeatherstone.geodesy.grid.Hemisphere
import io.github.sfeatherstone.geodesy.grid.Mgrs
import io.github.sfeatherstone.geodesy.grid.OsGridRef
import io.github.sfeatherstone.geodesy.grid.Utm
import io.github.sfeatherstone.geodesy.grid.toOsGridRef
import io.github.sfeatherstone.geodesy.grid.toUtm

/** As coordinates given to, or rounded to, 1 nm. */
private const val NANOMETRES = 1e-8

/** UTM coordinates at [i] onwards: zone, hemisphere, easting, northing. */
fun Values.utm(i: Int, datum: Int? = null) = Utm(
    int(i),
    Hemisphere.entries.single { it.name.startsWith(string(i + 1)) },
    double(i + 2),
    double(i + 3),
    if (datum == null) Datum.WGS84 else datum(datum),
)

fun Utm.toList() = listOf(zone, hemisphere.name.take(1), easting, northing)

fun Mgrs.toList() = listOf(zone, band.toString(), column.toString(), row.toString(), easting, northing)

class UtmReferenceTest : ReferenceTest("utm") {
    init {
        val utm = arrayOf(exactly, exactly, withinAbsolute(NANOMETRES), withinAbsolute(NANOMETRES))
        // these are rounded to 9 and 12 decimals
        val projection = arrayOf(withinAbsolute(2.1e-9), withinAbsolute(2.1e-12))
        check("toUtm", each(*utm, *projection)) { geodetic(0, datum(1)).toUtm().run { toList() + convergence + scale } }
        // JavaScript calculates convergence and scale from latitude and longitude; here they are from easting and northing,
        // for which the series is less accurate far from the zone
        check("toUtmZoneOverride", each(*utm, withinAbsolute(1e-8), withinAbsolute(1e-10))) {
            geodetic(0).toUtm(int(1)).run { toList() + convergence + scale }
        }
        check("toLatLon", each(withinAbsolute(DEGREES), withinAbsolute(DEGREES), exactly, *projection)) {
            utm(0, 4).run { toGeodeticPoint().run { listOf(lat, lon, height) } + convergence + scale }
        }
        check("toString", exactly) { utm(0).format(int(4)) }
        check("parse", exactly) { Utm.parse(string(0)).toList() }
    }
}

class MgrsReferenceTest : ReferenceTest("mgrs") {
    init {
        check("latLonToMgrs", exactly) { geodetic(0).toUtm().toMgrs().toString() }
        check("utmToMgrs", exactly) { utm(0).toMgrs().toList() }
        check("toUtm", exactly) { Mgrs.parse(string(0)).toUtm().toList() }
        check("parse", exactly) { Mgrs.parse(string(0)).toList() }
        check("toString", exactly) { Mgrs.parse(string(0)).format(int(1)) }
    }
}

class OsGridRefReferenceTest : ReferenceTest("osgridref") {
    init {
        check("toOsGrid", exactly) { geodetic(0, datum(1)).toOsGridRef().run { listOf(easting, northing, toString()) } }
        check("toLatLon", geodeticWithin(DEGREES, HEIGHT)) { OsGridRef(double(0), double(1)).toGeodeticPoint(datum(2)) }
        check("toString", exactly) {
            OsGridRef(double(0), double(1)).run { if (int(2) == 0) formatNumeric() else format(int(2)) }
        }
        check("parse", exactly) { OsGridRef.parse(string(0)).run { listOf(easting, northing) } }
    }
}
