package io.github.sfeatherstone.geodesy

import io.github.sfeatherstone.geodesy.internal.toFixed
import io.github.sfeatherstone.geodesy.internal.toRadians
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmSynthetic
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A 3-d vector.
 *
 * In a geodesy context these may represent earth-centred earth-fixed positions, or (as unit vectors)
 * *n-vectors*, normal to the earth’s surface: x points to 0°N,0°E, y to 0°N,90°E and z to 90°N.
 */
public data class Vector3d(val x: Double, val y: Double, val z: Double) {
    init {
        require(!x.isNaN() && !y.isNaN() && !z.isNaN()) { "invalid vector [$x,$y,$z]" }
    }

    /** Magnitude (norm) of this vector. */
    public val length: Double get() = sqrt(x * x + y * y + z * z)

    public operator fun plus(other: Vector3d): Vector3d = Vector3d(x + other.x, y + other.y, z + other.z)

    public operator fun minus(other: Vector3d): Vector3d = Vector3d(x - other.x, y - other.y, z - other.z)

    public operator fun times(scalar: Double): Vector3d = Vector3d(x * scalar, y * scalar, z * scalar)

    public operator fun div(scalar: Double): Vector3d = Vector3d(x / scalar, y / scalar, z / scalar)

    public operator fun unaryMinus(): Vector3d = Vector3d(-x, -y, -z)

    /** Dot (scalar) product. */
    public infix fun dot(other: Vector3d): Double = x * other.x + y * other.y + z * other.z

    /** Cross (vector) product. */
    public infix fun cross(other: Vector3d): Vector3d =
        Vector3d(y * other.z - z * other.y, z * other.x - x * other.z, x * other.y - y * other.x)

    /** This vector normalised to length 1; a zero vector is returned unchanged. */
    public fun unit(): Vector3d {
        val norm = length
        return if (norm == 1.0 || norm == 0.0) this else Vector3d(x / norm, y / norm, z / norm)
    }

    /**
     * Angle between this vector and [other], in radians: 0..π, or if [planeNormal] is given -π..+π,
     * being positive if this → other is clockwise looking along the normal.
     */
    @JvmOverloads
    public fun angleTo(other: Vector3d, planeNormal: Vector3d? = null): Double {
        // q.v. stackoverflow.com/questions/14066933#answer-16544330, but n·p₁×p₂ is numerically
        // ill-conditioned, so just calculate sign to apply to |p₁×p₂|
        val cross = this cross other
        val sign = if (planeNormal == null || (cross dot planeNormal) >= 0) 1 else -1
        return atan2(cross.length * sign, this dot other)
    }

    /**
     * Rotates the direction of this vector by [degrees] around [axis].
     *
     * The result is a unit vector: the length of this vector is not preserved.
     */
    public fun rotateAround(axis: Vector3d, degrees: Double): Vector3d {
        val θ = degrees.toRadians()

        // en.wikipedia.org/wiki/Rotation_matrix#Rotation_matrix_from_axis_and_angle
        val p = unit()
        val (x, y, z) = axis.unit()
        val s = sin(θ)
        val c = cos(θ)
        val t = 1 - c

        return Vector3d(
            (t * x * x + c) * p.x + (t * x * y - s * z) * p.y + (t * x * z + s * y) * p.z,
            (t * x * y + s * z) * p.x + (t * y * y + c) * p.y + (t * y * z - s * x) * p.z,
            (t * x * z - s * y) * p.x + (t * y * z + s * x) * p.y + (t * z * z + c) * p.z,
        )
    }

    /** Formats as `[x,y,z]` with the given number of decimals. */
    @JvmOverloads
    public fun format(decimals: Int = 3): String =
        "[${x.toFixed(decimals)},${y.toFixed(decimals)},${z.toFixed(decimals)}]"
}

/** Scales [vector] by this. */
@JvmSynthetic // Java has Vector3d.times
public operator fun Double.times(vector: Vector3d): Vector3d = vector * this
