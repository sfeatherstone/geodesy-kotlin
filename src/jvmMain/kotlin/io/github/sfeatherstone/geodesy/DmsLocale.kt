package io.github.sfeatherstone.geodesy

import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Converts formatted degrees, and other numbers, to and from the separators used by a [Locale].
 *
 * This is for the JVM and Android only. Elsewhere, give the separators to [Dms.toSeparators] and [Dms.fromSeparators].
 */
public object DmsLocale {
    /**
     * Converts decimal separators from [locale]'s to dots, so that the result can be parsed: with a
     * German locale `51°28′40,12″N` gives `51°28′40.12″N`. Grouping separators become commas.
     */
    @JvmStatic
    @JvmOverloads
    public fun fromLocale(text: String, locale: Locale = Locale.getDefault()): String {
        val symbols = DecimalFormatSymbols.getInstance(locale)
        return Dms.fromSeparators(text, symbols.decimalSeparator, symbols.groupingSeparator)
    }

    /** Converts decimal dots, and any grouping commas, to the separators used by [locale]. */
    @JvmStatic
    @JvmOverloads
    public fun toLocale(text: String, locale: Locale = Locale.getDefault()): String {
        val symbols = DecimalFormatSymbols.getInstance(locale)
        return Dms.toSeparators(text, symbols.decimalSeparator, symbols.groupingSeparator)
    }
}
