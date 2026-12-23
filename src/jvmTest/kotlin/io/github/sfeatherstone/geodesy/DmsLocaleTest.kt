package io.github.sfeatherstone.geodesy

import io.github.sfeatherstone.geodesy.reference.loadReference
import kotlinx.serialization.json.jsonPrimitive
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class DmsLocaleTest {
    @Test
    fun locales() = cases {
        "toLocale" { assertEquals("123,456.789", DmsLocale.toLocale("123,456.789", Locale.UK)) }
        "fromLocale" { assertEquals("51°28′40.12″N", DmsLocale.fromLocale("51°28′40.12″N", Locale.UK)) }
        "fromLocale" { assertEquals("51°28′40.12″N, 000°00′05.31″W", DmsLocale.fromLocale("51°28′40.12″N, 000°00′05.31″W", Locale.UK)) }
        "German locale" {
            assertEquals("51°28′40,12″N, 0°0′5,31″W", DmsLocale.toLocale("51°28′40.12″N, 0°0′5.31″W", Locale.GERMANY))
            assertEquals("51°28′40.12″N, 0°0′5.31″W", DmsLocale.fromLocale("51°28′40,12″N, 0°0′5,31″W", Locale.GERMANY))
            assertEquals("123.456,789", DmsLocale.toLocale("123,456.789", Locale.GERMANY))
        }
    }

    @Test
    fun `default locale`() = cases {
        val default = Locale.getDefault()
        "DmsLocale.toLocale" { assertEquals(DmsLocale.toLocale("1,234.5", default), DmsLocale.toLocale("1,234.5")) }
        "DmsLocale.fromLocale" { assertEquals("1,234.5", DmsLocale.fromLocale(DmsLocale.toLocale("1,234.5"))) }
    }

    @Test
    fun `matches JavaScript`() = cases {
        val recorded = loadReference("dms")
        for (function in listOf("toLocale", "fromLocale")) {
            val convert: (String, Locale) -> String = if (function == "toLocale") DmsLocale::toLocale else DmsLocale::fromLocale
            for (case in recorded.getValue(function)) {
                val (text, language) = listOf(case.values.string(0), case.values.string(1))
                "$function $text $language" {
                    assertEquals(case.output.jsonPrimitive.content, convert(text, Locale.forLanguageTag(language)))
                }
            }
        }
    }
}
