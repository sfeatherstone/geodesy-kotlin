package io.github.sfeatherstone.geodesy

import io.github.sfeatherstone.geodesy.ellipsoidal.Datum
import io.github.sfeatherstone.geodesy.ellipsoidal.Ellipsoid
import io.github.sfeatherstone.geodesy.ellipsoidal.GeodeticPoint
import io.github.sfeatherstone.geodesy.ellipsoidal.toGeodeticPoint
import kotlin.test.Test
import kotlin.test.assertEquals

/** Parameters left to their defaults, where other tests always give them. */
class DefaultsTest {
    @Test
    fun defaults() = cases {
        "Dms.format" { assertEquals("051.4779°", Dms.format(51.4779)) }
        "Dms.formatLongitude" { assertEquals("000.0015°\u202fW", Dms.formatLongitude(-0.0015)) }
        "Dms.formatBearing" { assertEquals("359.0000°", Dms.formatBearing(-1.0)) }
        "LatLon.toGeodeticPoint" {
            assertEquals(GeodeticPoint(51.5, -0.1, 0.0, Datum.WGS84), LatLon(51.5, -0.1).toGeodeticPoint())
        }
        "Datum.TOKYO_JAPAN" { assertEquals(Ellipsoid.BESSEL_1841, Datum.TOKYO_JAPAN.ellipsoid) }
    }
}
