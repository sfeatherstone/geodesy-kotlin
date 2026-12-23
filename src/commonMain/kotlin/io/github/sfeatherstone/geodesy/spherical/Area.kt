@file:JvmName("Spherical")
@file:JvmMultifileClass

package io.github.sfeatherstone.geodesy.spherical

import io.github.sfeatherstone.geodesy.EARTH_RADIUS_METRES
import io.github.sfeatherstone.geodesy.LatLon
import io.github.sfeatherstone.geodesy.internal.requireFinite
import io.github.sfeatherstone.geodesy.internal.toRadians
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.tan

/**
 * The area of a spherical [polygon] whose sides are great circle arcs, in the squared units of [radius].
 *
 * Vertices may be in either direction, and the first may or may not be repeated at the end.
 *
 * Known limitation: the result is wrong if an edge passes exactly over a pole, such as from (85°, 90°)
 * to (85°, -90°).
 */
@JvmOverloads
public fun areaOf(polygon: List<LatLon>, radius: Double = EARTH_RADIUS_METRES): Double {
    requireFinite(radius, "radius")
    require(polygon.isNotEmpty()) { "polygon has no vertices" }

    // uses method due to Karney: osgeo-org.1560.x6.nabble.com/Area-of-a-spherical-polygon-td3841625.html;
    // for each edge of the polygon, tan(E/2) = tan(Δλ/2)·(tan(φ₁/2)+tan(φ₂/2)) / (1+tan(φ₁/2)·tan(φ₂/2))
    // where E is the spherical excess of the trapezium obtained by extending the edge to the equator
    val closed = if (polygon.first().coincidesWith(polygon.last())) polygon else polygon + polygon.first()

    val excess = closed.zipWithNext { a, b ->
        val φ1 = a.lat.toRadians()
        val φ2 = b.lat.toRadians()
        val Δλ = (b.lon - a.lon).toRadians()
        2 * atan2(tan(Δλ / 2) * (tan(φ1 / 2) + tan(φ2 / 2)), 1 + tan(φ1 / 2) * tan(φ2 / 2))
    }.sum()

    val s = if (enclosesPole(closed)) abs(excess) - 2 * PI else excess
    return abs(s * radius * radius)
}

/**
 * Whether a closed polygon encloses a pole: the sum of course deltas around a pole is 0° rather than the
 * normal ±360°. See blog.element84.com/determining-if-a-spherical-polygon-contains-a-pole.html.
 */
private fun enclosesPole(closed: List<LatLon>): Boolean {
    fun turn(from: Double, to: Double) = (to - from + 540) % 360 - 180

    // repeated vertices have no bearing between them, and don't change course
    val edges = closed.zipWithNext().mapNotNull { (a, b) ->
        val initial = a.initialBearingTo(b)
        val final = a.finalBearingTo(b)
        if (initial != null && final != null) initial to final else null
    }
    if (edges.isEmpty()) return false

    val turns = edges.indices.sumOf { i ->
        val (initial, final) = edges[i]
        val (nextInitial, _) = edges[(i + 1) % edges.size]
        turn(initial, final) + turn(final, nextInitial)
    }
    return abs(turns) < 90 // 0°-ish
}
