/*
 * Rhumb line (loxodromic) calculations on a spherical earth: paths of constant bearing, which are
 * straight lines on a Mercator projection. See www.edwilliams.org/avform.htm#Rhumb.
 */
@file:JvmName("Spherical")
@file:JvmMultifileClass

package io.github.sfeatherstone.geodesy.spherical

import io.github.sfeatherstone.geodesy.Dms
import io.github.sfeatherstone.geodesy.EARTH_RADIUS_METRES
import io.github.sfeatherstone.geodesy.LatLon
import io.github.sfeatherstone.geodesy.internal.requireFinite
import io.github.sfeatherstone.geodesy.internal.toDegrees
import io.github.sfeatherstone.geodesy.internal.toRadians
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** Distance from this point to [point] along a rhumb line, in the units of [radius]. */
@JvmOverloads
public fun LatLon.rhumbDistanceTo(point: LatLon, radius: Double = EARTH_RADIUS_METRES): Double {
    requireFinite(radius, "radius")
    val φ1 = lat.toRadians()
    val φ2 = point.lat.toRadians()
    val Δφ = φ2 - φ1
    val Δλ = shorterWay(abs(point.lon - lon).toRadians())

    // on Mercator projection, longitude distances shrink by latitude; q is the 'stretch factor'
    val q = stretch(φ1, φ2)

    // distance is pythagoras on 'stretched' Mercator projection, √(Δφ² + q²·Δλ²)
    return sqrt(Δφ * Δφ + q * q * Δλ * Δλ) * radius
}

/** Bearing of the rhumb line from this point to [point], 0°..360°, or null if the points are coincident. */
public fun LatLon.rhumbBearingTo(point: LatLon): Double? {
    if (coincidesWith(point)) return null
    val Δλ = shorterWay((point.lon - lon).toRadians())
    val Δψ = projectedDifference(lat.toRadians(), point.lat.toRadians())
    return Dms.wrap360(atan2(Δλ, Δψ).toDegrees())
}

/** The point reached by travelling [distance] (in the units of [radius]) from this point on a constant [bearing]. */
@JvmOverloads
public fun LatLon.rhumbDestinationPoint(
    distance: Double,
    bearing: Double,
    radius: Double = EARTH_RADIUS_METRES,
): LatLon {
    requireFinite(distance, "distance")
    requireFinite(bearing, "bearing")
    requireFinite(radius, "radius")
    val φ1 = lat.toRadians()
    val λ1 = lon.toRadians()
    val θ = bearing.toRadians()
    val δ = distance / radius // angular distance in radians

    var φ2 = φ1 + δ * cos(θ)
    if (abs(φ2) > PI / 2) φ2 = if (φ2 > 0) PI - φ2 else -PI - φ2 // gone past the pole: normalise latitude

    val Δψ = projectedDifference(φ1, φ2)
    val q = if (abs(Δψ) > MIN_PROJECTED_DIFFERENCE) δ * cos(θ) / Δψ else cos(φ1)
    val λ2 = λ1 + δ * sin(θ) / q
    return LatLon(φ2.toDegrees(), λ2.toDegrees())
}

/** The point half way along the rhumb line from this point to [point]. */
public fun LatLon.rhumbMidpointTo(point: LatLon): LatLon {
    // see mathforum.org/kb/message.jspa?messageID=148837
    val φ1 = lat.toRadians()
    val φ2 = point.lat.toRadians()
    val λ2 = point.lon.toRadians()
    val λ1 = lon.toRadians().let { if (abs(λ2 - it) > PI) it + 2 * PI else it } // crossing anti-meridian

    val φ3 = (φ1 + φ2) / 2
    val f1 = tan(PI / 4 + φ1 / 2)
    val f2 = tan(PI / 4 + φ2 / 2)
    val f3 = tan(PI / 4 + φ3 / 2)
    val λ3 = ((λ2 - λ1) * ln(f3) + λ1 * ln(f2) - λ2 * ln(f1)) / ln(f2 / f1)

    val onParallel = !λ3.isFinite() // both points on the same parallel of latitude
    return LatLon(φ3.toDegrees(), (if (onParallel) (λ1 + λ2) / 2 else λ3).toDegrees())
}

/** Below this the points are effectively on the same parallel, and Δφ/Δψ is ill-conditioned. */
private const val MIN_PROJECTED_DIFFERENCE = 10e-12

/** Difference in latitude on a Mercator projection. */
private fun projectedDifference(φ1: Double, φ2: Double) = ln(tan(φ2 / 2 + PI / 4) / tan(φ1 / 2 + PI / 4))

private fun stretch(φ1: Double, φ2: Double): Double {
    val Δψ = projectedDifference(φ1, φ2)
    return if (abs(Δψ) > MIN_PROJECTED_DIFFERENCE) (φ2 - φ1) / Δψ else cos(φ1)
}

/** If the longitude difference is over 180°, takes the shorter rhumb line across the anti-meridian. */
private fun shorterWay(Δλ: Double) = when {
    abs(Δλ) <= PI -> Δλ
    Δλ > 0 -> -(2 * PI - Δλ)
    else -> 2 * PI + Δλ
}
