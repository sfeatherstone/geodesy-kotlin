package io.github.sfeatherstone.geodesy.ellipsoidal

import io.github.sfeatherstone.geodesy.Dms
import io.github.sfeatherstone.geodesy.DmsFormat
import io.github.sfeatherstone.geodesy.Vector3d
import io.github.sfeatherstone.geodesy.internal.toDegrees
import io.github.sfeatherstone.geodesy.internal.toFixed
import io.github.sfeatherstone.geodesy.internal.toRadians
import kotlin.jvm.JvmSynthetic
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.withSign

/** A latitude/longitude point on, above or below the surface of an ellipsoidal model earth. */
public sealed interface EllipsoidalPoint {
    /** Geodetic latitude in degrees north of the equator, -90..+90. */
    public val lat: Double

    /** Longitude in degrees east of the international reference meridian, -180..+180. */
    public val lon: Double

    /** Height above the ellipsoid in metres. */
    public val height: Double

    /** The ellipsoid that the coordinates refer to. */
    public val ellipsoid: Ellipsoid

    /**
     * Formats as degrees, minutes and/or seconds with compass directions, followed by the height if
     * [heightDecimals] is given: `51.4779° N, 000.0015° W +42m`.
     */
    public fun format(
        format: DmsFormat = DmsFormat.DEGREES,
        decimals: Int = format.defaultDecimals,
        heightDecimals: Int? = null,
        separator: String = Dms.DEFAULT_SEPARATOR,
    ): String = Dms.formatLatitude(lat, format, decimals, separator) + ", " +
        Dms.formatLongitude(lon, format, decimals, separator) + formatHeight(heightDecimals)

    /** Formats as signed decimal degrees, followed by the height if [heightDecimals] is given: `51.4779, -0.0015 +42m`. */
    public fun formatNumeric(decimals: Int = 4, heightDecimals: Int? = null): String =
        "${lat.toFixed(decimals)}, ${lon.toFixed(decimals)}${formatHeight(heightDecimals)}"

    private fun formatHeight(decimals: Int?) =
        if (decimals == null) "" else (if (height >= 0) " +" else " ") + height.toFixed(decimals) + "m"
}

/** Latitude and longitude in degrees, and height in metres. */
internal data class Geodetic(val lat: Double, val lon: Double, val height: Double)

/** Geocentric (ECEF) coordinates in metres. */
@JvmSynthetic
internal fun EllipsoidalPoint.toGeocentric(): Vector3d {
    // x = (ν+h)⋅cosφ⋅cosλ, y = (ν+h)⋅cosφ⋅sinλ, z = (ν⋅(1-e²)+h)⋅sinφ
    // where ν = a/√(1−e²⋅sinφ⋅sinφ), e² = (a²-b²)/a² or (better conditioned) 2⋅f-f²
    val φ = lat.toRadians()
    val λ = lon.toRadians()
    val h = height
    val sinφ = sin(φ)
    val cosφ = cos(φ)
    val eSq = ellipsoid.eSq // 1st eccentricity squared ≡ (a²-b²)/a²
    val ν = ellipsoid.a / sqrt(1 - eSq * sinφ * sinφ) // radius of curvature in prime vertical

    return Vector3d((ν + h) * cosφ * cos(λ), (ν + h) * cosφ * sin(λ), (ν * (1 - eSq) + h) * sinφ)
}

/**
 * Converts from geocentric (ECEF) coordinates.
 *
 * Uses Bowring’s (1985) formulation for μm precision in concise form; ‘The accuracy of geodetic
 * latitude and height equations’, B R Bowring, Survey Review vol 28, 218, Oct 1985.
 */
@JvmSynthetic
internal fun Vector3d.toGeodetic(ellipsoid: Ellipsoid): Geodetic {
    val (a, b) = ellipsoid.a to ellipsoid.b
    val e2 = ellipsoid.eSq // 1st eccentricity squared ≡ (a²−b²)/a²
    val ε2 = e2 / (1 - e2) // 2nd eccentricity squared ≡ (a²−b²)/b²
    val p = sqrt(x * x + y * y) // distance from minor axis
    val R = sqrt(p * p + z * z) // polar radius

    val φ = when {
        p == 0.0 && z != 0.0 -> (kotlin.math.PI / 2).withSign(z)

        // on the polar axis

        z == 0.0 -> 0.0

        // on the equatorial plane

        else -> {
            // parametric latitude (Bowring eqn.17, replacing tanβ = z·a / p·b)
            val tanβ = (b * z) / (a * p) * (1 + ε2 * b / R)
            val sinβ = tanβ / sqrt(1 + tanβ * tanβ)
            val cosβ = sinβ / tanβ
            // geodetic latitude (Bowring eqn.18: tanφ = z+ε²⋅b⋅sin³β / p−e²⋅cos³β)
            atan2(z + ε2 * b * sinβ * sinβ * sinβ, p - e2 * a * cosβ * cosβ * cosβ)
        }
    }
    val λ = atan2(y, x)

    // height above ellipsoid (Bowring eqn.7)
    val sinφ = sin(φ)
    val cosφ = cos(φ)
    val ν = a / sqrt(1 - e2 * sinφ * sinφ) // length of the normal terminated by the minor axis
    val h = p * cosφ + z * sinφ - (a * a / ν)

    return Geodetic(φ.toDegrees(), λ.toDegrees(), h)
}
