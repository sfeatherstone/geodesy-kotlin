package geodesy

import geodesy.CompassPrecision.CARDINAL
import geodesy.CompassPrecision.INTERCARDINAL
import geodesy.CompassPrecision.SECONDARY_INTERCARDINAL
import org.junit.jupiter.api.TestFactory
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class DmsTest {
    @TestFactory
    fun `0°`() = cases {
        "parse 0.0°" { assertEquals(0.0, Dms.parse("0.0°")) }
        "output 000.0000°" { assertEquals("000.0000°", toDms(0.0)) }
        "parse 0°" { assertEquals(0.0, Dms.parse("0°")) }
        "output 000°" { assertEquals("000°", toDms(0.0, D, 0)) }
        "parse 000 00 00 " { assertEquals(0.0, Dms.parse("000 00 00 ")) }
        "parse 000°00′00″" { assertEquals(0.0, Dms.parse("000°00′00″")) }
        "output 000°00′00″" { assertEquals("000°00′00″", toDms(0.0, DMS)) }
        "parse 000°00′00.0″" { assertEquals(0.0, Dms.parse("000°00′00.0″")) }
        "output 000°00′00.00″" { assertEquals("000°00′00.00″", toDms(0.0, DMS, 2)) }
    }

    @TestFactory
    fun `parse variations`() = cases {
        val variations = listOf(
            "45.76260",
            "45.76260 ",
            "45.76260°",
            "45°45.756′",
            "45° 45.756′",
            "45 45.756",
            "45°45′45.36″",
            "45º45'45.36\"",
            "45°45’45.36”",
            "45 45 45.36 ",
            "45° 45′ 45.36″",
            "45º 45' 45.36\"",
            "45° 45’ 45.36”",
        )
        for (v in variations) {
            "parse dms variations v = ‘$v’" { assertEquals(45.76260, Dms.parse(v)) }
            "parse dms variations v = ‘-$v’" { assertEquals(-45.76260, Dms.parse("-$v")) }
            for ((direction, expected) in listOf("N" to 45.76260, "S" to -45.76260, "E" to 45.76260, "W" to -45.76260)) {
                "parse dms variations v = ‘$v$direction'" { assertEquals(expected, Dms.parse("$v$direction")) }
                "parse dms variations v = ‘$v $direction'" { assertEquals(expected, Dms.parse("$v $direction")) }
            }
        }
        "parse dms variations ws before+after" { assertEquals(45.76260, Dms.parse(" 45°45′45.36″ ")) }
    }

    @TestFactory
    fun `parse out-of-range (should be normalised externally)`() = cases {
        "parse 185" { assertEquals(185.0, Dms.parse("185")) }
        "parse 365" { assertEquals(365.0, Dms.parse("365")) }
        "parse -185" { assertEquals(-185.0, Dms.parse("-185")) }
        "parse -365" { assertEquals(-365.0, Dms.parse("-365")) }
    }

    @TestFactory
    fun `output variations`() = cases {
        "output dms " { assertEquals("009.1525°", toDms(9.1525)) }
        "output dms d" { assertEquals("009.1525°", toDms(9.1525, D)) }
        "output dms dm" { assertEquals("009°09.15′", toDms(9.1525, DM)) }
        "output dms dms" { assertEquals("009°09′09″", toDms(9.1525, DMS)) }
        "output dms dm,6" { assertEquals("009.152500°", toDms(9.1525, D, 6)) }
        "output dms dm,4" { assertEquals("009°09.1500′", toDms(9.1525, DM, 4)) }
        "output dms dms,2" { assertEquals("009°09′09.00″", toDms(9.1525, DMS, 2)) }
    }

    @TestFactory
    fun `compass points`() = cases {
        "1 -> N " { assertEquals("N", Dms.compassPoint(1.0)) }
        "0 -> N " { assertEquals("N", Dms.compassPoint(0.0)) }
        "-1 -> N " { assertEquals("N", Dms.compassPoint(-1.0)) }
        "359 -> N " { assertEquals("N", Dms.compassPoint(359.0)) }
        "24 -> NNE " { assertEquals("NNE", Dms.compassPoint(24.0)) }
        "24:1 -> N " { assertEquals("N", Dms.compassPoint(24.0, CARDINAL)) }
        "24:2 -> NE " { assertEquals("NE", Dms.compassPoint(24.0, INTERCARDINAL)) }
        "24:3 -> NNE " { assertEquals("NNE", Dms.compassPoint(24.0, SECONDARY_INTERCARDINAL)) }
        "226 -> SW " { assertEquals("SW", Dms.compassPoint(226.0)) }
        "226:1 -> W " { assertEquals("W", Dms.compassPoint(226.0, CARDINAL)) }
        "226:2 -> SW " { assertEquals("SW", Dms.compassPoint(226.0, INTERCARDINAL)) }
        "226:3 -> SW " { assertEquals("SW", Dms.compassPoint(226.0, SECONDARY_INTERCARDINAL)) }
        "237 -> WSW " { assertEquals("WSW", Dms.compassPoint(237.0)) }
        "237:1 -> W " { assertEquals("W", Dms.compassPoint(237.0, CARDINAL)) }
        "237:2 -> SW " { assertEquals("SW", Dms.compassPoint(237.0, INTERCARDINAL)) }
        "237:3 -> WSW " { assertEquals("WSW", Dms.compassPoint(237.0, SECONDARY_INTERCARDINAL)) }
    }

    @TestFactory
    fun misc() = cases {
        "toLat num" { assertEquals("51°12′00″N", toLat(51.2, DMS)) }
        "toLat rnd-up" { assertEquals("51°12.00′N", toLat(51.19999999999999, DM)) }
        "toLat rnd-up" { assertEquals("51°12′00″N", toLat(51.19999999999999, DMS)) }
        "toLat wrapped south" { assertEquals("45°S", toLat(225.0, D, 0)) }
        "toLat wrapped north" { assertEquals("45°N", toLat(-225.0, D, 0)) }
        "toLon wrapped west" { assertEquals("170°W", toLon(190.0, D, 0)) }
        "toLon wrapped east" { assertEquals("170°E", toLon(-190.0, D, 0)) }
        "toLon num" { assertEquals("000°19′48″E", toLon(0.33, DMS)) }
        "toDMS rnd-up" { assertEquals("052.0000°", toDms(51.99999999999999, D)) }
        "toDMS rnd-up" { assertEquals("052°00.00′", toDms(51.99999999999999, DM)) }
        "toDMS rnd-up" { assertEquals("052°00′00″", toDms(51.99999999999999, DMS)) }
        "toDMS rnd-up" { assertEquals("051.2000°", toDms(51.19999999999999, D)) }
        "toDMS rnd-up" { assertEquals("051°12.00′", toDms(51.19999999999999, DM)) }
        "toDMS rnd-up" { assertEquals("051°12′00″", toDms(51.19999999999999, DMS)) }
        "toBrng num" { assertEquals("001.0000°", toBrng(1.0)) }
        "toLocale" { assertEquals("123,456.789", DmsLocale.toLocale("123,456.789", Locale.UK)) }
        "fromLocale" { assertEquals("51°28′40.12″N", DmsLocale.fromLocale("51°28′40.12″N", Locale.UK)) }
        "fromLocale" { assertEquals("51°28′40.12″N, 000°00′05.31″W", DmsLocale.fromLocale("51°28′40.12″N, 000°00′05.31″W", Locale.UK)) }
    }

    @TestFactory
    fun `parse failures`() = cases {
        "parse 0 0 0 0" { assertNull(Dms.parseOrNull("0 0 0 0")) }
        "parse str" { assertNull(Dms.parseOrNull("xxx")) }
        "parse \"\"" { assertNull(Dms.parseOrNull("")) }
    }

    @TestFactory
    fun `convert failures`() = cases {
        "output ∞" { assertFailsWith<IllegalArgumentException> { toDms(Double.POSITIVE_INFINITY) } }
    }

    @TestFactory
    fun wrap360() = cases {
        "-450°" { assertEquals(270.0, Dms.wrap360(-450.0)) }
        "-405°" { assertEquals(315.0, Dms.wrap360(-405.0)) }
        "-360°" { assertEquals(0.0, Dms.wrap360(-360.0)) }
        "-315°" { assertEquals(45.0, Dms.wrap360(-315.0)) }
        "-270°" { assertEquals(90.0, Dms.wrap360(-270.0)) }
        "-225°" { assertEquals(135.0, Dms.wrap360(-225.0)) }
        "-180°" { assertEquals(180.0, Dms.wrap360(-180.0)) }
        "-135°" { assertEquals(225.0, Dms.wrap360(-135.0)) }
        " -90°" { assertEquals(270.0, Dms.wrap360(-90.0)) }
        " -45°" { assertEquals(315.0, Dms.wrap360(-45.0)) }
        "   0°" { assertEquals(0.0, Dms.wrap360(0.0)) }
        "  45°" { assertEquals(45.0, Dms.wrap360(45.0)) }
        "  90°" { assertEquals(90.0, Dms.wrap360(90.0)) }
        " 135°" { assertEquals(135.0, Dms.wrap360(135.0)) }
        " 180°" { assertEquals(180.0, Dms.wrap360(180.0)) }
        " 225°" { assertEquals(225.0, Dms.wrap360(225.0)) }
        " 270°" { assertEquals(270.0, Dms.wrap360(270.0)) }
        " 315°" { assertEquals(315.0, Dms.wrap360(315.0)) }
        " 360°" { assertEquals(0.0, Dms.wrap360(360.0)) }
        " 405°" { assertEquals(45.0, Dms.wrap360(405.0)) }
        " 450°" { assertEquals(90.0, Dms.wrap360(450.0)) }
    }

    @TestFactory
    fun wrap180() = cases {
        "-450°" { assertEquals(-90.0, Dms.wrap180(-450.0)) }
        "-405°" { assertEquals(-45.0, Dms.wrap180(-405.0)) }
        "-360°" { assertEquals(0.0, Dms.wrap180(-360.0)) }
        "-315°" { assertEquals(45.0, Dms.wrap180(-315.0)) }
        "-270°" { assertEquals(90.0, Dms.wrap180(-270.0)) }
        "-225°" { assertEquals(135.0, Dms.wrap180(-225.0)) }
        "-180°" { assertEquals(-180.0, Dms.wrap180(-180.0)) }
        "-135°" { assertEquals(-135.0, Dms.wrap180(-135.0)) }
        " -90°" { assertEquals(-90.0, Dms.wrap180(-90.0)) }
        " -45°" { assertEquals(-45.0, Dms.wrap180(-45.0)) }
        "   0°" { assertEquals(0.0, Dms.wrap180(0.0)) }
        "  45°" { assertEquals(45.0, Dms.wrap180(45.0)) }
        "  90°" { assertEquals(90.0, Dms.wrap180(90.0)) }
        " 135°" { assertEquals(135.0, Dms.wrap180(135.0)) }
        " 180°" { assertEquals(180.0, Dms.wrap180(180.0)) }
        " 225°" { assertEquals(-135.0, Dms.wrap180(225.0)) }
        " 270°" { assertEquals(-90.0, Dms.wrap180(270.0)) }
        " 315°" { assertEquals(-45.0, Dms.wrap180(315.0)) }
        " 360°" { assertEquals(0.0, Dms.wrap180(360.0)) }
        " 405°" { assertEquals(45.0, Dms.wrap180(405.0)) }
        " 450°" { assertEquals(90.0, Dms.wrap180(450.0)) }
    }

    @TestFactory
    fun wrap90() = cases {
        "-450°" { assertEquals(-90.0, Dms.wrap90(-450.0)) }
        "-405°" { assertEquals(-45.0, Dms.wrap90(-405.0)) }
        "-360°" { assertEquals(0.0, Dms.wrap90(-360.0)) }
        "-315°" { assertEquals(45.0, Dms.wrap90(-315.0)) }
        "-270°" { assertEquals(90.0, Dms.wrap90(-270.0)) }
        "-225°" { assertEquals(45.0, Dms.wrap90(-225.0)) }
        "-180°" { assertEquals(0.0, Dms.wrap90(-180.0)) }
        "-135°" { assertEquals(-45.0, Dms.wrap90(-135.0)) }
        " -90°" { assertEquals(-90.0, Dms.wrap90(-90.0)) }
        " -45°" { assertEquals(-45.0, Dms.wrap90(-45.0)) }
        "   0°" { assertEquals(0.0, Dms.wrap90(0.0)) }
        "  45°" { assertEquals(45.0, Dms.wrap90(45.0)) }
        "  90°" { assertEquals(90.0, Dms.wrap90(90.0)) }
        " 135°" { assertEquals(45.0, Dms.wrap90(135.0)) }
        " 180°" { assertEquals(0.0, Dms.wrap90(180.0)) }
        " 225°" { assertEquals(-45.0, Dms.wrap90(225.0)) }
        " 270°" { assertEquals(-90.0, Dms.wrap90(270.0)) }
        " 315°" { assertEquals(-45.0, Dms.wrap90(315.0)) }
        " 360°" { assertEquals(0.0, Dms.wrap90(360.0)) }
        " 405°" { assertEquals(45.0, Dms.wrap90(405.0)) }
        " 450°" { assertEquals(90.0, Dms.wrap90(450.0)) }
    }

    @TestFactory
    fun `Kotlin additions`() = cases {
        val narrowSpace = "\u202f"
        "default separator" {
            assertEquals("051°${narrowSpace}28′${narrowSpace}40″", Dms.format(51.4779, DMS))
            assertEquals("51.4779°${narrowSpace}N", Dms.formatLatitude(51.4779))
            assertEquals("000.0015°${narrowSpace}W", Dms.formatLongitude(-0.0015))
        }
        "output is parsed back" { assertEquals(-51.5, Dms.parse(Dms.formatLatitude(-51.5, DMS))) }
        "parse throws" { assertFailsWith<IllegalArgumentException> { Dms.parse("xxx") } }
        for (junk in listOf("x45", "1,5", "NaN", "--5", "°", "N", "1.2.3")) {
            "parse ‘$junk’" { assertNull(Dms.parseOrNull(junk)) }
        }
        "any separators are accepted" { assertEquals(45.5, Dms.parse("45 deg 30 min")) }
        "exponent" { assertEquals(-0.0012, Dms.parse("-1.2e-3")) }
        "minutes round up" { assertEquals("010°00.00′", toDms(9.99999, DM)) }
        "seconds round up" { assertEquals("009°10′00″", toDms(9.16666, DMS)) }
        "bearing rounds up to north" {
            assertEquals("000.0000°", toBrng(359.99999))
            assertEquals("000°00′00″", toBrng(359.99999, DMS))
        }
        "bearing with decimals .360" { assertEquals("123.360°", toBrng(123.36, D, 3)) }
        "bearing normalised" { assertEquals("350.0000°", toBrng(-10.0)) }
        "negative decimals" { assertFailsWith<IllegalArgumentException> { toDms(1.0, D, -1) } }
        "compass point of NaN" { assertFailsWith<IllegalArgumentException> { Dms.compassPoint(Double.NaN) } }
        "all compass points" {
            val expected = "N NNE NE ENE E ESE SE SSE S SSW SW WSW W WNW NW NNW".split(' ')
            assertEquals(expected, List(16) { Dms.compassPoint(it * 22.5) })
        }
        "German locale" {
            assertEquals("51°28′40,12″N, 0°0′5,31″W", DmsLocale.toLocale("51°28′40.12″N, 0°0′5.31″W", Locale.GERMANY))
            assertEquals("51°28′40.12″N, 0°0′5.31″W", DmsLocale.fromLocale("51°28′40,12″N, 0°0′5,31″W", Locale.GERMANY))
            assertEquals("123.456,789", DmsLocale.toLocale("123,456.789", Locale.GERMANY))
        }
        "decimal commas" {
            assertEquals("51°28′40,12″N, 0°0′5,31″W", Dms.toSeparators("51°28′40.12″N, 0°0′5.31″W", ',', '.'))
            assertEquals("51°28′40.12″N, 0°0′5.31″W", Dms.fromSeparators("51°28′40,12″N, 0°0′5,31″W", ',', '.'))
            assertEquals("1.234.567,8", Dms.toSeparators("1,234,567.8", ',', '.'))
            assertEquals("1,234,567.8", Dms.fromSeparators("1.234.567,8", ',', '.'))
        }
    }
}
