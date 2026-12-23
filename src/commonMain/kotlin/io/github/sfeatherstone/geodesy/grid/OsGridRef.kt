@file:JvmName("Grid")
@file:JvmMultifileClass

package io.github.sfeatherstone.geodesy.grid

import io.github.sfeatherstone.geodesy.ellipsoidal.Datum
import io.github.sfeatherstone.geodesy.ellipsoidal.Ellipsoid
import io.github.sfeatherstone.geodesy.ellipsoidal.GeodeticPoint
import io.github.sfeatherstone.geodesy.internal.padInteger
import io.github.sfeatherstone.geodesy.internal.parsing
import io.github.sfeatherstone.geodesy.internal.roundTo
import io.github.sfeatherstone.geodesy.internal.toDecimalOrNull
import io.github.sfeatherstone.geodesy.internal.toDegrees
import io.github.sfeatherstone.geodesy.internal.toFixed
import io.github.sfeatherstone.geodesy.internal.toRadians
import io.github.sfeatherstone.geodesy.internal.toTrimmed
import io.github.sfeatherstone.geodesy.internal.truncatedDigits
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** Transverse Mercator projection of the National Grid. */
private object NationalGrid {
    /** True origin of grid, 49°N, 2°W on the OSGB36 datum. */
    val φ0 = 49.0.toRadians()
    val λ0 = (-2.0).toRadians()

    /** Easting and northing of true origin, in metres. */
    const val E0 = 400e3
    const val N0 = -100e3

    /** Scale factor on central meridian. */
    const val F0 = 0.9996012717

    val a = Ellipsoid.AIRY_1830.a
    val b = Ellipsoid.AIRY_1830.b
    val e2 = 1 - (b * b) / (a * a) // eccentricity squared
    private val n = (a - b) / (a + b)
    private val n2 = n * n
    private val n3 = n * n * n

    /** Distance along the meridian from the true origin to a latitude. */
    fun meridionalArc(φ: Double): Double {
        val Ma = (1 + n + (5.0 / 4) * n2 + (5.0 / 4) * n3) * (φ - φ0)
        val Mb = (3 * n + 3 * n2 + (21.0 / 8) * n3) * sin(φ - φ0) * cos(φ + φ0)
        val Mc = ((15.0 / 8) * n2 + (15.0 / 8) * n3) * sin(2 * (φ - φ0)) * cos(2 * (φ + φ0))
        val Md = (35.0 / 24) * n3 * sin(3 * (φ - φ0)) * cos(3 * (φ + φ0))
        return b * F0 * (Ma - Mb + Mc - Md)
    }

    /** ν: transverse radius of curvature. */
    fun ν(sinφ: Double) = a * F0 / sqrt(1 - e2 * sinφ * sinφ)

    /** ρ: meridional radius of curvature. */
    fun ρ(sinφ: Double) = a * F0 * (1 - e2) / (1 - e2 * sinφ * sinφ).pow(1.5)
}

/**
 * Ordnance Survey National Grid reference, for Great Britain.
 *
 * ```
 * val gridRef = OsGridRef.parse("TG 51409 13177")
 * gridRef.toGeodeticPoint()                      // 52.6580° N, 001.7160° E
 * GeodeticPoint(52.65798, 1.71605).toOsGridRef() // TG 51409 13177
 * ```
 *
 * Formulation implemented here due to Thomas, Redfearn, etc is as published by OS, but is inferior to Krüger as used
 * by e.g. Karney 2011. See ‘A Guide to Coordinate Systems in Great Britain’,
 * docs.os.uk/more-than-maps/a-guide-to-coordinate-systems-in-great-britain.
 *
 * Conversions between WGS84 and OSGB36 use a Helmert transformation. The guide gives its error as up to 3.5 metres (95%)
 * within Great Britain, and advises against using it elsewhere. For greater accuracy the OSTN15 transformation is needed,
 * which is not included here.
 *
 * @param easting Metres east of the false origin, 0..700000.
 * @param northing Metres north of the false origin, 0..1300000.
 */
public data class OsGridRef(val easting: Double, val northing: Double) {
    init {
        require(easting in 0.0..700e3) { "invalid easting ‘$easting’" }
        require(northing in 0.0..1300e3) { "invalid northing ‘$northing’" }
    }

    /** Converts to latitude and longitude, in the given [datum]. */
    @JvmOverloads
    public fun toGeodeticPoint(datum: Datum = Datum.WGS84): GeodeticPoint = with(NationalGrid) {
        val E = easting
        val N = northing

        var φ = φ0
        var M = 0.0
        do {
            φ += (N - N0 - M) / (a * F0)
            M = meridionalArc(φ)
        } while (abs(N - N0 - M) >= 0.00001) // ie until < 0.01mm

        val cosφ = cos(φ)
        val sinφ = sin(φ)
        val ν = ν(sinφ)
        val ρ = ρ(sinφ)
        val η2 = ν / ρ - 1

        val tanφ = tan(φ)
        val tan2φ = tanφ * tanφ
        val tan4φ = tan2φ * tan2φ
        val tan6φ = tan4φ * tan2φ
        val secφ = 1 / cosφ
        val ν3 = ν * ν * ν
        val ν5 = ν3 * ν * ν
        val ν7 = ν5 * ν * ν
        val VII = tanφ / (2 * ρ * ν)
        val VIII = tanφ / (24 * ρ * ν3) * (5 + 3 * tan2φ + η2 - 9 * tan2φ * η2)
        val IX = tanφ / (720 * ρ * ν5) * (61 + 90 * tan2φ + 45 * tan4φ)
        val X = secφ / ν
        val XI = secφ / (6 * ν3) * (ν / ρ + 2 * tan2φ)
        val XII = secφ / (120 * ν5) * (5 + 28 * tan2φ + 24 * tan4φ)
        val XIIA = secφ / (5040 * ν7) * (61 + 662 * tan2φ + 1320 * tan4φ + 720 * tan6φ)

        val dE = E - E0
        val dE2 = dE * dE
        val dE4 = dE2 * dE2
        val dE6 = dE4 * dE2
        φ = φ - VII * dE2 + VIII * dE4 - IX * dE6
        val λ = λ0 + X * dE - XI * dE2 * dE + XII * dE4 * dE - XIIA * dE6 * dE

        GeodeticPoint(φ.toDegrees(), λ.toDegrees(), 0.0, Datum.OSGB36).toDatum(datum)
    }

    /**
     * Formats as 100 km square, easting and northing: `TG 51409 13177`.
     *
     * @param digits Number of digits for easting and northing together: an even number from 2 to 16, for a square of
     *   10 km down to 1 mm. Coordinates are truncated, not rounded, to give the square that contains the position.
     */
    @JvmOverloads
    public fun format(digits: Int = 10): String {
        require(digits in 2..16 && digits % 2 == 0) { "invalid number of digits ‘$digits’" }

        // get the 100km-grid indices, and translate those into numeric equivalents of the grid letters
        val e100km = (easting / 100e3).toInt()
        val n100km = (northing / 100e3).toInt()
        val square500km = (19 - n100km) - (19 - n100km) % 5 + (e100km + 10) / 5
        val square100km = (19 - n100km) * 5 % 25 + e100km % 5

        val e = easting.truncatedDigits(5, digits / 2 - 5)
        val n = northing.truncatedDigits(5, digits / 2 - 5)
        return "${GRID_LETTERS[square500km]}${GRID_LETTERS[square100km]} $e $n"
    }

    /** Formats as numeric easting and northing in metres, with up to 3 decimals: `651409,313177`. */
    public fun formatNumeric(): String =
        "${easting.toTrimmed(0, 3).padInteger(6)},${northing.toTrimmed(0, 3).padInteger(6)}"

    override fun toString(): String = format()

    public companion object {
        /** Letters of grid squares, which skip I. */
        private const val GRID_LETTERS = "ABCDEFGHJKLMNOPQRSTUVWXYZ"

        private val numeric = Regex("""(\d+(?:\.\d+)?),\s*(\d+(?:\.\d+)?)""")
        private val separated = Regex("""([HJNOST])([A-HJ-Z])\s*(\d+)\s+(\d+)""")
        private val joined = Regex("""([HJNOST])([A-HJ-Z])\s*(\d+)""")

        /**
         * Parses a grid reference, as either letters for the 100 km square followed by easting and northing, or numeric
         * easting and northing in metres: `TG 51409 13177`, `TG513131` or `651409,313177`. With fewer than 5 digits each
         * for easting and northing, this gives the south-west corner of the larger square.
         *
         * @throws IllegalArgumentException if [text] is not a valid grid reference.
         */
        @JvmStatic
        public fun parse(text: String): OsGridRef = parsing("grid reference", text) { parseOrNull(text) }

        /** As [parse], but returns null if [text] is not a valid grid reference. */
        @JvmStatic
        public fun parseOrNull(text: String): OsGridRef? {
            val reference = text.trim().uppercase()
            numeric.matchEntire(reference)?.destructured?.let { (e, n) ->
                return create(e.toDecimalOrNull(), n.toDecimalOrNull())
            }

            val (square500km, square100km, e, n) = separated.matchEntire(reference)?.destructured?.toList()
                ?: joined.matchEntire(reference)?.destructured?.toList()?.let { (l1, l2, en) ->
                    listOf(l1, l2, en.take(en.length / 2), en.drop(en.length / 2))
                }
                ?: return null
            if (e.length != n.length || e.isEmpty()) return null

            // get numeric values of letter references, mapping A->0, B->1, C->2, etc:
            val l1 = GRID_LETTERS.indexOf(square500km) // 500km square
            val l2 = GRID_LETTERS.indexOf(square100km) // 100km square
            // convert grid letters into 100km-square indices from false origin (grid square SV):
            val e100km = (l1 - 2) % 5 * 5 + l2 % 5
            val n100km = 19 - l1 / 5 * 5 - l2 / 5
            if (n100km < 0) return null

            return create("$e100km${metres(e)}".toDouble(), "$n100km${metres(n)}".toDouble())
        }

        /** Digits within a 100 km square as metres: 5 digits, then any decimals. */
        private fun metres(digits: String) = digits.take(5).padEnd(5, '0') + "." + digits.drop(5).ifEmpty { "0" }

        private fun create(easting: Double?, northing: Double?): OsGridRef? = try {
            if (easting == null || northing == null) null else OsGridRef(easting, northing)
        } catch (_: IllegalArgumentException) {
            null
        }

        internal fun of(point: GeodeticPoint): OsGridRef = with(NationalGrid) {
            val osgb = point.toDatum(Datum.OSGB36)
            val φ = osgb.lat.toRadians()
            val λ = osgb.lon.toRadians()

            val cosφ = cos(φ)
            val sinφ = sin(φ)
            val ν = ν(sinφ)
            val ρ = ρ(sinφ)
            val η2 = ν / ρ - 1

            val cos3φ = cosφ * cosφ * cosφ
            val cos5φ = cos3φ * cosφ * cosφ
            val tan2φ = tan(φ) * tan(φ)
            val tan4φ = tan2φ * tan2φ

            val I = meridionalArc(φ) + N0
            val II = (ν / 2) * sinφ * cosφ
            val III = (ν / 24) * sinφ * cos3φ * (5 - tan2φ + 9 * η2)
            val IIIA = (ν / 720) * sinφ * cos5φ * (61 - 58 * tan2φ + tan4φ)
            val IV = ν * cosφ
            val V = (ν / 6) * cos3φ * (ν / ρ - tan2φ)
            val VI = (ν / 120) * cos5φ * (5 - 18 * tan2φ + tan4φ + 14 * η2 - 58 * tan2φ * η2)

            val Δλ = λ - λ0
            val Δλ2 = Δλ * Δλ
            val Δλ4 = Δλ2 * Δλ2

            // round to mm precision
            val N = (I + II * Δλ2 + III * Δλ4 + IIIA * Δλ4 * Δλ2).roundTo(3)
            val E = (E0 + IV * Δλ + V * Δλ2 * Δλ + VI * Δλ4 * Δλ).roundTo(3)

            require(E in 0.0..700e3 && N in 0.0..1300e3) {
                "(${point.lat.toFixed(6)}, ${point.lon.toFixed(6)}) is outside the National Grid"
            }
            OsGridRef(E, N)
        }
    }
}

/**
 * Converts to an Ordnance Survey grid reference, to millimetre precision. Points in other datums are first converted
 * to OSGB36.
 *
 * @throws IllegalArgumentException if this is outside the area covered by the National Grid.
 */
public fun GeodeticPoint.toOsGridRef(): OsGridRef = OsGridRef.of(this)
