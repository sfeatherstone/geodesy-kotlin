package io.github.sfeatherstone.geodesy.ellipsoidal

import kotlin.jvm.JvmField
import kotlin.jvm.JvmStatic

/**
 * An ellipsoid approximating the shape of the earth.
 *
 * @param name Name, for reference.
 * @param a Semi-major axis (equatorial radius) in metres.
 * @param b Semi-minor axis (polar radius) in metres.
 * @param f Flattening: (a−b)/a.
 */
public data class Ellipsoid(val name: String, val a: Double, val b: Double, val f: Double) {
    /** Square of the first eccentricity: (a²−b²)/a². */
    internal val eSq: Double get() = 2 * f - f * f

    override fun toString(): String = name

    public companion object {
        @JvmField
        public val WGS84: Ellipsoid = Ellipsoid("WGS84", 6378137.0, 6356752.314245, 1 / 298.257223563)

        @JvmField
        public val AIRY_1830: Ellipsoid = Ellipsoid("Airy1830", 6377563.396, 6356256.909, 1 / 299.3249646)

        @JvmField
        public val AIRY_MODIFIED: Ellipsoid = Ellipsoid("AiryModified", 6377340.189, 6356034.448, 1 / 299.3249646)

        @JvmField
        public val BESSEL_1841: Ellipsoid = Ellipsoid("Bessel1841", 6377397.155, 6356078.962822, 1 / 299.15281285)

        @JvmField
        public val CLARKE_1866: Ellipsoid = Ellipsoid("Clarke1866", 6378206.4, 6356583.8, 1 / 294.978698214)

        @JvmField
        public val CLARKE_1880_IGN: Ellipsoid = Ellipsoid("Clarke1880IGN", 6378249.2, 6356515.0, 1 / 293.466021294)

        @JvmField
        public val GRS80: Ellipsoid = Ellipsoid("GRS80", 6378137.0, 6356752.314140, 1 / 298.257222101)

        /** Also known as Hayford. */
        @JvmField
        public val INTL_1924: Ellipsoid = Ellipsoid("Intl1924", 6378388.0, 6356911.946128, 1 / 297.0)

        @JvmField
        public val WGS72: Ellipsoid = Ellipsoid("WGS72", 6378135.0, 6356750.52, 1 / 298.26)

        /** All of the ellipsoids defined here. */
        @JvmStatic
        public val entries: List<Ellipsoid> = listOf(
            WGS84, AIRY_1830, AIRY_MODIFIED, BESSEL_1841, CLARKE_1866, CLARKE_1880_IGN, GRS80, INTL_1924, WGS72,
        )
    }
}
