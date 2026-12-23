@file:JvmName("Ellipsoidal")
@file:JvmMultifileClass

package io.github.sfeatherstone.geodesy.ellipsoidal

import io.github.sfeatherstone.geodesy.Dms
import io.github.sfeatherstone.geodesy.LatLon
import io.github.sfeatherstone.geodesy.Vector3d
import io.github.sfeatherstone.geodesy.internal.parsing
import io.github.sfeatherstone.geodesy.internal.requireFinite
import io.github.sfeatherstone.geodesy.internal.toFixed
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic
import kotlin.math.abs

/**
 * A latitude/longitude point on an ellipsoidal model earth, using a given [datum].
 *
 * ```
 * val greenwich = GeodeticPoint(51.47788, -0.00147)
 * greenwich.toDatum(Datum.OSGB36) // 51.4774° N, 000.0001° E
 * greenwich.toCartesian()         // [3980574,-102,4966825]
 * ```
 *
 * Distances and bearings along the surface use Vincenty’s formulae: see [distanceTo] and
 * [destinationPoint]. For grid references see `io.github.sfeatherstone.geodesy.grid`; for points in modern reference frames
 * see [FramePoint].
 *
 * Values outside the normal range are wrapped, so latitude 91° becomes 89° and longitude 181° becomes -179°.
 *
 * @param lat Geodetic latitude in degrees north of the equator.
 * @param lon Longitude in degrees east of the international reference meridian.
 * @param height Height above the ellipsoid in metres.
 * @param datum Datum that the point is defined in.
 */
public class GeodeticPoint @JvmOverloads constructor(
    lat: Double,
    lon: Double,
    override val height: Double = 0.0,
    public val datum: Datum = Datum.WGS84,
) : EllipsoidalPoint {
    override val lat: Double
    override val lon: Double
    override val ellipsoid: Ellipsoid get() = datum.ellipsoid

    init {
        requireFinite(lat, "latitude")
        requireFinite(lon, "longitude")
        requireFinite(height, "height")
        this.lat = Dms.wrap90(lat)
        this.lon = Dms.wrap180(lon)
    }

    public operator fun component1(): Double = lat

    public operator fun component2(): Double = lon

    public operator fun component3(): Double = height

    public operator fun component4(): Datum = datum

    /** Returns a copy with some values replaced. Changing the datum does not convert it: see [toDatum]. */
    @JvmOverloads
    public fun copy(
        lat: Double = this.lat,
        lon: Double = this.lon,
        height: Double = this.height,
        datum: Datum = this.datum,
    ): GeodeticPoint = GeodeticPoint(lat, lon, height, datum)

    /** Converts this point to another [datum]. */
    public fun toDatum(datum: Datum): GeodeticPoint =
        if (datum == this.datum) this else toCartesian().toDatum(datum).toGeodeticPoint()

    /** Converts to geocentric (ECEF) cartesian coordinates, in the same datum. */
    public fun toCartesian(): Cartesian {
        val (x, y, z) = toGeocentric()
        return Cartesian(x, y, z, datum)
    }

    /** The same latitude and longitude for use on a spherical earth, without height or datum. */
    public fun toLatLon(): LatLon = LatLon(lat, lon)

    /**
     * Whether [other] has the same datum, the same latitude and longitude to within [toleranceDegrees],
     * and the same height to within [toleranceMetres].
     */
    @JvmOverloads
    public fun isCloseTo(
        other: GeodeticPoint,
        toleranceDegrees: Double = 1e-9,
        toleranceMetres: Double = 1e-4,
    ): Boolean = datum == other.datum && toLatLon().isCloseTo(other.toLatLon(), toleranceDegrees) &&
        abs(height - other.height) <= toleranceMetres

    override fun toString(): String = format()

    // compared as numbers, so that 0.0 equals -0.0
    override fun equals(other: Any?): Boolean = other is GeodeticPoint &&
        lat == other.lat && lon == other.lon && height == other.height && datum == other.datum

    override fun hashCode(): Int =
        31 * (31 * (31 * (lat + 0.0).hashCode() + (lon + 0.0).hashCode()) + (height + 0.0).hashCode()) +
            datum.hashCode()

    public companion object {
        /**
         * Parses a comma-separated latitude and longitude, each in any form accepted by [Dms.parse]:
         * `51.47788, -0.00147` or `51°28′40″N, 000°00′05″W`.
         *
         * @throws IllegalArgumentException if [text] cannot be understood.
         */
        @JvmStatic
        @JvmOverloads
        public fun parse(text: String, height: Double = 0.0, datum: Datum = Datum.WGS84): GeodeticPoint =
            parsing("point", text) { parseOrNull(text, height, datum) }

        /** As [parse], but returns null if [text] cannot be understood. */
        @JvmStatic
        @JvmOverloads
        public fun parseOrNull(text: String, height: Double = 0.0, datum: Datum = Datum.WGS84): GeodeticPoint? =
            LatLon.parseOrNull(text)?.toGeodeticPoint(height, datum)

        /**
         * Parses a latitude and longitude, each in any form accepted by [Dms.parse].
         *
         * @throws IllegalArgumentException if either cannot be understood.
         */
        @JvmStatic
        @JvmOverloads
        public fun parse(
            lat: String,
            lon: String,
            height: Double = 0.0,
            datum: Datum = Datum.WGS84,
        ): GeodeticPoint = LatLon.parse(lat, lon).toGeodeticPoint(height, datum)
    }
}

/** This latitude and longitude as a point on an ellipsoidal earth. */
@JvmOverloads
public fun LatLon.toGeodeticPoint(height: Double = 0.0, datum: Datum = Datum.WGS84): GeodeticPoint =
    GeodeticPoint(lat, lon, height, datum)

/**
 * Geocentric (ECEF: earth-centred earth-fixed) cartesian coordinates, using a given [datum].
 *
 * @param x Metres from the centre of the earth towards 0°N, 0°E.
 * @param y Metres from the centre of the earth towards 0°N, 90°E.
 * @param z Metres from the centre of the earth towards 90°N.
 * @param datum Datum that the point is defined in.
 */
public data class Cartesian @JvmOverloads constructor(
    val x: Double,
    val y: Double,
    val z: Double,
    val datum: Datum = Datum.WGS84,
) {
    /** These coordinates as a plain vector. */
    public fun toVector(): Vector3d = Vector3d(x, y, z)

    /** Converts to (geodetic) latitude, longitude and height, in the same datum. */
    public fun toGeodeticPoint(): GeodeticPoint {
        val (lat, lon, height) = toVector().toGeodetic(datum.ellipsoid)
        return GeodeticPoint(lat, lon, height, datum)
    }

    /**
     * Converts to another [datum], by a Helmert transformation. Between two datums which are both other
     * than WGS84, this goes via WGS84.
     */
    public fun toDatum(datum: Datum): Cartesian {
        val transformed = when {
            datum == this.datum -> return this
            this.datum == Datum.WGS84 -> datum.fromWgs84.apply(toVector())
            datum == Datum.WGS84 -> (-this.datum.fromWgs84).apply(toVector())
            else -> datum.fromWgs84.apply(toDatum(Datum.WGS84).toVector())
        }
        return Cartesian(transformed.x, transformed.y, transformed.z, datum)
    }

    /** Formats as `[3194419,3194419,4487348]`. */
    @JvmOverloads
    public fun format(decimals: Int = 0): String =
        "[${x.toFixed(decimals)},${y.toFixed(decimals)},${z.toFixed(decimals)}]"

    override fun toString(): String = format()
}
