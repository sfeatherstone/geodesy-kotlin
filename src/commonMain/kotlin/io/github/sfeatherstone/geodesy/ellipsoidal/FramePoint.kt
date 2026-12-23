package io.github.sfeatherstone.geodesy.ellipsoidal

import io.github.sfeatherstone.geodesy.Dms
import io.github.sfeatherstone.geodesy.DmsFormat
import io.github.sfeatherstone.geodesy.LatLon
import io.github.sfeatherstone.geodesy.Vector3d
import io.github.sfeatherstone.geodesy.internal.parsing
import io.github.sfeatherstone.geodesy.internal.requireFinite
import io.github.sfeatherstone.geodesy.internal.toFixed
import io.github.sfeatherstone.geodesy.internal.toTrimmed
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

/**
 * A latitude/longitude point on an ellipsoidal model earth, in a modern [ReferenceFrame] as observed at a
 * given [epoch].
 *
 * ```
 * val itrf = FramePoint(51.47788, -0.00147, frame = ReferenceFrame.ITRF2000)
 * itrf.toFrame(ReferenceFrame.ETRF2000) // 51.47787826° N, 000.00147125° W
 * ```
 *
 * This is scratching the surface of the complexities involved in high precision geodesy, but may be of
 * interest and/or value to those with less demanding requirements.
 *
 * @param lat Geodetic latitude in degrees north of the equator.
 * @param lon Longitude in degrees east of the international reference meridian.
 * @param height Height above the ellipsoid in metres.
 * @param frame Reference frame that the point is defined in.
 * @param epoch Date of observation, as a decimal year. This defaults to the frame’s reference epoch, but the
 *   accuracy of ITRF realisations is meaningless without knowing the observation epoch.
 */
public class FramePoint @JvmOverloads constructor(
    lat: Double,
    lon: Double,
    override val height: Double = 0.0,
    public val frame: ReferenceFrame = ReferenceFrame.ITRF2014,
    public val epoch: Double = frame.epoch,
) : EllipsoidalPoint {
    override val lat: Double
    override val lon: Double
    override val ellipsoid: Ellipsoid get() = frame.ellipsoid

    init {
        requireFinite(lat, "latitude")
        requireFinite(lon, "longitude")
        requireFinite(height, "height")
        requireFinite(epoch, "epoch")
        this.lat = Dms.wrap90(lat)
        this.lon = Dms.wrap180(lon)
    }

    /** Converts this point to another reference [frame], at the same epoch: see [FrameCartesian.toFrame]. */
    public fun toFrame(frame: ReferenceFrame): FramePoint = toCartesian().toFrame(frame).toFramePoint()

    /** Converts to geocentric (ECEF) cartesian coordinates, in the same reference frame. */
    public fun toCartesian(): FrameCartesian {
        val (x, y, z) = toGeocentric()
        return FrameCartesian(x, y, z, frame, epoch)
    }

    /**
     * As [format], followed by the reference frame, and the epoch if this is other than the frame’s:
     * `51.4779° N, 000.0015° W (ITRF2000@2012.0)`.
     */
    @JvmOverloads
    public fun formatWithFrame(
        format: DmsFormat = DmsFormat.DEGREES,
        decimals: Int = format.defaultDecimals,
        heightDecimals: Int? = null,
        separator: String = Dms.DEFAULT_SEPARATOR,
    ): String = "${format(format, decimals, heightDecimals, separator)} (${frameLabel(frame, epoch)})"

    override fun toString(): String = formatWithFrame()

    // compared as numbers, so that 0.0 equals -0.0
    override fun equals(other: Any?): Boolean = other is FramePoint &&
        lat == other.lat && lon == other.lon && height == other.height && frame == other.frame && epoch == other.epoch

    override fun hashCode(): Int = listOf(lat + 0.0, lon + 0.0, height + 0.0, frame, epoch).hashCode()

    public companion object {
        /**
         * Parses a comma-separated latitude and longitude, each in any form accepted by [Dms.parse].
         *
         * @throws IllegalArgumentException if [text] cannot be understood.
         */
        @JvmStatic
        @JvmOverloads
        public fun parse(
            text: String,
            height: Double = 0.0,
            frame: ReferenceFrame = ReferenceFrame.ITRF2014,
            epoch: Double = frame.epoch,
        ): FramePoint = parsing("point", text) { parseOrNull(text, height, frame, epoch) }

        /** As [parse], but returns null if [text] cannot be understood. */
        @JvmStatic
        @JvmOverloads
        public fun parseOrNull(
            text: String,
            height: Double = 0.0,
            frame: ReferenceFrame = ReferenceFrame.ITRF2014,
            epoch: Double = frame.epoch,
        ): FramePoint? = LatLon.parseOrNull(text)?.let { (lat, lon) -> FramePoint(lat, lon, height, frame, epoch) }
    }
}

/**
 * Geocentric (ECEF) cartesian coordinates in a modern [ReferenceFrame], as observed at a given [epoch].
 *
 * @param x Metres from the centre of the earth towards 0°N, 0°E.
 * @param y Metres from the centre of the earth towards 0°N, 90°E.
 * @param z Metres from the centre of the earth towards 90°N.
 * @param frame Reference frame that the point is defined in.
 * @param epoch Date of observation, as a decimal year.
 */
public data class FrameCartesian @JvmOverloads constructor(
    val x: Double,
    val y: Double,
    val z: Double,
    val frame: ReferenceFrame = ReferenceFrame.ITRF2014,
    val epoch: Double = frame.epoch,
) {
    init {
        requireFinite(epoch, "epoch")
    }

    /** These coordinates as a plain vector. */
    public fun toVector(): Vector3d = Vector3d(x, y, z)

    /** Converts to (geodetic) latitude, longitude and height, in the same reference frame. */
    public fun toFramePoint(): FramePoint {
        val (lat, lon, height) = toVector().toGeodetic(frame.ellipsoid)
        return FramePoint(lat, lon, height, frame, epoch)
    }

    /**
     * Converts to another reference [frame], using 14-parameter Helmert transformations at the epoch of
     * this point. If there is no direct transformation, this goes via another frame.
     *
     * WGS84 frames are taken as equal to any ITRF frame, which they agree with to about a centimetre for
     * G1674 and G1762, or ten centimetres for G1150.
     */
    public fun toFrame(frame: ReferenceFrame): FrameCartesian {
        val steps = frameTransforms(this.frame, frame)
        val (x, y, z) = steps.fold(toVector()) { v, transform -> transform.apply(v, epoch) }
        return FrameCartesian(x, y, z, frame, epoch)
    }

    /**
     * Formats as `[4027894,307046,4919475](ITRF2000@2012.0)`; the epoch is only shown if it is other than
     * the frame’s.
     */
    @JvmOverloads
    public fun format(decimals: Int = 0): String =
        "[${x.toFixed(decimals)},${y.toFixed(decimals)},${z.toFixed(decimals)}](${frameLabel(frame, epoch)})"

    override fun toString(): String = format()
}

private fun frameLabel(frame: ReferenceFrame, epoch: Double) =
    frame.label + if (epoch != frame.epoch) "@" + epoch.toTrimmed(1, 20) else ""
