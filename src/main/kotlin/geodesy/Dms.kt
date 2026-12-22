package geodesy

import geodesy.internal.padInteger
import geodesy.internal.parsing
import geodesy.internal.requireFinite
import geodesy.internal.toDecimalOrNull
import geodesy.internal.toFixed
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

/** How to subdivide degrees when formatting; [defaultDecimals] applies to the smallest unit shown. */
public enum class DmsFormat(public val defaultDecimals: Int) {
    /** Decimal degrees: 051.4779°. */
    DEGREES(4),

    /** Degrees and decimal minutes: 051° 28.67′. */
    DEGREES_MINUTES(2),

    /** Degrees, minutes and decimal seconds: 051° 28′ 40″. */
    DEGREES_MINUTES_SECONDS(0),
}

/** How finely to divide the compass. */
public enum class CompassPrecision(internal val points: Int) {
    /** N, E, S, W. */
    CARDINAL(4),

    /** N, NE, E, SE and so on. */
    INTERCARDINAL(8),

    /** N, NNE, NE, ENE and so on. */
    SECONDARY_INTERCARDINAL(16),
}

/**
 * Parsing and formatting of degrees / minutes / seconds, and normalising of angles.
 *
 * Uses the Unicode degree (U+00B0), prime (U+2032) and double prime (U+2033) symbols.
 */
public object Dms {
    /** Default separator between degrees, minutes, seconds and compass direction: narrow no-break space. */
    public const val DEFAULT_SEPARATOR: String = "\u202f"

    /**
     * Parses degrees / minutes / seconds to decimal degrees.
     *
     * This is very flexible: it accepts signed decimal degrees, or deg-min-sec optionally suffixed by
     * a compass direction (NSEW), with a variety of separators. Examples: `-3.62`, `3 37 12W`,
     * `3°37′12″W`. The result is not normalised to any range.
     *
     * The decimal separator must be a dot; see [fromLocale] for others.
     *
     * @throws IllegalArgumentException if [text] cannot be understood.
     */
    @JvmStatic
    public fun parse(text: String): Double = parsing("degrees", text) { parseOrNull(text) }

    /** As [parse], but returns null if [text] cannot be understood. */
    @JvmStatic
    public fun parseOrNull(text: String): Double? {
        val trimmed = text.trim()
        trimmed.toDecimalOrNull()?.let { return it }

        // strip off any sign or compass direction, and split out separate d/m/s
        val parts = trimmed.removePrefix("-").replace(compassSuffix, "").split(nonNumeric).toMutableList()
        if (parts.last().isEmpty()) parts.removeLast() // from trailing symbol
        if (parts.size !in 1..3) return null

        val (degrees, minutes, seconds) = parts.map { it.toDecimalOrNull() ?: return null } + listOf(0.0, 0.0)
        val value = degrees + minutes / 60 + seconds / 3600
        return if (negative.containsMatchIn(trimmed)) -value else value // take '-', west and south as negative
    }

    /**
     * Formats the magnitude of [degrees], zero-padded to three digits: 51.4779 gives `051° 28′ 40″`.
     *
     * The sign is dropped; see [formatLatitude] and [formatLongitude] for a compass direction instead.
     */
    @JvmStatic
    @JvmOverloads
    public fun format(
        degrees: Double,
        format: DmsFormat = DmsFormat.DEGREES,
        decimals: Int = format.defaultDecimals,
        separator: String = DEFAULT_SEPARATOR,
    ): String {
        requireFinite(degrees, "degrees")
        val magnitude = abs(degrees)
        val whole = floor(magnitude).toLong()

        return when (format) {
            DmsFormat.DEGREES -> magnitude.toFixed(decimals).padInteger(3) + "°"

            DmsFormat.DEGREES_MINUTES -> {
                val minutes = (magnitude * 60 % 60).toFixed(decimals)
                val carry = minutes.toDouble() == 60.0 // rounded up
                val d = (if (carry) whole + 1 else whole).toString().padStart(3, '0')
                val m = (if (carry) 0.0.toFixed(decimals) else minutes).padInteger(2)
                "$d°$separator$m′"
            }

            DmsFormat.DEGREES_MINUTES_SECONDS -> {
                val seconds = (magnitude * 3600 % 60).toFixed(decimals)
                val carrySeconds = seconds.toDouble() == 60.0 // rounded up
                val minutes = floor(magnitude * 3600 / 60).toLong() % 60 + if (carrySeconds) 1 else 0
                val carryMinutes = minutes == 60L
                val d = (if (carryMinutes) whole + 1 else whole).toString().padStart(3, '0')
                val m = (if (carryMinutes) 0 else minutes).toString().padStart(2, '0')
                val s = (if (carrySeconds) 0.0.toFixed(decimals) else seconds).padInteger(2)
                "$d°$separator$m′$separator$s″"
            }
        }
    }

    /** Formats a latitude, normalised to ±90°, with two-digit degrees and suffixed N or S. */
    @JvmStatic
    @JvmOverloads
    public fun formatLatitude(
        degrees: Double,
        format: DmsFormat = DmsFormat.DEGREES,
        decimals: Int = format.defaultDecimals,
        separator: String = DEFAULT_SEPARATOR,
    ): String {
        val latitude = wrap90(degrees)
        return format(latitude, format, decimals, separator).drop(1) + separator + if (latitude < 0) "S" else "N"
    }

    /** Formats a longitude, normalised to ±180°, with three-digit degrees and suffixed E or W. */
    @JvmStatic
    @JvmOverloads
    public fun formatLongitude(
        degrees: Double,
        format: DmsFormat = DmsFormat.DEGREES,
        decimals: Int = format.defaultDecimals,
        separator: String = DEFAULT_SEPARATOR,
    ): String {
        val longitude = wrap180(degrees)
        return format(longitude, format, decimals, separator) + separator + if (longitude < 0) "W" else "E"
    }

    /** Formats a bearing, normalised to 0°..360°. */
    @JvmStatic
    @JvmOverloads
    public fun formatBearing(
        degrees: Double,
        format: DmsFormat = DmsFormat.DEGREES,
        decimals: Int = format.defaultDecimals,
        separator: String = DEFAULT_SEPARATOR,
    ): String {
        val bearing = format(wrap360(degrees), format, decimals, separator)
        return if (bearing.startsWith("360")) bearing.replaceRange(0, 3, "000") else bearing // rounded up to 360°
    }

    /**
     * Converts decimal separators from [locale]'s to dots, so that the result can be parsed: with a
     * German locale `51°28′40,12″N` gives `51°28′40.12″N`. Grouping separators become commas.
     */
    @JvmStatic
    @JvmOverloads
    public fun fromLocale(text: String, locale: Locale = Locale.getDefault()): String {
        val symbols = DecimalFormatSymbols.getInstance(locale)
        return swapSeparators(text, symbols.groupingSeparator to ',', symbols.decimalSeparator to '.')
    }

    /** Converts decimal dots, and any grouping commas, to the separators used by [locale]. */
    @JvmStatic
    @JvmOverloads
    public fun toLocale(text: String, locale: Locale = Locale.getDefault()): String {
        val symbols = DecimalFormatSymbols.getInstance(locale)
        return swapSeparators(text, ',' to symbols.groupingSeparator, '.' to symbols.decimalSeparator)
    }

    /** Swaps separators which are within a number, leaving any between numbers alone. */
    private fun swapSeparators(text: String, vararg swaps: Pair<Char, Char>): String {
        val replacements = mapOf(*swaps)
        return String(
            CharArray(text.length) { i ->
                val withinNumber = text.getOrNull(i - 1).isDigit() && text.getOrNull(i + 1).isDigit()
                if (withinNumber) replacements[text[i]] ?: text[i] else text[i]
            },
        )
    }

    private fun Char?.isDigit() = this != null && this in '0'..'9'

    /** Returns the compass point nearest to [bearing]: 24° gives NNE, or NE, or N, depending on [precision]. */
    @JvmStatic
    @JvmOverloads
    public fun compassPoint(
        bearing: Double,
        precision: CompassPrecision = CompassPrecision.SECONDARY_INTERCARDINAL,
    ): String {
        requireFinite(bearing, "bearing")
        val n = precision.points
        val index = floor(wrap360(bearing) * n / 360 + 0.5).toInt() % n
        return compassPoints[index * compassPoints.size / n]
    }

    // Wrapping leaves values already in range alone, to avoid rounding them. Note that % is a remainder
    // operator, not a modulo operator: for modulo, x % n becomes ((x % n) + n) % n.

    /** Constrains [degrees] to the range -90°..+90°, as for latitude: 91° becomes 89°. */
    @JvmStatic
    public fun wrap90(degrees: Double): Double {
        if (degrees in -90.0..90.0) return degrees
        // triangle wave: f(x) = 4a/p ⋅ | (x-p/4)%p - p/2 | - a, where a = amplitude, p = period
        return 4 * 90.0 / 360 * abs(((degrees - 90) % 360 + 360) % 360 - 180) - 90
    }

    /** Constrains [degrees] to the range -180°..+180°, as for longitude: 181° becomes -179°. */
    @JvmStatic
    public fun wrap180(degrees: Double): Double {
        if (degrees in -180.0..180.0) return degrees
        // sawtooth wave: f(x) = (2ax/p - p/2) % p - a, where a = amplitude, p = period
        return ((2 * 180 * degrees / 360 - 180) % 360 + 360) % 360 - 180
    }

    /** Constrains [degrees] to the range 0°..360°, as for bearings: -1° becomes 359°. */
    @JvmStatic
    public fun wrap360(degrees: Double): Double {
        if (degrees >= 0 && degrees < 360) return degrees
        // sawtooth wave: f(x) = (2ax/p) % p, where a = amplitude, p = period
        return (2 * 180 * degrees / 360 % 360 + 360) % 360
    }

    private val compassSuffix = Regex("[NSEW]$", RegexOption.IGNORE_CASE)
    private val nonNumeric = Regex("[^0-9.,]+")
    private val negative = Regex("^-|[WS]$", RegexOption.IGNORE_CASE)
    private val compassPoints = listOf(
        "N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW",
    )
}
