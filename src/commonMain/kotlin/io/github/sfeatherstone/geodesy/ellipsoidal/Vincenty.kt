/*
 * Distances and bearings between points, and destination points given start points and initial bearings,
 * along geodesics on an ellipsoidal earth, using the direct and inverse solutions devised by Thaddeus
 * Vincenty. These are accurate to within 0.5 mm distance, 0.000015″ bearing.
 *
 * From: T Vincenty, "Direct and Inverse Solutions of Geodesics on the Ellipsoid with application of
 * nested equations", Survey Review, vol XXIII no 176, 1975. www.ngs.noaa.gov/PUBS_LIB/inverse.pdf.
 */
@file:JvmName("Ellipsoidal")
@file:JvmMultifileClass

package io.github.sfeatherstone.geodesy.ellipsoidal

import io.github.sfeatherstone.geodesy.Dms
import io.github.sfeatherstone.geodesy.internal.EPSILON
import io.github.sfeatherstone.geodesy.internal.requireFinite
import io.github.sfeatherstone.geodesy.internal.toDegrees
import io.github.sfeatherstone.geodesy.internal.toRadians
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * The geodesic between two points.
 *
 * @property distance Length in metres.
 * @property initialBearing Bearing at the start in degrees clockwise from north, or null if the points are coincident.
 * @property finalBearing Bearing at the end in degrees clockwise from north, or null if the points are coincident.
 */
public data class Geodesic(val distance: Double, val initialBearing: Double?, val finalBearing: Double?)

/**
 * The end of a geodesic.
 *
 * @property point Destination, in the same datum as the start.
 * @property finalBearing Bearing on arrival in degrees clockwise from north, or null if the distance is zero.
 */
public data class GeodesicDestination(val point: GeodeticPoint, val finalBearing: Double?)

/**
 * Distance in metres from this point to [point] along the surface of the ellipsoid; null if the points are
 * so nearly antipodal that Vincenty’s formula fails to converge.
 *
 * To also get bearings, [geodesicTo] saves repeating the calculation. Points should use the same datum,
 * though only this point’s is used.
 *
 * @throws IllegalArgumentException if either point is not at zero height.
 */
public fun GeodeticPoint.distanceTo(point: GeodeticPoint): Double? = geodesicTo(point)?.distance

/**
 * Bearing in degrees clockwise from north, on departing this point along the geodesic to [point]; null if
 * the points are coincident, or so nearly antipodal that Vincenty’s formula fails to converge.
 *
 * @throws IllegalArgumentException if either point is not at zero height.
 */
public fun GeodeticPoint.initialBearingTo(point: GeodeticPoint): Double? = geodesicTo(point)?.initialBearing

/**
 * Bearing in degrees clockwise from north, on arriving at [point] along the geodesic from this point; null
 * if the points are coincident, or so nearly antipodal that Vincenty’s formula fails to converge.
 *
 * @throws IllegalArgumentException if either point is not at zero height.
 */
public fun GeodeticPoint.finalBearingTo(point: GeodeticPoint): Double? = geodesicTo(point)?.finalBearing

/**
 * The point reached by travelling [distance] metres along the geodesic which departs on [bearing] degrees.
 *
 * @throws IllegalArgumentException if this point is not at zero height.
 */
public fun GeodeticPoint.destinationPoint(distance: Double, bearing: Double): GeodeticPoint =
    destination(distance, bearing).point

/**
 * Bearing on arrival, having travelled [distance] metres along the geodesic which departs on [bearing]
 * degrees; null if the distance is zero.
 *
 * @throws IllegalArgumentException if this point is not at zero height.
 */
public fun GeodeticPoint.finalBearingOn(distance: Double, bearing: Double): Double? =
    destination(distance, bearing).finalBearing

/**
 * The point at [fraction] of the way along the geodesic from this point (0) to [point] (1); null if the points
 * are so nearly antipodal that Vincenty’s formula fails to converge.
 *
 * @throws IllegalArgumentException if either point is not at zero height.
 */
public fun GeodeticPoint.intermediatePointTo(point: GeodeticPoint, fraction: Double): GeodeticPoint? {
    requireFinite(fraction, "fraction")
    if (fraction == 0.0) return this
    if (fraction == 1.0) return point
    val geodesic = geodesicTo(point) ?: return null
    val bearing = geodesic.initialBearing ?: return this
    return destinationPoint(geodesic.distance * fraction, bearing)
}

/**
 * Vincenty’s direct solution: the point reached by travelling [distance] metres along the geodesic which
 * departs on [bearing] degrees, and the bearing on arrival.
 *
 * @throws IllegalArgumentException if this point is not at zero height.
 */
public fun GeodeticPoint.destination(distance: Double, bearing: Double): GeodesicDestination {
    requireFinite(distance, "distance")
    requireFinite(bearing, "bearing")
    requireOnSurface(this)
    if (distance == 0.0) return GeodesicDestination(this, null)

    val φ1 = lat.toRadians()
    val λ1 = lon.toRadians()
    val α1 = bearing.toRadians()
    val s = distance
    val (_, a, b, f) = ellipsoid

    val sinα1 = sin(α1)
    val cosα1 = cos(α1)

    // U = reduced latitude, defined by tan U = (1-f)·tanφ
    val tanU1 = (1 - f) * tan(φ1)
    val cosU1 = 1 / sqrt(1 + tanU1 * tanU1)
    val sinU1 = tanU1 * cosU1
    val σ1 = atan2(tanU1, cosα1) // angular distance on the sphere from the equator to P1
    val sinα = cosU1 * sinα1 // α = azimuth of the geodesic at the equator
    val cosSqα = 1 - sinα * sinα
    val (A, B) = seriesCoefficients(cosSqα, a, b)

    var σ = s / (b * A) // angular distance P₁ P₂ on the sphere
    var sinσ: Double
    var cosσ: Double
    var cos2σₘ: Double // σₘ = angular distance on the sphere from the equator to the midpoint of the line
    var iterations = 0
    do {
        cos2σₘ = cos(2 * σ1 + σ)
        sinσ = sin(σ)
        cosσ = cos(σ)
        val σʹ = σ
        σ = s / (b * A) + Δσ(B, sinσ, cosσ, cos2σₘ)
        // ‘iterate until negligible change in σ’ (≈0.006mm)
    } while (abs(σ - σʹ) > 1e-12 && ++iterations < 100)
    check(iterations < 100) { "Vincenty formula failed to converge" } // not possible?

    val x = sinU1 * sinσ - cosU1 * cosσ * cosα1
    val φ2 = atan2(sinU1 * cosσ + cosU1 * sinσ * cosα1, (1 - f) * sqrt(sinα * sinα + x * x))
    val λ = atan2(sinσ * sinα1, cosU1 * cosσ - sinU1 * sinσ * cosα1)
    val L = λ - correctionToλ(f, sinα, cosSqα, σ, sinσ, cosσ, cos2σₘ)
    val λ2 = λ1 + L
    val α2 = atan2(sinα, -x)

    return GeodesicDestination(
        point = GeodeticPoint(φ2.toDegrees(), λ2.toDegrees(), 0.0, datum),
        finalBearing = Dms.wrap360(α2.toDegrees()),
    )
}

/**
 * Vincenty’s inverse solution: the distance and bearings from this point to [point] along the surface of the
 * ellipsoid. This is null if the points are so nearly antipodal that the formula fails to converge.
 *
 * Points should use the same datum, though only this point’s is used.
 *
 * @throws IllegalArgumentException if either point is not at zero height.
 */
public fun GeodeticPoint.geodesicTo(point: GeodeticPoint): Geodesic? {
    requireOnSurface(this)
    requireOnSurface(point)
    val φ1 = lat.toRadians()
    val φ2 = point.lat.toRadians()
    val (_, a, b, f) = ellipsoid

    // L = difference in longitude, U = reduced latitude, defined by tan U = (1-f)·tanφ
    val L = point.lon.toRadians() - lon.toRadians()
    val tanU1 = (1 - f) * tan(φ1)
    val cosU1 = 1 / sqrt(1 + tanU1 * tanU1)
    val sinU1 = tanU1 * cosU1
    val tanU2 = (1 - f) * tan(φ2)
    val cosU2 = 1 / sqrt(1 + tanU2 * tanU2)
    val sinU2 = tanU2 * cosU2

    val antipodal = abs(L) > PI / 2 || abs(φ2 - φ1) > PI / 2

    var λ = L // difference in longitude on an auxiliary sphere
    var sinλ: Double
    var cosλ: Double
    var σ = if (antipodal) PI else 0.0 // angular distance P₁ P₂ on the sphere
    var sinσ = 0.0
    var cosσ = if (antipodal) -1.0 else 1.0
    var sinSqσ: Double
    var cos2σₘ = 1.0 // σₘ = angular distance on the sphere from the equator to the midpoint of the line
    var cosSqα = 1.0 // α = azimuth of the geodesic at the equator
    var iterations = 0
    do {
        sinλ = sin(λ)
        cosλ = cos(λ)
        val p = cosU2 * sinλ
        val q = cosU1 * sinU2 - sinU1 * cosU2 * cosλ
        sinSqσ = p * p + q * q
        if (abs(sinSqσ) < 1e-24) break // co-incident/antipodal points (σ < ≈0.006mm)
        sinσ = sqrt(sinSqσ)
        cosσ = sinU1 * sinU2 + cosU1 * cosU2 * cosλ
        σ = atan2(sinσ, cosσ)
        val sinα = cosU1 * cosU2 * sinλ / sinσ
        cosSqα = 1 - sinα * sinα
        cos2σₘ = if (cosSqα != 0.0) cosσ - 2 * sinU1 * sinU2 / cosSqα else 0.0 // on equatorial line cos²α = 0 (§6)
        val λʹ = λ
        λ = L + correctionToλ(f, sinα, cosSqα, σ, sinσ, cosσ, cos2σₘ)
        if ((if (antipodal) abs(λ) - PI else abs(λ)) > PI) return null
        // ‘iterate until negligible change in λ’ (≈0.006mm)
    } while (abs(λ - λʹ) > 1e-12 && ++iterations < 1000)
    if (iterations >= 1000) return null

    val (A, B) = seriesCoefficients(cosSqα, a, b)
    val s = b * A * (σ - Δσ(B, sinσ, cosσ, cos2σₘ)) // length of the geodesic
    if (abs(s) < EPSILON) return Geodesic(s, null, null)

    // note special handling of exactly antipodal points where sin²σ = 0 (due to discontinuity
    // atan2(0, 0) = 0 but atan2(ε, 0) = π/2 / 90°) - in which case bearing is always meridional, due north (or due south!)
    // α = azimuths of the geodesic; α2 the direction P₁ P₂ produced
    val exactlyAntipodal = abs(sinSqσ) < EPSILON
    val α1 = if (exactlyAntipodal) 0.0 else atan2(cosU2 * sinλ, cosU1 * sinU2 - sinU1 * cosU2 * cosλ)
    val α2 = if (exactlyAntipodal) PI else atan2(cosU1 * sinλ, -sinU1 * cosU2 + cosU1 * sinU2 * cosλ)

    return Geodesic(s, Dms.wrap360(α1.toDegrees()), Dms.wrap360(α2.toDegrees()))
}

private fun requireOnSurface(point: GeodeticPoint) {
    require(point.height == 0.0) { "point must be on the surface of the ellipsoid, not at height ${point.height}" }
}

/** Vincenty’s A and B (eqn. 3, 4). */
private fun seriesCoefficients(cosSqα: Double, a: Double, b: Double): Pair<Double, Double> {
    val uSq = cosSqα * (a * a - b * b) / (b * b)
    val A = 1 + uSq / 16384 * (4096 + uSq * (-768 + uSq * (320 - 175 * uSq)))
    val B = uSq / 1024 * (256 + uSq * (-128 + uSq * (74 - 47 * uSq)))
    return A to B
}

/** Vincenty’s Δσ (eqn. 6). */
@Suppress("ktlint:standard:function-naming")
private fun Δσ(B: Double, sinσ: Double, cosσ: Double, cos2σₘ: Double) =
    B * sinσ * (
        cos2σₘ + B / 4 * (
            cosσ * (-1 + 2 * cos2σₘ * cos2σₘ) -
                B / 6 * cos2σₘ * (-3 + 4 * sinσ * sinσ) * (-3 + 4 * cos2σₘ * cos2σₘ)
            )
        )

/** Difference between longitude on the auxiliary sphere and on the ellipsoid (eqn. 10, 11). */
private fun correctionToλ(
    f: Double,
    sinα: Double,
    cosSqα: Double,
    σ: Double,
    sinσ: Double,
    cosσ: Double,
    cos2σₘ: Double,
): Double {
    val C = f / 16 * cosSqα * (4 + f * (4 - 3 * cosSqα))
    return (1 - C) * f * sinα * (σ + C * sinσ * (cos2σₘ + C * cosσ * (-1 + 2 * cos2σₘ * cos2σₘ)))
}
