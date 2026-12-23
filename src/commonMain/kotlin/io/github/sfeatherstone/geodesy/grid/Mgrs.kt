package io.github.sfeatherstone.geodesy.grid

import io.github.sfeatherstone.geodesy.ellipsoidal.Datum
import io.github.sfeatherstone.geodesy.ellipsoidal.GeodeticPoint
import io.github.sfeatherstone.geodesy.internal.parsing
import io.github.sfeatherstone.geodesy.internal.toFixed
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic
import kotlin.math.floor
import kotlin.math.pow

private const val LATITUDE_BANDS = "CDEFGHJKLMNPQRSTUVWXX" // X is repeated for 80-84°N

/** Letters of 100 km columns, which repeat every third zone. */
private val COLUMN_LETTERS = listOf("ABCDEFGH", "JKLMNPQR", "STUVWXYZ")

/** Letters of 100 km rows, which repeat every second zone. */
private val ROW_LETTERS = listOf("ABCDEFGHJKLMNPQRSTUV", "FGHJKLMNPQRSTUVABCDE")

private const val SQUARE = 100_000

/** Rows repeat every 2,000 km. */
private const val ROWS_REPEAT = 2_000_000

/**
 * Military Grid Reference System (MGRS/NATO) grid reference: the 1 metre square at an easting and northing in a
 * 100 km square, in a grid zone.
 *
 * ```
 * val mgrs = Mgrs.parse("31U DQ 48251 11932")
 * mgrs.toUtm()                                    // 31 N 448251 5411932
 * GeodeticPoint(48.8582, 2.2945).toUtm().toMgrs() // 31U DQ 48251 11932
 * ```
 *
 * Note that MGRS/NATO grid references cover the area between 80°S and 84°N; the polar regions are not included.
 *
 * @param zone Longitudinal zone, 1..60.
 * @param band Letter of the 8° band of latitude, C..X.
 * @param column Letter of the 100 km column (easting).
 * @param row Letter of the 100 km row (northing).
 * @param easting Metres within the 100 km square, 0..99999.
 * @param northing Metres within the 100 km square, 0..99999.
 * @param datum Datum that the grid reference is based on.
 */
public data class Mgrs @JvmOverloads constructor(
    val zone: Int,
    val band: Char,
    val column: Char,
    val row: Char,
    val easting: Int,
    val northing: Int,
    val datum: Datum = Datum.WGS84,
) {
    init {
        require(zone in 1..60) { "invalid MGRS zone ‘$zone’" }
        // check & report all other possible errors rather than reporting one-by-one
        val errors = buildList {
            if (band !in LATITUDE_BANDS) add("invalid MGRS band ‘$band’")
            if (column !in columnLetters) add("invalid MGRS 100 km grid square column ‘$column’ for zone $zone")
            if (row !in rowLetters) add("invalid MGRS 100 km grid square row ‘$row’")
            if (easting !in 0 until SQUARE) add("invalid MGRS easting ‘$easting’")
            if (northing !in 0 until SQUARE) add("invalid MGRS northing ‘$northing’")
        }
        require(errors.isEmpty()) { errors.joinToString() }
    }

    private val columnLetters get() = COLUMN_LETTERS[(zone - 1) % 3]
    private val rowLetters get() = ROW_LETTERS[(zone - 1) % 2]

    /**
     * Converts to the UTM coordinate of the south-west corner of the metre square, in the same datum.
     *
     * @throws IllegalArgumentException if there is no such square.
     */
    public fun toUtm(): Utm {
        val hemisphere = if (band >= 'N') Hemisphere.NORTH else Hemisphere.SOUTH

        // easting of the column, where the first is 1 as easting starts at 166 km
        val e100km = (columnLetters.indexOf(column) + 1) * SQUARE
        // northing of the row, relative to a 2,000 km block
        val n100km = rowLetters.indexOf(row) * SQUARE

        // latitude of the bottom of the band, at the longitude where it has the lowest northing: the central
        // meridian in the northern hemisphere, or the edge of the zone in the southern
        val latBand = (LATITUDE_BANDS.indexOf(band) - 10) * 8.0
        val lon = if (hemisphere == Hemisphere.NORTH) 3.0 else 0.0
        val nBand = floor(GeodeticPoint(latBand, lon).toUtm().northing / SQUARE) * SQUARE

        // northing of the 2,000 km block, so that the square is in the band
        var n2000km = 0
        while (n2000km + n100km + northing < nBand) n2000km += ROWS_REPEAT

        return Utm(
            zone,
            hemisphere,
            easting = (e100km + easting).toDouble(),
            northing = (n2000km + n100km + northing).toDouble(),
            datum,
        )
    }

    /**
     * Formats as grid zone, 100 km square, easting and northing: `31U DQ 48251 11932`.
     *
     * @param digits Number of digits for easting and northing together: 2, 4, 6, 8 or 10, for a square of 10 km down
     *   to 1 m. Coordinates are truncated, not rounded, to give the square that contains the position.
     */
    @JvmOverloads
    public fun format(digits: Int = 10): String {
        require(digits in 2..10 && digits % 2 == 0) { "invalid number of digits ‘$digits’" }
        val square = 10.0.pow(5 - digits / 2).toInt()
        fun Int.truncated() = (this / square).toString().padStart(digits / 2, '0')
        return "${zone.toString().padStart(2, '0')}$band $column$row ${easting.truncated()} ${northing.truncated()}"
    }

    override fun toString(): String = format()

    public companion object {
        private val separated =
            Regex("""(\d{1,2})([A-Z])\s+([A-Z])([A-Z])\s+(\d{1,5}(?:\.\d*)?)\s+(\d{1,5}(?:\.\d*)?)""")
        private val military = Regex("""(\d{1,2})([A-Z])([A-Z])([A-Z])(\d{2,10})""")

        /**
         * Parses a grid reference, either separated by spaces or in military style: `31U DQ 48251 11932` or
         * `31UDQ4825111932`. With fewer than 5 digits each for easting and northing, this gives the south-west
         * corner of the larger square.
         *
         * @throws IllegalArgumentException if [text] is not a valid grid reference.
         */
        @JvmStatic
        @JvmOverloads
        public fun parse(text: String, datum: Datum = Datum.WGS84): Mgrs =
            parsing("MGRS grid reference", text) { parseOrNull(text, datum) }

        /** As [parse], but returns null if [text] is not a valid grid reference. */
        @JvmStatic
        @JvmOverloads
        public fun parseOrNull(text: String, datum: Datum = Datum.WGS84): Mgrs? {
            val reference = text.trim().uppercase()
            val parts = separated.matchEntire(reference)?.destructured?.toList()
                ?: military.matchEntire(reference)?.destructured?.toList()?.let { it.dropLast(1) + it.last().halves() }
                ?: return null
            val (zone, band, column, row) = parts
            // decimals of a metre are ignored
            val (easting, northing) = parts.takeLast(2).map { it.substringBefore('.') }
            if (easting.length != northing.length) return null
            return try {
                Mgrs(
                    zone.toInt(),
                    band.single(),
                    column.single(),
                    row.single(),
                    easting.padEnd(5, '0').toInt(),
                    northing.padEnd(5, '0').toInt(),
                    datum,
                )
            } catch (_: IllegalArgumentException) {
                null
            }
        }

        private fun String.halves() = listOf(take(length / 2), drop(length / 2))

        /** Letter of the 8° band which contains a latitude, or null outside of 80°S to 84°N. */
        internal fun bandOf(lat: Double): Char? = LATITUDE_BANDS.getOrNull(floor(lat / 8 + 10).toInt())

        internal fun of(utm: Utm): Mgrs {
            // convert UTM zone + easting/northing to latitude to get the band; this is rounded so that numeric error
            // doesn’t give the band below
            val lat = utm.toGeodeticPoint().lat.toFixed(12).toDouble()
            val band = requireNotNull(bandOf(lat)) { "$utm is outside MGRS limits" }

            // columns in zone 1 are A-H, zone 2 J-R, zone 3 S-Z, then repeating every 3rd zone
            val column = COLUMN_LETTERS[(utm.zone - 1) % 3].getOrNull(floor(utm.easting / SQUARE).toInt() - 1)
            requireNotNull(column) { "$utm is outside MGRS limits" }

            // rows in even zones are A-V, in odd zones are F-E
            val row = ROW_LETTERS[(utm.zone - 1) % 2][floor(utm.northing / SQUARE).toInt().mod(20)]

            // truncate easting/northing to within 100 km grid square
            return Mgrs(
                utm.zone,
                band,
                column,
                row,
                easting = (utm.easting % SQUARE).toInt(),
                northing = (utm.northing % SQUARE).toInt(),
                utm.datum,
            )
        }
    }
}
