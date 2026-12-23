@file:JvmName("Geodesy")
@file:JvmMultifileClass

package io.github.sfeatherstone.geodesy

import io.github.sfeatherstone.geodesy.internal.requireFinite
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

/** A great circle path across the surface of a sphere, defined by a bearing or by an end point. */
public sealed interface GreatCirclePath {
    public val start: LatLon

    /** Path leaving [start] on an initial [bearing], in degrees clockwise from north. */
    public data class Heading(override val start: LatLon, val bearing: Double) : GreatCirclePath {
        init {
            requireFinite(bearing, "bearing")
        }
    }

    /** Path from [start] to [end]. */
    public data class Segment(override val start: LatLon, val end: LatLon) : GreatCirclePath
}

/** The great circle path leaving this point on an initial [bearing], in degrees clockwise from north. */
public infix fun LatLon.heading(bearing: Double): GreatCirclePath.Heading = GreatCirclePath.Heading(this, bearing)

/** The great circle path from this point to [end]. */
public infix fun LatLon.towards(end: LatLon): GreatCirclePath.Segment = GreatCirclePath.Segment(this, end)
