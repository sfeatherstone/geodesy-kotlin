package io.github.sfeatherstone.geodesy.ellipsoidal

/**
 * A modern terrestrial reference frame.
 *
 * These are dynamic: the coordinates of a place change with time, so a precise position also needs the
 * epoch at which it was observed. ITRF solutions do not directly use an ellipsoid; GRS80 is recommended
 * for converting them to geographical coordinates (itrf.ensg.ign.fr).
 *
 * @property label Conventional name.
 * @property epoch Reference epoch t₀, as a decimal year.
 * @property ellipsoid Ellipsoid used for geographical coordinates.
 */
public enum class ReferenceFrame(
    public val label: String,
    public val epoch: Double,
    public val ellipsoid: Ellipsoid,
) {
    ITRF2014("ITRF2014", 2010.0, Ellipsoid.GRS80),
    ITRF2008("ITRF2008", 2005.0, Ellipsoid.GRS80),
    ITRF2005("ITRF2005", 2000.0, Ellipsoid.GRS80),
    ITRF2000("ITRF2000", 1997.0, Ellipsoid.GRS80),
    ITRF93("ITRF93", 1988.0, Ellipsoid.GRS80),
    ITRF91("ITRF91", 1988.0, Ellipsoid.GRS80),
    WGS84_G1762("WGS84g1762", 2005.0, Ellipsoid.WGS84),
    WGS84_G1674("WGS84g1674", 2005.0, Ellipsoid.WGS84),
    WGS84_G1150("WGS84g1150", 2001.0, Ellipsoid.WGS84),

    /** ETRF2000(R08). */
    ETRF2000("ETRF2000", 2005.0, Ellipsoid.GRS80),

    /** NAD83(CORS96). */
    NAD83("NAD83", 1997.0, Ellipsoid.GRS80),
    GDA94("GDA94", 1994.0, Ellipsoid.GRS80),
    ;

    internal val isItrf: Boolean get() = label.startsWith("ITRF")
    internal val isWgs84: Boolean get() = label.startsWith("WGS84")
}
