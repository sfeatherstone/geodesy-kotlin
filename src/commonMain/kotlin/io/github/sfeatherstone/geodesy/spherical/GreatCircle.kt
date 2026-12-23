/*
 * Great circle (orthodromic) calculations on a spherical earth, using spherical trigonometry.
 *
 * Greek letters are used for angles in radians (φ latitude, λ longitude, θ bearing, δ angular
 * distance), to distinguish them from angles in degrees. ‘Bearing’ is always clockwise from north.
 */
@file:JvmName("Spherical")
@file:JvmMultifileClass

package io.github.sfeatherstone.geodesy.spherical

import io.github.sfeatherstone.geodesy.Dms
import io.github.sfeatherstone.geodesy.EARTH_RADIUS_METRES
import io.github.sfeatherstone.geodesy.GreatCirclePath
import io.github.sfeatherstone.geodesy.LatLon
import io.github.sfeatherstone.geodesy.internal.EPSILON
import io.github.sfeatherstone.geodesy.internal.requireFinite
import io.github.sfeatherstone.geodesy.internal.toDegrees
import io.github.sfeatherstone.geodesy.internal.toRadians
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

/** Distance along the surface from this point to [point], in the units of [radius]; uses the haversine formula. */
@JvmOverloads
public fun LatLon.distanceTo(point: LatLon, radius: Double = EARTH_RADIUS_METRES): Double {
    requireFinite(radius, "radius")
    return radius * angularDistanceTo(point)
}

/** Angular distance in radians. */
private fun LatLon.angularDistanceTo(point: LatLon): Double {
    // a = sin²(Δφ/2) + cos(φ1)⋅cos(φ2)⋅sin²(Δλ/2)
    // δ = 2·atan2(√(a), √(1−a))
    // see mathforum.org/library/drmath/view/51879.html for derivation
    val φ1 = lat.toRadians()
    val φ2 = point.lat.toRadians()
    val Δφ = φ2 - φ1
    val Δλ = point.lon.toRadians() - lon.toRadians()

    val haversine = sin(Δφ / 2) * sin(Δφ / 2) + cos(φ1) * cos(φ2) * sin(Δλ / 2) * sin(Δλ / 2)
    val a = min(haversine, 1.0) // rounding can take it just over 1 for antipodal points
    return 2 * atan2(sqrt(a), sqrt(1 - a))
}

/** Bearing on leaving this point for [point], 0°..360°, or null if the points are coincident. */
public fun LatLon.initialBearingTo(point: LatLon): Double? {
    if (coincidesWith(point)) return null

    // tanθ = sinΔλ⋅cosφ2 / cosφ1⋅sinφ2 − sinφ1⋅cosφ2⋅cosΔλ
    // see mathforum.org/library/drmath/view/55417.html for derivation
    val φ1 = lat.toRadians()
    val φ2 = point.lat.toRadians()
    val Δλ = (point.lon - lon).toRadians()

    val x = cos(φ1) * sin(φ2) - sin(φ1) * cos(φ2) * cos(Δλ)
    val y = sin(Δλ) * cos(φ2)
    return Dms.wrap360(atan2(y, x).toDegrees())
}

/**
 * Bearing on arriving at [point] from this point, 0°..360°, or null if the points are coincident.
 *
 * This differs from the initial bearing by varying degrees, depending on distance and latitude.
 */
public fun LatLon.finalBearingTo(point: LatLon): Double? =
    // initial bearing from destination back to this point, reversed
    point.initialBearingTo(this)?.let { Dms.wrap360(it + 180) }

/** The point half way from this point to [point]. */
public fun LatLon.midpointTo(point: LatLon): LatLon {
    // φm = atan2( sinφ1 + sinφ2, √( (cosφ1 + cosφ2⋅cosΔλ)² + cos²φ2⋅sin²Δλ ) )
    // λm = λ1 + atan2(cosφ2⋅sinΔλ, cosφ1 + cosφ2⋅cosΔλ)
    // midpoint is sum of vectors to two points: mathforum.org/library/drmath/view/51822.html
    val φ1 = lat.toRadians()
    val λ1 = lon.toRadians()
    val φ2 = point.lat.toRadians()
    val Δλ = (point.lon - lon).toRadians()

    // sum of the vectors to the two points, with this point on the prime meridian
    val x = cos(φ1) + cos(φ2) * cos(Δλ)
    val y = cos(φ2) * sin(Δλ)
    val z = sin(φ1) + sin(φ2)

    val φm = atan2(z, sqrt(x * x + y * y))
    val λm = λ1 + atan2(y, x)
    return LatLon(φm.toDegrees(), λm.toDegrees())
}

/** The point a given [fraction] of the way from this point (0.0) to [point] (1.0). */
public fun LatLon.intermediatePointTo(point: LatLon, fraction: Double): LatLon {
    requireFinite(fraction, "fraction")
    if (coincidesWith(point)) return this

    val φ1 = lat.toRadians()
    val λ1 = lon.toRadians()
    val φ2 = point.lat.toRadians()
    val λ2 = point.lon.toRadians()

    val δ = angularDistanceTo(point)
    val a = sin((1 - fraction) * δ) / sin(δ)
    val b = sin(fraction * δ) / sin(δ)

    val x = a * cos(φ1) * cos(λ1) + b * cos(φ2) * cos(λ2)
    val y = a * cos(φ1) * sin(λ1) + b * cos(φ2) * sin(λ2)
    val z = a * sin(φ1) + b * sin(φ2)

    return LatLon(atan2(z, sqrt(x * x + y * y)).toDegrees(), atan2(y, x).toDegrees())
}

/** The point reached by travelling [distance] (in the units of [radius]) from this point on an initial [bearing]. */
@JvmOverloads
public fun LatLon.destinationPoint(
    distance: Double,
    bearing: Double,
    radius: Double = EARTH_RADIUS_METRES,
): LatLon {
    requireFinite(distance, "distance")
    requireFinite(bearing, "bearing")
    requireFinite(radius, "radius")

    // sinφ2 = sinφ1⋅cosδ + cosφ1⋅sinδ⋅cosθ
    // tanΔλ = sinθ⋅sinδ⋅cosφ1 / cosδ−sinφ1⋅sinφ2
    // see mathforum.org/library/drmath/view/52049.html for derivation
    val δ = distance / radius // angular distance in radians
    val θ = bearing.toRadians()
    val φ1 = lat.toRadians()
    val λ1 = lon.toRadians()

    val sinφ2 = (sin(φ1) * cos(δ) + cos(φ1) * sin(δ) * cos(θ)).coerceIn(-1.0, 1.0) // may round to over 1 at pole
    val y = sin(θ) * sin(δ) * cos(φ1)
    val x = cos(δ) - sin(φ1) * sinφ2
    val λ2 = λ1 + atan2(y, x)

    return LatLon(asin(sinφ2).toDegrees(), λ2.toDegrees())
}

/**
 * The point where two paths cross, or null if they are the same great circle, or if the intersection
 * is ambiguous (one path leads away from the nearer intersection, and the other towards it).
 */
public fun intersection(path1: GreatCirclePath, path2: GreatCirclePath): LatLon? {
    // see www.edwilliams.org/avform.htm#Intersection
    val φ1 = path1.start.lat.toRadians()
    val λ1 = path1.start.lon.toRadians()
    val φ2 = path2.start.lat.toRadians()
    val λ2 = path2.start.lon.toRadians()
    val θ13 = path1.initialBearing().toRadians()
    val θ23 = path2.initialBearing().toRadians()
    val Δφ = φ2 - φ1
    val Δλ = λ2 - λ1

    // angular distance p1-p2
    val haversine = sin(Δφ / 2) * sin(Δφ / 2) + cos(φ1) * cos(φ2) * sin(Δλ / 2) * sin(Δλ / 2)
    val δ12 = 2 * asin(sqrt(min(haversine, 1.0)))
    if (abs(δ12) < EPSILON) return path1.start // coincident points

    // initial/final bearings between points (constrained to protect against rounding errors)
    val cosθa = (sin(φ2) - sin(φ1) * cos(δ12)) / (sin(δ12) * cos(φ1))
    val cosθb = (sin(φ1) - sin(φ2) * cos(δ12)) / (sin(δ12) * cos(φ2))
    val θa = acos(cosθa.coerceIn(-1.0, 1.0))
    val θb = acos(cosθb.coerceIn(-1.0, 1.0))

    val θ12 = if (sin(Δλ) > 0) θa else 2 * PI - θa
    val θ21 = if (sin(Δλ) > 0) 2 * PI - θb else θb

    val α1 = θ13 - θ12 // angle 2-1-3
    val α2 = θ21 - θ23 // angle 1-2-3

    if (sin(α1) == 0.0 && sin(α2) == 0.0) return null // infinite intersections
    if (sin(α1) * sin(α2) < 0) return null // ambiguous intersection (antipodal/360°)

    val cosα3 = -cos(α1) * cos(α2) + sin(α1) * sin(α2) * cos(δ12)
    val δ13 = atan2(sin(δ12) * sin(α1) * sin(α2), cos(α2) + cos(α1) * cosα3)
    val φ3 = asin((sin(φ1) * cos(δ13) + cos(φ1) * sin(δ13) * cos(θ13)).coerceIn(-1.0, 1.0))
    val Δλ13 = atan2(sin(θ13) * sin(δ13) * cos(φ1), cos(δ13) - sin(φ1) * sin(φ3))

    return LatLon(φ3.toDegrees(), (λ1 + Δλ13).toDegrees())
}

/**
 * Distance from this point to the great circle defined by [path], in the units of [radius]: negative
 * if to the left of the path, positive if to the right.
 */
@JvmOverloads
public fun LatLon.crossTrackDistanceTo(path: GreatCirclePath, radius: Double = EARTH_RADIUS_METRES): Double {
    requireFinite(radius, "radius")
    return angularCrossTrackDistanceTo(path) * radius
}

private fun LatLon.angularCrossTrackDistanceTo(path: GreatCirclePath): Double {
    val θ13 = path.start.initialBearingTo(this)?.toRadians() ?: return 0.0 // this point is the start of the path
    val δ13 = path.start.angularDistanceTo(this)
    val θ12 = path.initialBearing().toRadians()
    return asin(sin(δ13) * sin(θ13 - θ12))
}

/**
 * How far along [path] is the closest point on it to this point, in the units of [radius]: negative
 * if behind the start of the path.
 *
 * That is, if a perpendicular is drawn from this point to the path, the distance from the start of
 * the path to where the perpendicular crosses it.
 */
@JvmOverloads
public fun LatLon.alongTrackDistanceTo(path: GreatCirclePath, radius: Double = EARTH_RADIUS_METRES): Double {
    requireFinite(radius, "radius")
    val θ13 = path.start.initialBearingTo(this)?.toRadians() ?: return 0.0 // this point is the start of the path
    val δ13 = path.start.angularDistanceTo(this)
    val θ12 = path.initialBearing().toRadians()

    val δxt = angularCrossTrackDistanceTo(path)
    val δat = acos((cos(δ13) / abs(cos(δxt))).coerceIn(-1.0, 1.0))
    return δat * sign(cos(θ12 - θ13)) * radius
}

/**
 * The highest latitude reached by the great circle leaving this point on the given [bearing], by
 * Clairaut’s formula. It is always positive; the southern extreme is its negative.
 */
public fun LatLon.maxLatitude(bearing: Double): Double {
    requireFinite(bearing, "bearing")
    val θ = bearing.toRadians()
    val φ = lat.toRadians()
    return acos(abs(sin(θ) * cos(φ))).toDegrees()
}

/** The two longitudes at which a great circle crosses a parallel of latitude. */
public data class ParallelCrossings(val lon1: Double, val lon2: Double)

/**
 * The longitudes at which the great circle through both ends of [path] crosses the given [latitude],
 * or null if it does not reach that latitude, or if the ends are coincident.
 */
public fun crossingParallels(path: GreatCirclePath.Segment, latitude: Double): ParallelCrossings? {
    requireFinite(latitude, "latitude")
    if (path.start.coincidesWith(path.end)) return null

    val φ = latitude.toRadians()
    val φ1 = path.start.lat.toRadians()
    val λ1 = path.start.lon.toRadians()
    val φ2 = path.end.lat.toRadians()
    val Δλ = path.end.lon.toRadians() - λ1

    val x = sin(φ1) * cos(φ2) * cos(φ) * sin(Δλ)
    val y = sin(φ1) * cos(φ2) * cos(φ) * cos(Δλ) - cos(φ1) * sin(φ2) * cos(φ)
    val z = cos(φ1) * cos(φ2) * sin(φ) * sin(Δλ)
    if (z * z > x * x + y * y) return null // great circle doesn't reach latitude

    val λm = atan2(-y, x) // longitude at max latitude
    val Δλi = acos((z / sqrt(x * x + y * y)).coerceIn(-1.0, 1.0)) // Δλ from λm to intersection points
    return ParallelCrossings(
        Dms.wrap180((λ1 + λm - Δλi).toDegrees()),
        Dms.wrap180((λ1 + λm + Δλi).toDegrees()),
    )
}

private fun GreatCirclePath.initialBearing(): Double = when (this) {
    is GreatCirclePath.Heading -> bearing

    is GreatCirclePath.Segment ->
        requireNotNull(start.initialBearingTo(end)) { "path start and end are coincident ‘$start’" }
}
