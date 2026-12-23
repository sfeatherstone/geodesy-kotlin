@file:JvmName("Geodesy")
@file:JvmMultifileClass

package io.github.sfeatherstone.geodesy

import io.github.sfeatherstone.geodesy.internal.EPSILON
import io.github.sfeatherstone.geodesy.internal.parsing
import io.github.sfeatherstone.geodesy.internal.requireFinite
import io.github.sfeatherstone.geodesy.internal.toFixed
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic
import kotlin.math.abs

/** Mean radius of the earth, used by default for calculations on a sphere. */
public const val EARTH_RADIUS_METRES: Double = 6371e3

/** Length of a statute mile. */
public const val METRES_PER_MILE: Double = 1609.344

/** Length of a nautical mile. */
public const val METRES_PER_NAUTICAL_MILE: Double = 1852.0

/**
 * A latitude/longitude point on a spherical model earth.
 *
 * Calculations are extension functions, in two packages with largely matching names. Import from
 * `io.github.sfeatherstone.geodesy.spherical` for spherical trigonometry (including rhumb lines), or from `io.github.sfeatherstone.geodesy.nvector`
 * for vectors (including triangulation, segments, and enclosing polygons):
 *
 * ```
 * import io.github.sfeatherstone.geodesy.LatLon
 * import io.github.sfeatherstone.geodesy.spherical.distanceTo
 *
 * LatLon(52.205, 0.119).distanceTo(LatLon(48.857, 2.351)) // 404,279 m
 * ```
 *
 * For an ellipsoidal earth, heights and datums, see [io.github.sfeatherstone.geodesy.ellipsoidal.GeodeticPoint].
 *
 * Values outside the normal range are wrapped, so latitude 91° becomes 89° and longitude 181° becomes -179°.
 *
 * @param lat Latitude in degrees north of the equator.
 * @param lon Longitude in degrees east of the international reference meridian.
 */
public class LatLon(lat: Double, lon: Double) {
    /** Latitude in degrees north of the equator, -90..+90. */
    public val lat: Double

    /** Longitude in degrees east of the international reference meridian, -180..+180. */
    public val lon: Double

    init {
        requireFinite(lat, "latitude")
        requireFinite(lon, "longitude")
        this.lat = Dms.wrap90(lat)
        this.lon = Dms.wrap180(lon)
    }

    public operator fun component1(): Double = lat

    public operator fun component2(): Double = lon

    /** Whether [other] has the same latitude and longitude to within [toleranceDegrees]. */
    @JvmOverloads
    public fun isCloseTo(other: LatLon, toleranceDegrees: Double = 1e-9): Boolean =
        abs(lat - other.lat) <= toleranceDegrees && abs(Dms.wrap180(lon - other.lon)) <= toleranceDegrees

    /** Whether [other] is the same point other than for rounding of the last digit. */
    internal fun coincidesWith(other: LatLon): Boolean =
        abs(lat - other.lat) <= EPSILON && abs(lon - other.lon) <= EPSILON

    /** Formats as degrees, minutes and/or seconds with compass directions: `51.4779° N, 000.0015° W`. */
    @JvmOverloads
    public fun format(
        format: DmsFormat = DmsFormat.DEGREES,
        decimals: Int = format.defaultDecimals,
        separator: String = Dms.DEFAULT_SEPARATOR,
    ): String = Dms.formatLatitude(lat, format, decimals, separator) + ", " +
        Dms.formatLongitude(lon, format, decimals, separator)

    /** Formats as signed decimal degrees: `51.4779,-0.0015`. */
    @JvmOverloads
    public fun formatNumeric(decimals: Int = 4): String = "${lat.toFixed(decimals)},${lon.toFixed(decimals)}"

    /** Returns this point as a GeoJSON geometry. */
    public fun toGeoJson(): String = """{"type":"Point","coordinates":[$lon,$lat]}"""

    override fun toString(): String = format()

    // compared as numbers, so that 0.0 equals -0.0
    override fun equals(other: Any?): Boolean = other is LatLon && lat == other.lat && lon == other.lon

    override fun hashCode(): Int = 31 * (lat + 0.0).hashCode() + (lon + 0.0).hashCode()

    public companion object {
        /**
         * Parses a comma-separated latitude and longitude, each in any form accepted by [Dms.parse]:
         * `51.47788, -0.00147` or `51°28′40″N, 000°00′05″W`.
         *
         * @throws IllegalArgumentException if [text] cannot be understood.
         */
        @JvmStatic
        public fun parse(text: String): LatLon = parsing("point", text) { parseOrNull(text) }

        /** As [parse], but returns null if [text] cannot be understood. */
        @JvmStatic
        public fun parseOrNull(text: String): LatLon? {
            val parts = text.split(',')
            return if (parts.size == 2) parseOrNull(parts[0], parts[1]) else null
        }

        /**
         * Parses a latitude and longitude, each in any form accepted by [Dms.parse].
         *
         * @throws IllegalArgumentException if either cannot be understood.
         */
        @JvmStatic
        public fun parse(lat: String, lon: String): LatLon = parsing("point", "$lat, $lon") { parseOrNull(lat, lon) }

        /** As [parse], but returns null if [lat] or [lon] cannot be understood. */
        @JvmStatic
        public fun parseOrNull(lat: String, lon: String): LatLon? {
            return LatLon(Dms.parseOrNull(lat) ?: return null, Dms.parseOrNull(lon) ?: return null)
        }
    }
}
