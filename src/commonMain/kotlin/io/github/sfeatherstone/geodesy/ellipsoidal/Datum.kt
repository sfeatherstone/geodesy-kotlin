package io.github.sfeatherstone.geodesy.ellipsoidal

import io.github.sfeatherstone.geodesy.Vector3d
import io.github.sfeatherstone.geodesy.internal.toRadians
import kotlin.jvm.JvmField
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic
import kotlin.jvm.JvmSynthetic

/**
 * A (historical) geodetic datum: an ellipsoid, and how it is placed relative to WGS84.
 *
 * For modern high-precision frames, which vary with time, see [ReferenceFrame].
 *
 * @param name Name, for reference.
 * @param ellipsoid Reference ellipsoid.
 * @param fromWgs84 Transformation from WGS84 to this datum.
 */
public data class Datum(val name: String, val ellipsoid: Ellipsoid, val fromWgs84: HelmertTransform) {
    override fun toString(): String = name

    /*
     * Sources:
     * - ED50:       www.gov.uk/guidance/oil-and-gas-petroleum-operations-notices#pon-4; epsg.io/1311
     * - ETRS89:     coincident with WGS84 at epoch 1989.0 at the one metre level; epsg.io/1149
     * - Irl1975:    www.osi.ie/wp-content/uploads/2015/05/transformations_booklet.pdf; epsg.io/1954
     * - NAD27:      en.wikipedia.org/wiki/Helmert_transformation
     * - NAD83:      www.uvm.edu/giv/resources/WGS84_NAD83.pdf
     *               [strictly, WGS84(G1150) -> NAD83(CORS96) @ epoch 1997.0]
     * - NTF:        geodesie.ign.fr/contenu/fichiers/Changement_systeme_geodesique.pdf
     * - OSGB36:     docs.os.uk/more-than-maps/a-guide-to-coordinate-systems-in-great-britain;
     *               epsg.io/1314
     * - Potsdam:    kartoweb.itc.nl/geometrics/Coordinate%20transformations/coordtrans.html
     * - TokyoJapan: www.geocachingtoolbox.com?page=datumEllipsoidDetails
     * - WGS72:      www.icao.int/safety/pbn/documentation/eurocontrol/eurocontrol wgs 84 implementation manual.pdf
     */
    public companion object {
        /** European Datum 1950. */
        @JvmField
        public val ED50: Datum =
            Datum("ED50", Ellipsoid.INTL_1924, HelmertTransform(89.5, 93.8, 123.1, -1.2, 0.0, 0.0, 0.156))

        /** European Terrestrial Reference System 1989; equal to WGS84 here, which is right to about 1 metre. */
        @JvmField
        public val ETRS89: Datum = Datum("ETRS89", Ellipsoid.GRS80, HelmertTransform(0.0, 0.0, 0.0))

        /** Ireland 1975. */
        @JvmField
        public val IRL_1975: Datum = Datum(
            "Irl1975",
            Ellipsoid.AIRY_MODIFIED,
            HelmertTransform(-482.530, 130.596, -564.557, -8.150, 1.042, 0.214, 0.631),
        )

        /** North American Datum 1927. */
        @JvmField
        public val NAD27: Datum = Datum("NAD27", Ellipsoid.CLARKE_1866, HelmertTransform(8.0, -160.0, -176.0))

        /** North American Datum 1983. */
        @JvmField
        public val NAD83: Datum = Datum(
            "NAD83",
            Ellipsoid.GRS80,
            HelmertTransform(0.9956, -1.9103, -0.5215, -0.00062, 0.025915, 0.009426, 0.011599),
        )

        /** Nouvelle Triangulation Française. */
        @JvmField
        public val NTF: Datum = Datum("NTF", Ellipsoid.CLARKE_1880_IGN, HelmertTransform(168.0, 60.0, -320.0))

        /** Ordnance Survey Great Britain 1936. */
        @JvmField
        public val OSGB36: Datum = Datum(
            "OSGB36",
            Ellipsoid.AIRY_1830,
            HelmertTransform(-446.448, 125.157, -542.060, 20.4894, -0.1502, -0.2470, -0.8421),
        )

        /** Potsdam (Rauenberg) datum. */
        @JvmField
        public val POTSDAM: Datum =
            Datum("Potsdam", Ellipsoid.BESSEL_1841, HelmertTransform(-582.0, -105.0, -414.0, -8.3, 1.04, 0.35, -3.08))

        @JvmField
        public val TOKYO_JAPAN: Datum =
            Datum("TokyoJapan", Ellipsoid.BESSEL_1841, HelmertTransform(148.0, -507.0, -685.0))

        /** World Geodetic System 1972. */
        @JvmField
        public val WGS72: Datum = Datum("WGS72", Ellipsoid.WGS72, HelmertTransform(0.0, 0.0, -4.5, -0.22, rz = 0.554))

        /** World Geodetic System 1984, as used by GPS. */
        @JvmField
        public val WGS84: Datum = Datum("WGS84", Ellipsoid.WGS84, HelmertTransform(0.0, 0.0, 0.0))

        /** All of the datums defined here. */
        @JvmStatic
        public val entries: List<Datum> =
            listOf(ED50, ETRS89, IRL_1975, NAD27, NAD83, NTF, OSGB36, POTSDAM, TOKYO_JAPAN, WGS72, WGS84)
    }
}

/**
 * Seven parameters for a Helmert transformation between cartesian coordinates.
 *
 * @param tx Shift along x axis in metres.
 * @param ty Shift along y axis in metres.
 * @param tz Shift along z axis in metres.
 * @param s Scale change in parts per million.
 * @param rx Rotation about x axis in arcseconds.
 * @param ry Rotation about y axis in arcseconds.
 * @param rz Rotation about z axis in arcseconds.
 */
public data class HelmertTransform @JvmOverloads constructor(
    val tx: Double,
    val ty: Double,
    val tz: Double,
    val s: Double = 0.0,
    val rx: Double = 0.0,
    val ry: Double = 0.0,
    val rz: Double = 0.0,
) {
    /** The reverse transformation. This is an approximation, giving errors of a few millimetres. */
    internal operator fun unaryMinus() = HelmertTransform(-tx, -ty, -tz, -s, -rx, -ry, -rz)

    internal fun apply(v: Vector3d): Vector3d = helmert(
        v,
        shift = Vector3d(tx, ty, tz),
        scale = s / 1e6 + 1, // normalise parts-per-million to (s+1)
        rotation = Vector3d((rx / 3600).toRadians(), (ry / 3600).toRadians(), (rz / 3600).toRadians()),
    )
}

/** Applies a Helmert transformation, with shift in metres and (small) rotations in radians. */
@JvmSynthetic
internal fun helmert(v: Vector3d, shift: Vector3d, scale: Double, rotation: Vector3d) = Vector3d(
    shift.x + v.x * scale - v.y * rotation.z + v.z * rotation.y,
    shift.y + v.x * rotation.z + v.y * scale - v.z * rotation.x,
    shift.z - v.x * rotation.y + v.y * rotation.x + v.z * scale,
)
