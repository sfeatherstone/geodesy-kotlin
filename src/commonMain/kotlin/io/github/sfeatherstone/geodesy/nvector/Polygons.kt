/* Spherical polygons, whose sides are great circle arcs. */
@file:JvmName("NvectorSpherical")
@file:JvmMultifileClass

package io.github.sfeatherstone.geodesy.nvector

import io.github.sfeatherstone.geodesy.EARTH_RADIUS_METRES
import io.github.sfeatherstone.geodesy.LatLon
import io.github.sfeatherstone.geodesy.Vector3d
import io.github.sfeatherstone.geodesy.internal.requireFinite
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.math.PI
import kotlin.math.abs

/**
 * Whether this point is inside [polygon]; false if it has fewer than three vertices.
 *
 * Vertices may be in either direction, and the first may or may not be repeated at the end.
 */
public fun LatLon.isEnclosedBy(polygon: List<LatLon>): Boolean {
    if (polygon.size < 3) return false

    // this method uses angle summation test; on a plane, angles for an enclosed point will sum to 360°,
    // angles for an exterior point will sum to 0°. On a sphere, enclosed point angles will sum to less
    // than 360° (due to spherical excess), exterior point angles will be small but non-zero.
    val p = toNvector()
    val toVertex = polygon.map { p - it.toNvector() }
    val sum = toVertex.indices.sumOf { v -> toVertex[v].angleTo(toVertex[(v + 1) % toVertex.size], p) }
    return abs(sum) > PI
}

/**
 * The area of a spherical [polygon], in the squared units of [radius].
 *
 * Uses Girard’s theorem: A = [Σθᵢ − (n−2)·π]·R². Vertices may be in either direction, and the first may or
 * may not be repeated at the end.
 */
@JvmOverloads
public fun areaOf(polygon: List<LatLon>, radius: Double = EARTH_RADIUS_METRES): Double {
    requireFinite(radius, "radius")
    require(polygon.isNotEmpty()) { "polygon has no vertices" }

    // great-circle vector for each side, ignoring repeated vertices
    val sides = polygon.indices.mapNotNull { v ->
        val a = polygon[v]
        val b = polygon[(v + 1) % polygon.size]
        if (a.coincidesWith(b)) null else a.toNvector() cross b.toNvector()
    }
    if (sides.size < 3) return 0.0

    // sum interior angles; depending on whether polygon is cw or ccw, angle between edges is π−α or π+α,
    // where α is angle between great-circle vectors; so sum α, then take n·π − |Σα| (cannot use Σ(π−|α|) as
    // concave polygons would fail); use vector to 1st point as plane normal for sign of α
    val n = sides.size
    val n1 = polygon.first().toNvector()
    val sumα = sides.indices.sumOf { v -> sides[v].angleTo(sides[(v + 1) % n], n1) }
    val sumθ = n * PI - abs(sumα)

    val excess = sumθ - (n - 2) * PI // spherical excess (in steradians)
    return excess * radius * radius
}

/**
 * The centre of a spherical [polygon].
 *
 * Based on a ‘non-obvious application of Stokes’ theorem’ giving C = Σ[a×b / |a×b| ⋅ θab/2] for each pair of
 * consecutive vertices a, b; see stackoverflow.com/questions/19897187#answer-38201499.
 */
public fun centreOf(polygon: List<LatLon>): LatLon {
    require(polygon.isNotEmpty()) { "polygon has no vertices" }
    val vertices = polygon.map(LatLon::toNvector)
    val sum = vertices.indices.map { v ->
        val a = vertices[v]
        val b = vertices[(v + 1) % vertices.size]
        (a cross b).unit() * (a.angleTo(b) / 2)
    }.reduce(Vector3d::plus)

    // the sum points to the centre or its antipode, depending on the direction of the vertices: choose the one nearer to
    // them as a whole, as any one vertex can be more than 90° from the centre
    val centre = if (sum dot vertices.reduce(Vector3d::plus) < 0) -sum else sum
    return centre.toLatLon()
}

/** The geographic mean of [points]. */
public fun meanOf(points: Collection<LatLon>): LatLon {
    require(points.isNotEmpty()) { "no points" }
    return points.map(LatLon::toNvector).reduce(Vector3d::plus).toLatLon()
}
