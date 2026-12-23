@file:JvmName("Ellipsoidal")
@file:JvmMultifileClass

package io.github.sfeatherstone.geodesy.ellipsoidal

import io.github.sfeatherstone.geodesy.Dms
import io.github.sfeatherstone.geodesy.Vector3d
import io.github.sfeatherstone.geodesy.internal.requireFinite
import io.github.sfeatherstone.geodesy.internal.toDegrees
import io.github.sfeatherstone.geodesy.internal.toFixed
import io.github.sfeatherstone.geodesy.internal.toRadians
import io.github.sfeatherstone.geodesy.nvector.NORTH_POLE
import io.github.sfeatherstone.geodesy.nvector.nvector
import io.github.sfeatherstone.geodesy.nvector.toDegreesLatLon
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A position as a unit vector normal to the surface of the ellipsoid, with a height above it.
 *
 * Unlike latitude and longitude, n-vectors have no singularities or discontinuities. See Kenneth Gade’s
 * ‘Non-singular Horizontal Position Representation’.
 *
 * @param vector Vector normal to the ellipsoid, x towards 0°N,0°E, y towards 0°N,90°E and z towards 90°N. This is
 *   normalised to unit length.
 * @param height Height above the ellipsoid in metres.
 * @param datum Datum that the point is defined in.
 */
public class Nvector @JvmOverloads constructor(
    vector: Vector3d,
    public val height: Double = 0.0,
    public val datum: Datum = Datum.WGS84,
) {
    /** Unit vector normal to the ellipsoid. */
    public val vector: Vector3d = vector.unit()

    init {
        require(vector.length > 0) { "an n-vector cannot have zero length" }
        requireFinite(height, "height")
    }

    @JvmOverloads
    public constructor(x: Double, y: Double, z: Double, height: Double = 0.0, datum: Datum = Datum.WGS84) :
        this(Vector3d(x, y, z), height, datum)

    /** Converts to latitude, longitude and height. */
    public fun toGeodeticPoint(): GeodeticPoint {
        val (lat, lon) = vector.toDegreesLatLon()
        return GeodeticPoint(lat, lon, height, datum)
    }

    /** Converts to geocentric (ECEF) cartesian coordinates. */
    public fun toCartesian(): Cartesian {
        val (_, _, b, f) = datum.ellipsoid
        val (x, y, z) = vector
        val h = height

        val m = (1 - f) * (1 - f) // (1−f)² = b²/a²
        val n = b / sqrt(x * x / m + y * y / m + z * z)

        return Cartesian(n * x / m + x * h, n * y / m + y * h, n * z + z * h, datum)
    }

    /** Formats as `[0.5000,0.5000,0.7071]`, followed by the height if [heightDecimals] is given: `[0.5000,0.5000,0.7071+1m]`. */
    @JvmOverloads
    public fun format(decimals: Int = 3, heightDecimals: Int? = null): String {
        val (x, y, z) = vector
        val h = if (heightDecimals ==
            null
        ) {
            ""
        } else {
            (if (height >= 0) "+" else "") + height.toFixed(heightDecimals) + "m"
        }
        return "[${x.toFixed(decimals)},${y.toFixed(decimals)},${z.toFixed(decimals)}$h]"
    }

    override fun toString(): String = format()

    override fun equals(other: Any?): Boolean =
        other is Nvector && vector == other.vector && height == other.height && datum == other.datum

    override fun hashCode(): Int = 31 * (31 * vector.hashCode() + (height + 0.0).hashCode()) + datum.hashCode()
}

/**
 * A difference between positions, in the local frame of the first: north and east along the plane tangential to
 * the ellipsoid, and down.
 *
 * @param north Metres towards north.
 * @param east Metres towards east.
 * @param down Metres towards the ellipsoid.
 */
public data class Ned(val north: Double, val east: Double, val down: Double) {
    init {
        requireFinite(north, "north")
        requireFinite(east, "east")
        requireFinite(down, "down")
    }

    /** Length in metres, in a straight line. */
    val length: Double get() = sqrt(north * north + east * east + down * down)

    /** Bearing in degrees clockwise from north. */
    val bearing: Double get() = Dms.wrap360(atan2(east, north).toDegrees())

    /** Elevation in degrees above the tangential plane; zero if there is no difference in position. */
    val elevation: Double get() = if (length == 0.0) 0.0 else -asin(down / length).toDegrees()

    /** Formats as `[N:-86127,E:-78901,D:1104]`. */
    @JvmOverloads
    public fun format(decimals: Int = 0): String =
        "[N:${north.toFixed(decimals)},E:${east.toFixed(decimals)},D:${down.toFixed(decimals)}]"

    override fun toString(): String = format()

    public companion object {
        /**
         * Creates a difference from a straight-line [distance] in metres, a [bearing] in degrees clockwise from
         * north, and an [elevation] in degrees above the tangential plane.
         */
        @JvmStatic
        public fun fromDistanceBearingElevation(distance: Double, bearing: Double, elevation: Double): Ned {
            val θ = bearing.toRadians()
            val α = elevation.toRadians()
            return Ned(
                north = cos(θ) * distance * cos(α),
                east = sin(θ) * distance * cos(α),
                down = -sin(α) * distance,
            )
        }
    }
}

/** Converts to an n-vector, in the same datum. */
public fun GeodeticPoint.toNvector(): Nvector = Nvector(nvector(lat, lon), height, datum)

/**
 * Converts to an n-vector, in the same datum.
 *
 * From ‘A Non-singular Horizontal Position Representation’, Gade 2010, eqn. 23.
 */
public fun Cartesian.toNvector(): Nvector {
    val a = datum.ellipsoid.a
    val e2 = datum.ellipsoid.eSq // e² = 1st eccentricity squared ≡ (a²-b²)/a²
    val e4 = e2 * e2 // e⁴

    val p = (x * x + y * y) / (a * a)
    val q = z * z * (1 - e2) / (a * a)
    val r = (p + q - e4) / 6
    val s = (e4 * p * q) / (4 * r * r * r)
    val t = cbrt(1 + s + sqrt(2 * s + s * s))
    val u = r * (1 + t + 1 / t)
    val v = sqrt(u * u + e4 * q)
    val w = e2 * (u + v - q) / (2 * v)
    val k = sqrt(u + v + w * w) - w
    val d = k * sqrt(x * x + y * y) / (k + e2)

    val tmp = 1 / sqrt(d * d + z * z)
    return Nvector(
        tmp * k / (k + e2) * x,
        tmp * k / (k + e2) * y,
        tmp * z,
        height = (k + e2 - 1) / k * sqrt(d * d + z * z),
        datum = datum,
    )
}

/**
 * The difference in position from this point to [point], in a straight line, relative to north, east and down
 * at this point. Both points should use the same datum.
 */
public fun GeodeticPoint.deltaTo(point: GeodeticPoint): Ned {
    val (n, e, d) = localAxes()
    val δ = point.toCartesian().toVector() - toCartesian().toVector()
    // rotate from the earth’s axes to local ones
    return Ned(north = n dot δ, east = e dot δ, down = d dot δ)
}

/** The point which differs in position by [delta] from this point, in the same datum. */
public fun GeodeticPoint.destinationPoint(delta: Ned): GeodeticPoint {
    val (n, e, d) = localAxes()
    // rotate from local axes to the earth’s
    val δ = n * delta.north + e * delta.east + d * delta.down
    val (x, y, z) = toCartesian().toVector() + δ
    return Cartesian(x, y, z, datum).toGeodeticPoint()
}

/** Unit vectors pointing north, east and down. */
private fun GeodeticPoint.localAxes(): Triple<Vector3d, Vector3d, Vector3d> {
    val up = toNvector().vector
    val d = -up // down (pointing opposite to n-vector)
    val e = (NORTH_POLE cross up).unit() // east (pointing perpendicular to the plane)
    val n = e cross d // north (by right hand rule)
    return Triple(n, e, d)
}
