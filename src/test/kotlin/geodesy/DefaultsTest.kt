package geodesy

import geodesy.ellipsoidal.Datum
import geodesy.ellipsoidal.Ellipsoid
import geodesy.ellipsoidal.GeodeticPoint
import geodesy.ellipsoidal.toGeodeticPoint
import org.junit.jupiter.api.TestFactory
import java.util.Locale
import kotlin.test.assertEquals

/** Parameters left to their defaults, where other tests always give them. */
class DefaultsTest {
    @TestFactory
    fun defaults() = cases {
        val default = Locale.getDefault()
        "Dms.format" { assertEquals("051.4779°", Dms.format(51.4779)) }
        "Dms.formatLongitude" { assertEquals("000.0015°\u202fW", Dms.formatLongitude(-0.0015)) }
        "Dms.formatBearing" { assertEquals("359.0000°", Dms.formatBearing(-1.0)) }
        "DmsLocale.toLocale" { assertEquals(DmsLocale.toLocale("1,234.5", default), DmsLocale.toLocale("1,234.5")) }
        "DmsLocale.fromLocale" { assertEquals("1,234.5", DmsLocale.fromLocale(DmsLocale.toLocale("1,234.5"))) }
        "LatLon.toGeodeticPoint" {
            assertEquals(GeodeticPoint(51.5, -0.1, 0.0, Datum.WGS84), LatLon(51.5, -0.1).toGeodeticPoint())
        }
        "Datum.TOKYO_JAPAN" { assertEquals(Ellipsoid.BESSEL_1841, Datum.TOKYO_JAPAN.ellipsoid) }
    }
}
