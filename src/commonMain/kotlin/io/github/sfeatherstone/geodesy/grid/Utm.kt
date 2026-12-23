@file:JvmName("Grid")
@file:JvmMultifileClass

package io.github.sfeatherstone.geodesy.grid

import io.github.sfeatherstone.geodesy.ellipsoidal.Datum
import io.github.sfeatherstone.geodesy.ellipsoidal.Ellipsoid
import io.github.sfeatherstone.geodesy.ellipsoidal.GeodeticPoint
import io.github.sfeatherstone.geodesy.internal.parsing
import io.github.sfeatherstone.geodesy.internal.roundTo
import io.github.sfeatherstone.geodesy.internal.toDecimalOrNull
import io.github.sfeatherstone.geodesy.internal.toDegrees
import io.github.sfeatherstone.geodesy.internal.toFixed
import io.github.sfeatherstone.geodesy.internal.toRadians
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic
import kotlin.math.abs
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.atanh
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh

private const val FALSE_EASTING = 500e3
private const val FALSE_NORTHING = 10_000e3

/** Scale on the central meridian. */
private const val K0 = 0.9996

/** Of a point at 84°N, where the zones of Svalbard are widened to reach 6° from the central meridian. */
private const val MAX_NORTHING = 9_331_738.0

/** Of a point at 80°S, on the edge of a zone. */
private const val MIN_SOUTHERN_NORTHING = 1_116_914.0

/** Half of the earth, north or south of the equator. */
public enum class Hemisphere {
    NORTH,
    SOUTH,
    ;

    /** `N` or `S`. */
    internal val letter: Char get() = name.first()
}

/**
 * Universal Transverse Mercator coordinates.
 *
 * ```
 * val utm = Utm.parse("31 N 448251 5411932")
 * utm.toGeodeticPoint()                    // 48.8582° N, 002.2945° E
 * GeodeticPoint(48.8582, 2.2945).toUtm()   // 31 N 448252 5411933
 * ```
 *
 * The method is that of Karney 2011 ‘Transverse Mercator with an accuracy of a few nanometers’, building on
 * Krüger 1912 ‘Konforme Abbildung des Erdellipsoids in der Ebene’.
 */
public class Utm private constructor(
    /** Longitudinal zone, 1..60. */
    public val zone: Int,
    public val hemisphere: Hemisphere,
    /** Metres from the false easting, 500 km west of the central meridian. */
    public val easting: Double,
    /** Metres from the equator, or from the false northing 10,000 km south of it for the southern hemisphere. */
    public val northing: Double,
    /** Datum that the coordinates are based on. */
    public val datum: Datum,
    checkRange: Boolean,
) {
    /**
     * @param zone Longitudinal zone, 1..60.
     * @param easting Metres from the false easting, 500 km west of the central meridian.
     * @param northing Metres from the equator, or from the false northing 10,000 km south of it for the
     *   southern hemisphere.
     * @param datum Datum that the coordinates are based on.
     * @throws IllegalArgumentException if any value is outside the range used by UTM.
     */
    @JvmOverloads
    public constructor(
        zone: Int,
        hemisphere: Hemisphere,
        easting: Double,
        northing: Double,
        datum: Datum = Datum.WGS84,
    ) : this(zone, hemisphere, easting, northing, datum, checkRange = true)

    init {
        require(zone in 1..60) { "invalid UTM zone ‘$zone’" }
        if (checkRange) { // (rough) range-check of E/N values
            require(easting in 0.0..1000e3) { "invalid UTM easting ‘$easting’" }
            val northings = when (hemisphere) {
                Hemisphere.NORTH -> 0.0..MAX_NORTHING
                Hemisphere.SOUTH -> MIN_SOUTHERN_NORTHING..FALSE_NORTHING
            }
            require(northing in northings) { "invalid UTM northing ‘$northing’" }
        }
    }

    private val projected: Projected by lazy { unproject() }

    /** Meridian convergence: the bearing of grid north, in degrees clockwise from true north. */
    public val convergence: Double get() = projected.convergence

    /** Scale of the grid at this point. */
    public val scale: Double get() = projected.scale

    /** Converts to latitude and longitude, at zero height in the same datum. */
    public fun toGeodeticPoint(): GeodeticPoint = projected.point

    /** Converts to an MGRS grid reference in the same datum, by truncating to the metre square. */
    public fun toMgrs(): Mgrs = Mgrs.of(this)

    /** Formats as zone, hemisphere, easting and northing: `31 N 448251 5411932`. */
    @JvmOverloads
    public fun format(decimals: Int = 0): String {
        val zone = zone.toString().padStart(2, '0')
        return "$zone ${hemisphere.letter} ${easting.toFixed(decimals)} ${northing.toFixed(decimals)}"
    }

    override fun toString(): String = format()

    override fun equals(other: Any?): Boolean = other is Utm && zone == other.zone && hemisphere == other.hemisphere &&
        easting == other.easting && northing == other.northing && datum == other.datum

    override fun hashCode(): Int = listOf(zone, hemisphere, easting + 0.0, northing + 0.0, datum).hashCode()

    private class Projected(val point: GeodeticPoint, val convergence: Double, val scale: Double)

    private fun unproject(): Projected {
        val x = easting - FALSE_EASTING // make x ± relative to central meridian
        // make y ± relative to equator
        val y = if (hemisphere == Hemisphere.SOUTH) northing - FALSE_NORTHING else northing

        // ---- from Karney 2011 Eq 15-22, 36:

        val series = Krüger(datum.ellipsoid)
        val a = datum.ellipsoid.a
        val (e, A, β) = Triple(series.e, series.A, series.β)

        val η = x / (K0 * A)
        val ξ = y / (K0 * A)

        val ξʹ = ξ - β.sum { j, βj -> βj * sin(2 * j * ξ) * cosh(2 * j * η) }
        val ηʹ = η - β.sum { j, βj -> βj * cos(2 * j * ξ) * sinh(2 * j * η) }

        val sinhηʹ = sinh(ηʹ)
        val cosξʹ = cos(ξʹ)
        val τʹ = sin(ξʹ) / sqrt(sinhηʹ * sinhηʹ + cosξʹ * cosξʹ)

        var τ = τʹ
        do {
            val σ = sinh(e * atanh(e * τ / sqrt(1 + τ * τ)))
            val τiʹ = τ * sqrt(1 + σ * σ) - σ * sqrt(1 + τ * τ)
            val δτ = (τʹ - τiʹ) / sqrt(1 + τiʹ * τiʹ) *
                (1 + (1 - e * e) * τ * τ) / ((1 - e * e) * sqrt(1 + τ * τ))
            τ += δτ
        } while (abs(δτ) > 1e-12) // using IEEE 754 δτ -> 0 after 2-3 iterations

        val φ = atan(τ)
        val λ = atan2(sinhηʹ, cosξʹ)

        // ---- convergence: Karney 2011 Eq 26, 27

        val p = 1 - β.sum { j, βj -> 2 * j * βj * cos(2 * j * ξ) * cosh(2 * j * η) }
        val q = β.sum { j, βj -> 2 * j * βj * sin(2 * j * ξ) * sinh(2 * j * η) }
        val γ = atan(tan(ξʹ) * tanh(ηʹ)) + atan2(q, p)

        // ---- scale: Karney 2011 Eq 28

        val sinφ = sin(φ)
        val kʹ = sqrt(1 - e * e * sinφ * sinφ) * sqrt(1 + τ * τ) * sqrt(sinhηʹ * sinhηʹ + cosξʹ * cosξʹ)
        val kʺ = A / a / sqrt(p * p + q * q)

        return Projected(
            point = GeodeticPoint(
                φ.toDegrees().roundTo(14), // nm precision (1nm = 10^-14°)
                (λ + centralMeridian(zone)).toDegrees().roundTo(14),
                0.0,
                datum,
            ),
            convergence = γ.toDegrees().roundTo(9),
            scale = (K0 * kʹ * kʺ).roundTo(12),
        )
    }

    public companion object {
        /**
         * Parses space-separated zone, hemisphere, easting and northing: `31 N 448251 5411932`.
         *
         * @throws IllegalArgumentException if [text] cannot be understood, or a value is outside the range used by UTM.
         */
        @JvmStatic
        @JvmOverloads
        public fun parse(text: String, datum: Datum = Datum.WGS84): Utm =
            parsing("UTM coordinate", text) { parseOrNull(text, datum) }

        /** As [parse], but returns null if [text] is not valid. */
        @JvmStatic
        @JvmOverloads
        public fun parseOrNull(text: String, datum: Datum = Datum.WGS84): Utm? {
            val parts = text.trim().split(whitespace)
            if (parts.size != 4) return null
            val zone = parts[0].toIntOrNull() ?: return null
            val hemisphere =
                Hemisphere.entries.find { it.letter.toString().equals(parts[1], ignoreCase = true) } ?: return null
            val easting = parts[2].toDecimalOrNull() ?: return null
            val northing = parts[3].toDecimalOrNull() ?: return null
            return try {
                Utm(zone, hemisphere, easting, northing, datum)
            } catch (_: IllegalArgumentException) {
                null
            }
        }

        internal val whitespace = Regex("\\s+")

        internal fun of(point: GeodeticPoint, zoneOverride: Int?): Utm {
            require(point.lat in -80.0..84.0) { "latitude ${point.lat} is outside UTM limits" }
            require(zoneOverride == null || zoneOverride in 1..60) { "invalid UTM zone ‘$zoneOverride’" }
            val lon = if (point.lon == 180.0) -180.0 else point.lon // in zone 1, not 61
            val zone = zoneOverride ?: zoneOf(point.lat, lon)

            val φ = point.lat.toRadians() // latitude ± from equator
            val λ = lon.toRadians() - centralMeridian(zone) // longitude ± from central meridian

            // ---- easting, northing: Karney 2011 Eq 7-14, 29, 35:

            val series = Krüger(point.ellipsoid)
            val (e, A, α) = Triple(series.e, series.A, series.α)

            val cosλ = cos(λ)
            val τ = tan(φ) // τ ≡ tanφ, τʹ ≡ tanφʹ; prime (ʹ) indicates angles on the conformal sphere
            val σ = sinh(e * atanh(e * τ / sqrt(1 + τ * τ)))
            val τʹ = τ * sqrt(1 + σ * σ) - σ * sqrt(1 + τ * τ)

            val ξʹ = atan2(τʹ, cosλ)
            val ηʹ = asinh(sin(λ) / sqrt(τʹ * τʹ + cosλ * cosλ))

            val ξ = ξʹ + α.sum { j, αj -> αj * sin(2 * j * ξʹ) * cosh(2 * j * ηʹ) }
            val η = ηʹ + α.sum { j, αj -> αj * cos(2 * j * ξʹ) * sinh(2 * j * ηʹ) }

            // shift x/y to false origins
            val x = K0 * A * η + FALSE_EASTING // make x relative to false easting
            val y = (K0 * A * ξ).let {
                if (it < 0) it + FALSE_NORTHING else it
            } // make y in southern hemisphere relative to false northing

            return Utm(
                zone,
                if (point.lat >= 0) Hemisphere.NORTH else Hemisphere.SOUTH,
                x.roundTo(9), // nm precision
                y.roundTo(9),
                point.datum,
                checkRange = false,
            )
        }

        /** The zone that a point is in, with exceptions for Norway and Svalbard. */
        private fun zoneOf(lat: Double, lon: Double): Int {
            val zone = floor((lon + 180) / 6).toInt() + 1
            return when (Mgrs.bandOf(lat)) {
                'V' -> if (zone == 31 && lon >= 3) 32 else zone

                'X' -> when (zone) {
                    32 -> if (lon < 9) 31 else 33
                    34 -> if (lon < 21) 33 else 35
                    36 -> if (lon < 33) 35 else 37
                    else -> zone
                }

                else -> zone
            }
        }

        /** Longitude in radians. */
        private fun centralMeridian(zone: Int) = ((zone - 1) * 6 - 180 + 3.0).toRadians()
    }
}

/**
 * Converts to UTM coordinates in the same datum, to nanometre precision.
 *
 * @param zone Zone to use, instead of the one that this point is in. This is for areas on either side of a boundary
 *   between zones: coordinates become less meaningful with distance from the zone.
 * @throws IllegalArgumentException if latitude is outside the UTM limits of 80°S to 84°N.
 */
@JvmOverloads
public fun GeodeticPoint.toUtm(zone: Int? = null): Utm = Utm.of(this, zone)

/** Values for the 6th order Krüger expressions, for a given ellipsoid. */
private class Krüger(ellipsoid: Ellipsoid) {
    private val f = ellipsoid.f
    private val n = f / (2 - f) // 3rd flattening
    private val n2 = n * n
    private val n3 = n * n2
    private val n4 = n * n3
    private val n5 = n * n4
    private val n6 = n * n5

    /** Eccentricity. */
    val e = sqrt(f * (2 - f))

    /** 2πA is the circumference of a meridian. */
    val A = ellipsoid.a / (1 + n) * (1 + 1.0 / 4 * n2 + 1.0 / 64 * n4 + 1.0 / 256 * n6)

    /** Coefficients for projecting. */
    val α = doubleArrayOf(
        1.0 / 2 * n - 2.0 / 3 * n2 + 5.0 / 16 * n3 + 41.0 / 180 * n4 - 127.0 / 288 * n5 + 7891.0 / 37800 * n6,
        13.0 / 48 * n2 - 3.0 / 5 * n3 + 557.0 / 1440 * n4 + 281.0 / 630 * n5 - 1983433.0 / 1935360 * n6,
        61.0 / 240 * n3 - 103.0 / 140 * n4 + 15061.0 / 26880 * n5 + 167603.0 / 181440 * n6,
        49561.0 / 161280 * n4 - 179.0 / 168 * n5 + 6601661.0 / 7257600 * n6,
        34729.0 / 80640 * n5 - 3418889.0 / 1995840 * n6,
        212378941.0 / 319334400 * n6,
    )

    /** Coefficients for reversing the projection. */
    val β = doubleArrayOf(
        1.0 / 2 * n - 2.0 / 3 * n2 + 37.0 / 96 * n3 - 1.0 / 360 * n4 - 81.0 / 512 * n5 + 96199.0 / 604800 * n6,
        1.0 / 48 * n2 + 1.0 / 15 * n3 - 437.0 / 1440 * n4 + 46.0 / 105 * n5 - 1118711.0 / 3870720 * n6,
        17.0 / 480 * n3 - 37.0 / 840 * n4 - 209.0 / 4480 * n5 + 5569.0 / 90720 * n6,
        4397.0 / 161280 * n4 - 11.0 / 504 * n5 - 830251.0 / 7257600 * n6,
        4583.0 / 161280 * n5 - 108847.0 / 3991680 * n6,
        20648693.0 / 638668800 * n6,
    )
}

/** Σⱼ term(j, coefficient), with j counted from 1. */
private inline fun DoubleArray.sum(term: (j: Int, coefficient: Double) -> Double): Double {
    var sum = 0.0
    for (i in indices) sum += term(i + 1, this[i])
    return sum
}
