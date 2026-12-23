/* Great circle calculations on a spherical earth, using n-vectors. */
@file:JvmName("NvectorSpherical")
@file:JvmMultifileClass

package io.github.sfeatherstone.geodesy.nvector

import io.github.sfeatherstone.geodesy.Dms
import io.github.sfeatherstone.geodesy.EARTH_RADIUS_METRES
import io.github.sfeatherstone.geodesy.GreatCirclePath
import io.github.sfeatherstone.geodesy.LatLon
import io.github.sfeatherstone.geodesy.Vector3d
import io.github.sfeatherstone.geodesy.internal.requireFinite
import io.github.sfeatherstone.geodesy.internal.toDegrees
import io.github.sfeatherstone.geodesy.internal.toRadians
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmSynthetic
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.sin

/** Distance along the surface from this point to [point], in the units of [radius]. */
@JvmOverloads
public fun LatLon.distanceTo(point: LatLon, radius: Double = EARTH_RADIUS_METRES): Double {
    requireFinite(radius, "radius")
    return toNvector().angleTo(point.toNvector()) * radius // tanδ = |n₁×n₂| / n₁⋅n₂
}

/** Bearing on leaving this point for [point], 0°..360°, or null if the points are coincident. */
public fun LatLon.initialBearingTo(point: LatLon): Double? {
    if (coincidesWith(point)) return null
    val p1 = toNvector()
    val c1 = p1 cross point.toNvector() // great circle through p1 & p2
    val c2 = p1 cross NORTH_POLE // great circle through p1 & north pole
    return Dms.wrap360(c1.angleTo(c2, p1).toDegrees()) // bearing is (signed) angle between c1 & c2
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
public fun LatLon.midpointTo(point: LatLon): LatLon = (toNvector() + point.toNvector()).toLatLon()

/** The point a given [fraction] of the way from this point (0.0) to [point] (1.0). */
public fun LatLon.intermediatePointTo(point: LatLon, fraction: Double): LatLon {
    requireFinite(fraction, "fraction")
    val n1 = toNvector()
    val n2 = point.toNvector()
    val δ = n1.angleTo(n2) * fraction // interpolated angular distance
    val d = (n1 cross n2).unit() cross n1 // direction vector, perpendicular to n1 in plane of n2
    return (n1 * cos(δ) + d * sin(δ)).toLatLon()
}

/**
 * The point on the surface above the point a given [fraction] of the way along a straight line *through
 * the earth* from this point to [point].
 *
 * This is simpler than [intermediatePointTo], and nearly the same over short distances.
 */
public fun LatLon.intermediatePointOnChordTo(point: LatLon, fraction: Double): LatLon {
    requireFinite(fraction, "fraction")
    val n1 = toNvector()
    return (n1 + (point.toNvector() - n1) * fraction).toLatLon()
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
    val n1 = toNvector() // Gade's n_EA_E
    val δ = distance / radius // angular distance in radians
    return (n1 * cos(δ) + n1.direction(bearing) * sin(δ)).toLatLon() // Gade's n_EB_E
}

/** Unit vector tangential to the surface at this n-vector, in the direction of [bearing]. */
@JvmSynthetic
internal fun Vector3d.direction(bearing: Double): Vector3d {
    val θ = bearing.toRadians()
    val east = (NORTH_POLE cross this).unit() // Gade's k_e_E
    val north = this cross east // Gade's k_n_E
    return north * cos(θ) + east * sin(θ)
}

/** Vector normal to the great circle containing this path. */
private fun GreatCirclePath.greatCircle(): Vector3d = when (this) {
    is GreatCirclePath.Heading -> start.greatCircle(bearing)
    is GreatCirclePath.Segment -> start.toNvector() cross end.toNvector()
}

/**
 * The point where two paths cross, or null if they are the same great circle.
 *
 * Great circles cross at two antipodal points. If either path is defined by a bearing, the result is
 * the one that both paths lead towards; if they lead towards different ones, it is the further from the
 * mid-point of the starts. If both are defined by end points, it is the nearer to the mid-point of the ends;
 * see also [segmentIntersection].
 */
public fun intersection(path1: GreatCirclePath, path2: GreatCirclePath): LatLon? {
    if (path1 is GreatCirclePath.Segment && path2 is GreatCirclePath.Segment) {
        return intersectionByEndpoints(path1, path2, withinSegments = false)
    }

    if (path1.start.coincidesWith(path2.start)) return path1.start
    val p1 = path1.start.toNvector()
    val p2 = path2.start.toNvector()

    // vectors defining great circles through start & end points; p × c gives initial bearing vector
    val c1 = path1.greatCircle()
    val c2 = path2.greatCircle()

    // there are two (antipodal) candidate intersection points; we have to choose which to return
    val i1 = c1 cross c2
    val i2 = c2 cross c1
    if (i1.length == 0.0) return null

    // if c×p⋅i1 is +ve, the initial bearing is towards i1, otherwise towards antipodal i2
    val direction = sign((c1 cross p1) dot i1) + sign((c2 cross p2) dot i1)
    return when {
        direction > 0 -> i1

        direction < 0 -> i2

        // paths lead in opposite directions: intersection is at further-away point
        else -> if (((p1 + p2) dot i1) > 0) i2 else i1
    }.toLatLon()
}

/** The point where two segments cross, or null if they do not cross between their end points. */
public fun segmentIntersection(segment1: GreatCirclePath.Segment, segment2: GreatCirclePath.Segment): LatLon? =
    intersectionByEndpoints(segment1, segment2, withinSegments = true)

private fun intersectionByEndpoints(
    a: GreatCirclePath.Segment,
    b: GreatCirclePath.Segment,
    withinSegments: Boolean,
): LatLon? {
    // credit to observablehq.com/@fil/spherical-intersection for method
    if (a.start.coincidesWith(a.end) || b.start.coincidesWith(b.end)) return null
    if (a.start.coincidesWith(b.start) || a.start.coincidesWith(b.end)) return a.start
    if (a.end.coincidesWith(b.start) || a.end.coincidesWith(b.end)) return a.end

    val a1 = a.start.toNvector()
    val a2 = a.end.toNvector()
    val b1 = b.start.toNvector()
    val b2 = b.end.toNvector()
    val ca = a1 cross a2 // great circle through a₁, a₂
    val cb = b1 cross b2 // great circle through b₁, b₂
    val i1 = ca cross cb // intersection of a & b
    val i2 = cb cross ca // antipodal intersection
    if (i1.length == 0.0) return null

    if (!withinSegments) {
        val mid = a1 + a2 + b1 + b2
        return (if ((mid dot i1) > 0) i1 else i2).toLatLon()
    }

    // a×a₁ is vector from point a₁ tangential to sphere surface in direction of point a₂; a×a₁·i₁ gives direction from i
    val aStart = (ca cross a1) dot i1
    val aEnd = (ca cross a2) dot i1
    val bStart = (cb cross b1) dot i1
    val bEnd = (cb cross b2) dot i1

    return when {
        aStart >= 0 && aEnd <= 0 && bStart >= 0 && bEnd <= 0 -> i1.toLatLon()
        aStart <= 0 && aEnd >= 0 && bStart <= 0 && bEnd >= 0 -> i2.toLatLon()
        else -> null
    }
}

/**
 * Distance from this point to the great circle defined by [path], in the units of [radius]: negative
 * if to the left of the path, positive if to the right.
 */
@JvmOverloads
public fun LatLon.crossTrackDistanceTo(path: GreatCirclePath, radius: Double = EARTH_RADIUS_METRES): Double {
    requireFinite(radius, "radius")
    if (coincidesWith(path.start)) return 0.0
    return (path.greatCircle().angleTo(toNvector()) - PI / 2) * radius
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
    val c = path.greatCircle()
    val along = (c cross toNvector()) cross c // along-track point c × p × c
    return path.start.toNvector().angleTo(along, c) * radius
}

/**
 * The closest point to this point on [segment].
 *
 * If this point is [within the extent][isWithinExtentOf] of the segment, that is on the segment between its
 * ends; otherwise, it is the closer end.
 */
public fun LatLon.nearestPointOn(segment: GreatCirclePath.Segment): LatLon {
    val (start, end) = segment
    if (isWithinExtentOf(segment) && !start.coincidesWith(end)) {
        val c1 = segment.greatCircle()
        val c2 = toNvector() cross c1 // great circle through this point normal to c1
        return (c1 cross c2).toLatLon()
    }
    return if (distanceTo(start) < distanceTo(end)) start else end
}

/**
 * Whether this point is alongside [segment], between the great circles perpendicular to it at each end
 * (and in the same hemisphere).
 */
public fun LatLon.isWithinExtentOf(segment: GreatCirclePath.Segment): Boolean {
    val (start, end) = segment
    if (start.coincidesWith(end)) return coincidesWith(start) // null segment

    val n0 = toNvector()
    val n1 = start.toNvector()
    val n2 = end.toNvector()

    // dot products tell us if p0 is on p2 side of p1, and on p1 side of p2
    val extent1 = (n0 - n1) dot (n2 - n1)
    val extent2 = (n0 - n2) dot (n1 - n2)
    val isSameHemisphere = (n0 dot n1) >= 0 && (n0 dot n2) >= 0

    return extent1 >= 0 && extent2 >= 0 && isSameHemisphere
}
