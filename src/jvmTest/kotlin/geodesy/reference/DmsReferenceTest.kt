package geodesy.reference

import geodesy.CompassPrecision
import geodesy.Dms
import geodesy.DmsFormat
import geodesy.DmsLocale
import java.util.Locale

fun dmsFormat(code: String) = when (code) {
    "d" -> DmsFormat.DEGREES
    "dm" -> DmsFormat.DEGREES_MINUTES
    "dms" -> DmsFormat.DEGREES_MINUTES_SECONDS
    else -> error(code)
}

class DmsReferenceTest : ReferenceTest("dms") {
    init {
        check("parse", within(1e-15)) { Dms.parseOrNull(string(0)) }
        check("toDms", exactly) { formatted(Dms::format) }
        check("toLat", exactly) { formatted(Dms::formatLatitude) }
        check("toLon", exactly) { formatted(Dms::formatLongitude) }
        check("toBrng", exactly) { formatted(Dms::formatBearing) }
        check("compassPoint", exactly) { Dms.compassPoint(double(0), CompassPrecision.entries[int(1) - 1]) }
        check("wrap90", exactly) { Dms.wrap90(double(0)) }
        check("wrap180", exactly) { Dms.wrap180(double(0)) }
        check("wrap360", exactly) { Dms.wrap360(double(0)) }
        check("toLocale", exactly) { DmsLocale.toLocale(string(0), Locale.forLanguageTag(string(1))) }
        check("fromLocale", exactly) { DmsLocale.fromLocale(string(0), Locale.forLanguageTag(string(1))) }
    }

    private fun Values.formatted(format: (Double, DmsFormat, Int, String) -> String): String {
        val dmsFormat = dmsFormat(string(1))
        return format(double(0), dmsFormat, intOrNull(2) ?: dmsFormat.defaultDecimals, string(3))
    }
}
