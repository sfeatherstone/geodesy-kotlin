/* Locating points from known reference points. */
@file:JvmName("NvectorSpherical")
@file:JvmMultifileClass

package io.github.sfeatherstone.geodesy.nvector

import io.github.sfeatherstone.geodesy.EARTH_RADIUS_METRES
import io.github.sfeatherstone.geodesy.GreatCirclePath
import io.github.sfeatherstone.geodesy.LatLon
import io.github.sfeatherstone.geodesy.internal.requireFinite
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads

/** Locates a point from the bearings to it from two known points. */
public fun triangulate(sight1: GreatCirclePath.Heading, sight2: GreatCirclePath.Heading): LatLon {
    val n1 = sight1.start.toNvector()
    val n2 = sight2.start.toNvector()
    val c1 = n1 cross n1.direction(sight1.bearing) // great circle p1 + bearing1
    val c2 = n2 cross n2.direction(sight2.bearing) // great circle p2 + bearing2
    return (c1 cross c2).toLatLon()
}

/** A measured [distance] from a known [point]. */
public data class Range(val point: LatLon, val distance: Double) {
    init {
        requireFinite(distance, "distance")
    }
}

/**
 * Locates a point from its distances from three known points (in the units of [radius]), or null if the
 * known points are coincident or in line.
 *
 * The known points are assumed to be at the same height, and if the distances are not quite consistent,
 * the result is a best fit.
 */
@JvmOverloads
public fun trilaterate(
    range1: Range,
    range2: Range,
    range3: Range,
    radius: Double = EARTH_RADIUS_METRES,
): LatLon? {
    requireFinite(radius, "radius")

    // from en.wikipedia.org/wiki/Trilateration
    val n1 = range1.point.toNvector()
    val n2 = range2.point.toNvector()
    val n3 = range3.point.toNvector()
    val δ1 = range1.distance / radius
    val δ2 = range2.distance / radius
    val δ3 = range3.distance / radius

    // the following uses x,y coordinate system with origin at n1, x axis n1->n2
    val eX = (n2 - n1).unit() // unit vector in x direction n1->n2
    val i = eX dot (n3 - n1) // signed magnitude of x component of n1->n3
    val eY = (n3 - n1 - eX * i).unit() // unit vector in y direction
    val d = (n2 - n1).length // distance n1->n2
    val j = eY dot (n3 - n1) // signed magnitude of y component of n1->n3
    val x = (δ1 * δ1 - δ2 * δ2 + d * d) / (2 * d) // x component of n1 -> intersection
    val y = (δ1 * δ1 - δ3 * δ3 + i * i + j * j) / (2 * j) - x * i / j // y component of n1 -> intersection

    if (!x.isFinite() || !y.isFinite()) return null // coincident points?
    return (n1 + eX * x + eY * y).toLatLon()
}
