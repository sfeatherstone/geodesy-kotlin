/*
 * Conversion between points on a sphere and n-vectors.
 *
 * An n-vector is a unit vector normal to the earth’s surface. Vectors make many calculations much
 * simpler, and work at the poles and across the anti-meridian. Based on Kenneth Gade’s ‘Non-singular
 * Horizontal Position Representation’, though these take x to 0°N,0°E, y to 0°N,90°E and z to 90°N.
 *
 * On a sphere, an n-vector is equivalent to a normalised (ECEF) cartesian coordinate.
 */
@file:JvmName("NvectorSpherical")
@file:JvmMultifileClass

package io.github.sfeatherstone.geodesy.nvector

import io.github.sfeatherstone.geodesy.LatLon
import io.github.sfeatherstone.geodesy.Vector3d
import io.github.sfeatherstone.geodesy.internal.requireFinite
import io.github.sfeatherstone.geodesy.internal.toDegrees
import io.github.sfeatherstone.geodesy.internal.toRadians
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmSynthetic
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@get:JvmSynthetic
internal val NORTH_POLE = Vector3d(0.0, 0.0, 1.0)

/** The n-vector at this point: a unit vector normal to the earth’s surface. */
public fun LatLon.toNvector(): Vector3d = nvector(lat, lon)

@JvmSynthetic
internal fun nvector(lat: Double, lon: Double): Vector3d {
    val φ = lat.toRadians()
    val λ = lon.toRadians()
    // right-handed vector: x -> 0°E,0°N; y -> 90°E,0°N, z -> 90°N
    return Vector3d(cos(φ) * cos(λ), cos(φ) * sin(λ), sin(φ)).unit()
}

/** The point at which this vector is normal to the surface of a sphere; it need not be of unit length. */
public fun Vector3d.toLatLon(): LatLon {
    val (lat, lon) = toDegreesLatLon()
    return LatLon(lat, lon)
}

@JvmSynthetic
internal fun Vector3d.toDegreesLatLon(): Pair<Double, Double> {
    // tanφ = z / √(x²+y²), tanλ = y / x
    val φ = atan2(z, sqrt(x * x + y * y))
    val λ = atan2(y, x)
    return φ.toDegrees() to λ.toDegrees()
}

/**
 * Vector normal to the great circle obtained by heading on [bearing] from this point.
 *
 * Its direction is such that the initial bearing vector b = c × n, where n is an n-vector representing
 * this point.
 */
public fun LatLon.greatCircle(bearing: Double): Vector3d {
    requireFinite(bearing, "bearing")
    val φ = lat.toRadians()
    val λ = lon.toRadians()
    val θ = bearing.toRadians()

    return Vector3d(
        sin(λ) * cos(θ) - sin(φ) * cos(λ) * sin(θ),
        -cos(λ) * cos(θ) - sin(φ) * sin(λ) * sin(θ),
        cos(φ) * sin(θ),
    )
}

/** As [LatLon.greatCircle], from the point represented by this n-vector. */
public fun Vector3d.greatCircle(bearing: Double): Vector3d {
    requireFinite(bearing, "bearing")
    val θ = bearing.toRadians()
    val e = NORTH_POLE cross this // easting
    val n = this cross e // northing
    return n * (sin(θ) / n.length) - e * (cos(θ) / e.length)
}
