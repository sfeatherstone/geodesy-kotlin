package geodesy.ellipsoidal

import geodesy.D
import geodesy.Vector3d
import geodesy.cases
import geodesy.internal.toFixed
import geodesy.toText
import org.junit.jupiter.api.TestFactory
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class NvectorTest {
    @TestFactory
    fun `@examples GeodeticPoint`() = cases {
        "deltaTo" { assertEquals("[N:-86127,E:-78901,D:1104]", GeodeticPoint(49.66618, 3.45063, 99.0).deltaTo(GeodeticPoint(48.88667, 2.37472, 64.0)).format()) }
        "deltaTo l" { assertEquals("116809.178", GeodeticPoint(49.66618, 3.45063, 99.0).deltaTo(GeodeticPoint(48.88667, 2.37472, 64.0)).length.toFixed(3)) }
        "deltaTo b" { assertEquals("222.493", GeodeticPoint(49.66618, 3.45063, 99.0).deltaTo(GeodeticPoint(48.88667, 2.37472, 64.0)).bearing.toFixed(3)) }
        "deltaTo e" { assertEquals("-0.5416", GeodeticPoint(49.66618, 3.45063, 99.0).deltaTo(GeodeticPoint(48.88667, 2.37472, 64.0)).elevation.toFixed(4)) }
        "destinationPoint" { assertEquals("48.8867°N, 002.3747°E", GeodeticPoint(49.66618, 3.45063, 99.0).destinationPoint(Ned.fromDistanceBearingElevation(116809.178, 222.493, -0.5416)).toText()) }
        "toNvector" { assertEquals("[0.5000,0.5000,0.7071]", GeodeticPoint(45.0, 45.0).toNvector().format(4)) }
    }

    @TestFactory
    fun `@examples Nvector`() = cases {
        "toLatLon" { assertEquals("45.0000°N, 045.0000°E", Nvector(0.5000, 0.5000, 0.707107).toGeodeticPoint().toText()) }
        "toCartesian" { assertEquals("[3194419,3194419,4487349]", Nvector(0.5000, 0.5000, 0.707107).toCartesian().format()) }
        "toString" { assertEquals("[0.500,0.500,0.707]", Nvector(0.5000, 0.5000, 0.7071).format()) }
        "toString" { assertEquals("[0.500002,0.500002,0.707103+1m]", Nvector(0.5000, 0.5000, 0.7071, 1.0).format(6, 0)) }
    }

    @TestFactory
    fun `@examples Cartesian`() = cases {
        "toNvector" { assertEquals("[0.6228,0.0000,0.7824]", Cartesian(3980581.0, 97.0, 4966825.0).toNvector().format(4)) }
    }

    @TestFactory
    fun `@examples Ned`() = cases {
        "constructor" { assertEquals("[N:110569,E:111297,D:1936]", Ned(110569.0, 111297.0, 1936.0).format()) }
        "fromDistanceBearingElevation" { assertEquals("[N:-86127,E:-78901,D:1104]", Ned.fromDistanceBearingElevation(116809.178, 222.493, -0.5416).format()) }
    }

    @TestFactory
    fun `lat lon = cartesian`() = cases {
        "0°N,0°E" { assertEquals("[6378137,0,0]", GeodeticPoint(0.0, 0.0).toCartesian().format()) }
        "0°N,90°E" { assertEquals("[0,6378137,0]", GeodeticPoint(0.0, 90.0).toCartesian().format()) }
        "90°N" { assertEquals("[0,0,6356752]", GeodeticPoint(90.0, 0.0).toCartesian().format()) }
        "45°N,45°E" { assertEquals("[3194419,3194419,4487348]", GeodeticPoint(45.0, 45.0).toCartesian().format()) }
        "-45°N,-45°E" { assertEquals("[3194419,-3194419,-4487348]", GeodeticPoint(-45.0, -45.0).toCartesian().format()) }
    }

    @TestFactory
    fun `cartesian = lat lon`() = cases {
        "0°N,0°E" { assertEquals("00.0000°N, 000.0000°E", GeodeticPoint(0.0, 0.0).toCartesian().toGeodeticPoint().toText()) }
        "0°N,90°E" { assertEquals("00.0000°N, 090.0000°E", GeodeticPoint(0.0, 90.0).toCartesian().toGeodeticPoint().toText()) }
        "90°N" { assertEquals("90.0000°N, 000.0000°E", GeodeticPoint(90.0, 0.0).toCartesian().toGeodeticPoint().toText()) }
        "45°N,45°E" { assertEquals("45.0000°N, 045.0000°E", GeodeticPoint(45.0, 45.0).toCartesian().toGeodeticPoint().toText()) }
        "-45°N,-45°E" { assertEquals("45.0000°S, 045.0000°W", GeodeticPoint(-45.0, -45.0).toCartesian().toGeodeticPoint().toText()) }
    }

    @TestFactory
    fun `lat lon = n-vector`() = cases {
        "0°N,0°E" { assertEquals("[1.000,0.000,0.000]", GeodeticPoint(0.0, 0.0).toNvector().format()) }
        "0°N,90°E" { assertEquals("[0.000,1.000,0.000]", GeodeticPoint(0.0, 90.0).toNvector().format()) }
        "90°N" { assertEquals("[0.000,0.000,1.000]", GeodeticPoint(90.0, 0.0).toNvector().format()) }
        "45°N,45°E" { assertEquals("[0.500,0.500,0.707]", GeodeticPoint(45.0, 45.0).toNvector().format()) }
        "-45°N,-45°E" { assertEquals("[0.500,-0.500,-0.707]", GeodeticPoint(-45.0, -45.0).toNvector().format()) }
    }

    @TestFactory
    fun `n-vector = lat lon`() = cases {
        "0°N,0°E" { assertEquals("00.0000°N, 000.0000°E", GeodeticPoint(0.0, 0.0).toNvector().toGeodeticPoint().toText()) }
        "0°N,90°E" { assertEquals("00.0000°N, 090.0000°E", GeodeticPoint(0.0, 90.0).toNvector().toGeodeticPoint().toText()) }
        "90°N" { assertEquals("90.0000°N, 000.0000°E", GeodeticPoint(90.0, 0.0).toNvector().toGeodeticPoint().toText()) }
        "45°N,45°E" { assertEquals("45.0000°N, 045.0000°E", GeodeticPoint(45.0, 45.0).toNvector().toGeodeticPoint().toText()) }
        "-45°N,-45°E" { assertEquals("45.0000°S, 045.0000°W", GeodeticPoint(-45.0, -45.0).toNvector().toGeodeticPoint().toText()) }
    }

    @TestFactory
    fun `n-vector = cartesian`() = cases {
        "0°N,0°E" { assertEquals("[6378137,0,0]", GeodeticPoint(0.0, 0.0).toNvector().toCartesian().format()) }
        "0°N,90°E" { assertEquals("[0,6378137,0]", GeodeticPoint(0.0, 90.0).toNvector().toCartesian().format()) }
        "90°N" { assertEquals("[0,0,6356752]", GeodeticPoint(90.0, 0.0).toNvector().toCartesian().format()) }
        "45°N,45°E" { assertEquals("[3194419,3194419,4487348]", GeodeticPoint(45.0, 45.0).toNvector().toCartesian().format()) }
        "-45°N,-45°E" { assertEquals("[3194419,-3194419,-4487348]", GeodeticPoint(-45.0, -45.0).toNvector().toCartesian().format()) }
    }

    @TestFactory
    fun `cartesian = n-vector`() = cases {
        "0°N,0°E" { assertEquals("[1.000,0.000,0.000]", GeodeticPoint(0.0, 0.0).toCartesian().toNvector().format()) }
        "0°N,90°E" { assertEquals("[0.000,1.000,0.000]", GeodeticPoint(0.0, 90.0).toCartesian().toNvector().format()) }
        "90°N" { assertEquals("[0.000,0.000,1.000]", GeodeticPoint(90.0, 0.0).toCartesian().toNvector().format()) }
        "45°N,45°E" { assertEquals("[0.500,0.500,0.707]", GeodeticPoint(45.0, 45.0).toCartesian().toNvector().format()) }
        "-45°N,-45°E" { assertEquals("[0.500,-0.500,-0.707]", GeodeticPoint(-45.0, -45.0).toCartesian().toNvector().format()) }
    }

    @TestFactory
    fun cartesian() = cases {
        "0°N,0°E" { assertEquals("[6378137,0,0]", Nvector(1.0, 0.0, 0.0).toCartesian().format()) }
        "0°N,90°E" { assertEquals("[0,6378137,0]", Nvector(0.0, 1.0, 0.0).toCartesian().format()) }
        "90°N" { assertEquals("[0,0,6356752]", Nvector(0.0, 0.0, 1.0).toCartesian().format()) }
        "0°N,0°E @100m" { assertEquals("[6378237,0,0]", Nvector(1.0, 0.0, 0.0, 100.0).toCartesian().format()) }
        "0°N,90°E @100m" { assertEquals("[0,6378237,0]", Nvector(0.0, 1.0, 0.0, 100.0).toCartesian().format()) }
        "90°N @100m" { assertEquals("[0,0,6356852]", Nvector(0.0, 0.0, 1.0, 100.0).toCartesian().format()) }
        "45°N,45°E" { assertEquals("[3194434,3194434,4487327]", Nvector(0.5, 0.5, 0.7071).toCartesian().format()) }
        "45°N,45°E @100m" { assertEquals("[3194484,3194484,4487398]", Nvector(0.5, 0.5, 0.7071, 100.0).toCartesian().format()) }
    }

    @TestFactory
    fun `string formats`() = cases {
        "default" { assertEquals("[1.000,0.000,0.000]", Nvector(1.0, 0.0, 0.0).format()) }
        "dp=2" { assertEquals("[1.00,0.00,0.00]", Nvector(1.0, 0.0, 0.0).format(2)) }
        "dp=2,2" { assertEquals("[1.00,0.00,0.00+0.00m]", Nvector(1.0, 0.0, 0.0).format(2, 2)) }
        "h+ve" { assertEquals("[1.000,0.000,0.000+1.00m]", Nvector(1.0, 0.0, 0.0, 1.0).format(3, 2)) }
        "h-ve" { assertEquals("[1.000,0.000,0.000-1.00m]", Nvector(1.0, 0.0, 0.0, -1.0).format(3, 2)) }
    }

    @TestFactory
    fun deltaTo() = cases {
        "0°N,0°E -> 1°N,1°E" { assertEquals("[N:110569,E:111297,D:1936]", GeodeticPoint(0.0, 0.0).deltaTo(GeodeticPoint(1.0, 1.0)).format()) }
        "0°N,0°E -> 10°N,1°E" { assertEquals("[N:1100249,E:109634,D:97221]", GeodeticPoint(0.0, 0.0).deltaTo(GeodeticPoint(10.0, 1.0)).format()) }
        "0°N,0°E -> 1°N,10°E" { assertEquals("[N:110569,E:1107384,D:97848]", GeodeticPoint(0.0, 0.0).deltaTo(GeodeticPoint(1.0, 10.0)).format()) }

        "30°N,0°E -> 31°N,1°E" { assertEquals("[N:111272,E:95499,D:1689]", GeodeticPoint(30.0, 0.0).deltaTo(GeodeticPoint(31.0, 1.0)).format()) }
        "30°N,0°E -> 40°N,1°E" { assertEquals("[N:1104162,E:85390,D:97241]", GeodeticPoint(30.0, 0.0).deltaTo(GeodeticPoint(40.0, 1.0)).format()) }
        "30°N,0°E -> 31°N,10°E" { assertEquals("[N:152421,E:950201,D:72962]", GeodeticPoint(30.0, 0.0).deltaTo(GeodeticPoint(31.0, 10.0)).format()) }

        "0°N,30°E -> 1°N,31°E" { assertEquals("[N:110569,E:111297,D:1936]", GeodeticPoint(0.0, 30.0).deltaTo(GeodeticPoint(1.0, 31.0)).format()) }
        "0°N,30°E -> 10°N,31°E" { assertEquals("[N:1100249,E:109634,D:97221]", GeodeticPoint(0.0, 30.0).deltaTo(GeodeticPoint(10.0, 31.0)).format()) }
        "0°N,30°E -> 1°N,40°E" { assertEquals("[N:110569,E:1107384,D:97848]", GeodeticPoint(0.0, 30.0).deltaTo(GeodeticPoint(1.0, 40.0)).format()) }

        "30°N,30°E -> 31°N,31°E" { assertEquals("[N:111272,E:95499,D:1689]", GeodeticPoint(30.0, 30.0).deltaTo(GeodeticPoint(31.0, 31.0)).format()) }
        "30°N,30°E -> 40°N,31°E" { assertEquals("[N:1104162,E:85390,D:97241]", GeodeticPoint(30.0, 30.0).deltaTo(GeodeticPoint(40.0, 31.0)).format()) }
        "30°N,30°E -> 31°N,40°E" { assertEquals("[N:152421,E:950201,D:72962]", GeodeticPoint(30.0, 30.0).deltaTo(GeodeticPoint(31.0, 40.0)).format()) }

        "89°N,0°E -> 90°N,0°E" { assertEquals("[N:111688,E:0,D:975]", GeodeticPoint(89.0, 0.0).deltaTo(GeodeticPoint(90.0, 0.0)).format()) }
        "90°N,0°E -> 89°N,0°E" { assertEquals("[N:-111688,E:0,D:975]", GeodeticPoint(90.0, 0.0).deltaTo(GeodeticPoint(89.0, 0.0)).format()) }

        "0°N,0°E -> 45°N,45°E" { assertEquals("[N:4487348,E:3194419,D:3183718]", GeodeticPoint(0.0, 0.0).deltaTo(GeodeticPoint(45.0, 45.0)).format()) }

        val a = GeodeticPoint(49.66618, 3.45063)
        val b = GeodeticPoint(48.88667, 2.37472)
        val δ = a.deltaTo(b)
        "example delta" { assertEquals("[N:-86126,E:-78900,D:1069]", δ.format()) }
        "example dist" { assertEquals("116807.681", δ.length.toFixed(3)) }
        "example brng" { assertEquals("222.493", δ.bearing.toFixed(3)) }
        "example elev" { assertEquals("-0.5245", δ.elevation.toFixed(4)) }

        "from delta" { assertEquals("[N:-86126,E:-78900,D:1069]", Ned.fromDistanceBearingElevation(δ.length, δ.bearing, δ.elevation).format()) }
    }

    @TestFactory
    fun destinationPoint() = cases {
        "0°N,0°E -> 1°N,1°E" { assertEquals("01.0000°N, 001.0000°E", GeodeticPoint(0.0, 0.0).destinationPoint(Ned(110569.0, 111297.0, 1936.0)).toText()) }
        "0°N,0°E -> 10°N,1°E" { assertEquals("10.0000°N, 001.0000°E", GeodeticPoint(0.0, 0.0).destinationPoint(Ned(1100249.0, 109634.0, 97221.0)).toText()) }
        "0°N,0°E -> 1°N,10°E" { assertEquals("01.0000°N, 010.0000°E", GeodeticPoint(0.0, 0.0).destinationPoint(Ned(110569.0, 1107384.0, 97848.0)).toText()) }

        "30°N,0°E -> 31°N,1°E" { assertEquals("31.0000°N, 001.0000°E", GeodeticPoint(30.0, 0.0).destinationPoint(Ned(111272.0, 95499.0, 1689.0)).toText()) }
        "30°N,0°E -> 40°N,1°E" { assertEquals("40.0000°N, 001.0000°E", GeodeticPoint(30.0, 0.0).destinationPoint(Ned(1104162.0, 85390.0, 97241.0)).toText()) }
        "30°N,0°E -> 31°N,10°E" { assertEquals("31.0000°N, 010.0000°E", GeodeticPoint(30.0, 0.0).destinationPoint(Ned(152421.0, 950201.0, 72962.0)).toText()) }

        "0°N,30°E -> 1°N,31°E" { assertEquals("01.0000°N, 031.0000°E", GeodeticPoint(0.0, 30.0).destinationPoint(Ned(110569.0, 111297.0, 1936.0)).toText()) }
        "0°N,30°E -> 10°N,31°E" { assertEquals("10.0000°N, 031.0000°E", GeodeticPoint(0.0, 30.0).destinationPoint(Ned(1100249.0, 109634.0, 97221.0)).toText()) }
        "0°N,30°E -> 1°N,40°E" { assertEquals("01.0000°N, 040.0000°E", GeodeticPoint(0.0, 30.0).destinationPoint(Ned(110569.0, 1107384.0, 97848.0)).toText()) }

        "30°N,30°E -> 31°N,31°E" { assertEquals("31.0000°N, 031.0000°E", GeodeticPoint(30.0, 30.0).destinationPoint(Ned(111272.0, 95499.0, 1689.0)).toText()) }
        "30°N,30°E -> 40°N,31°E" { assertEquals("40.0000°N, 031.0000°E", GeodeticPoint(30.0, 30.0).destinationPoint(Ned(1104162.0, 85390.0, 97241.0)).toText()) }
        "30°N,30°E -> 31°N,40°E" { assertEquals("31.0000°N, 040.0000°E", GeodeticPoint(30.0, 30.0).destinationPoint(Ned(152421.0, 950201.0, 72962.0)).toText()) }

        "89°N,0°E -> 90°N,0°E" { assertEquals("90.0000°N, 000.0000°E", GeodeticPoint(89.0, 0.0).destinationPoint(Ned(111688.0, 0.0, 975.0)).toText()) }
        "90°N,0°E -> 89°N,0°E" { assertEquals("89.0000°N, 000.0000°E", GeodeticPoint(90.0, 0.0).destinationPoint(Ned(-111688.0, 0.0, 975.0)).toText()) }

        "0°N,0°E -> 45°N,45°E" { assertEquals("45.0000°N, 045.0000°E", GeodeticPoint(0.0, 0.0).destinationPoint(Ned(4487348.0, 3194419.0, 3183718.0)).toText()) }
    }

    @TestFactory
    fun `Example 1 A and B to delta`() = cases {
        val a = GeodeticPoint(1.0, 2.0, 3.0) // defaults to WGS-84
        val b = GeodeticPoint(4.0, 5.0, 6.0)
        val delta = a.deltaTo(b)   // [N:331730.863,E:332998.501,D:17398.304]
        val dist = delta.length // 470357.384 m
        val brng = delta.bearing   // 45.109°
        val elev = delta.elevation // -2.1198°
        "dist" { assertEquals("[N:331730.863,E:332998.501,D:17398.304]", delta.format(3)) }
        "dist" { assertEquals("470357.384", dist.toFixed(3)) }
        "brng" { assertEquals("45.109", brng.toFixed(3)) }
        "elev" { assertEquals("-2.1198", elev.toFixed(4)) }
    }

    @TestFactory
    fun `Example 3 ECEF-vector to geodetic latitude`() = cases {
        val c = Cartesian(0.9 * 6371000.0, -1.0 * 6371000.0, 1.1 * 6371000.0)
        val p = c.toGeodeticPoint() // 39.379°N, 048.013°W +4702059.834m
        "p" { assertEquals("39.379°N, 048.013°W +4702059.834m", p.toText(D, 3, 3)) }
    }

    @TestFactory
    fun `Example 4 Geodetic latitude to ECEF-vector`() = cases {
        val p = GeodeticPoint(1.0, 2.0, 3.0)
        val c = p.toCartesian() // [6373290.277,222560.201,110568.827]
        "c" { assertEquals("[6373290.277,222560.201,110568.827]", c.format(3)) }
    }

    @TestFactory
    fun `value semantics`() = cases {
        val v = Nvector(0.5, 0.5, 0.707107, 10.0, Datum.OSGB36)
        "normalised" { assertEquals(1.0, Nvector(1.0, 2.0, 3.0).vector.length, 1e-15) }
        "zero length" { assertFailsWith<IllegalArgumentException> { Nvector(0.0, 0.0, 0.0) } }
        "height not finite" { assertFailsWith<IllegalArgumentException> { Nvector(1.0, 0.0, 0.0, Double.NaN) } }
        "equal" {
            assertEquals(v, Nvector(0.5, 0.5, 0.707107, 10.0, Datum.OSGB36))
            assertEquals(v.hashCode(), Nvector(0.5, 0.5, 0.707107, 10.0, Datum.OSGB36).hashCode())
        }
        "not equal" {
            assertNotEquals(v, Nvector(0.5, 0.6, 0.707107, 10.0, Datum.OSGB36))
            assertNotEquals(v, Nvector(0.5, 0.5, 0.707107, 11.0, Datum.OSGB36))
            assertNotEquals(v, Nvector(0.5, 0.5, 0.707107, 10.0))
            assertNotEquals<Any>(v, v.vector)
        }
        "toString" { assertEquals("[0.500,0.500,0.707]", v.toString()) }
        "Ned toString" { assertEquals("[N:1,E:2,D:3]", Ned(1.0, 2.0, 3.0).toString()) }
        "no difference" { Ned(0.0, 0.0, 0.0).run { assertEquals(listOf(0.0, 0.0, 0.0), listOf(length, bearing, elevation)) } }
        "straight up" { assertEquals(90.0, Ned(0.0, 0.0, -5.0).elevation) }
        "Ned not finite" { assertFailsWith<IllegalArgumentException> { Ned(0.0, Double.NaN, 0.0) } }
    }

    @Test
    fun `height and datum are kept`() {
        val p = GeodeticPoint(45.0, 45.0, 1000.0, Datum.OSGB36)
        assertEquals(1000.0, p.toNvector().height)
        assertTrue(p.isCloseTo(p.toNvector().toGeodeticPoint()))
        // this uses b where others use a and f; as published for Airy 1830, these differ by 0.24 mm
        assertTrue(p.isCloseTo(p.toNvector().toCartesian().toGeodeticPoint(), toleranceMetres = 3e-4))
        assertTrue(p.isCloseTo(p.toCartesian().toNvector().toGeodeticPoint()))
        assertEquals(Datum.OSGB36, p.destinationPoint(Ned(1.0, 1.0, 1.0)).datum)
    }

    @Test
    fun `there and back`() {
        val random = Random(1)
        fun point() = GeodeticPoint(
            random.nextDouble(-90.0, 90.0),
            random.nextDouble(-180.0, 180.0),
            random.nextDouble(-10_000.0, 100_000.0),
        )
        repeat(2000) {
            val (p, q) = point() to point()
            assertTrue(p.isCloseTo(p.toNvector().toCartesian().toNvector().toGeodeticPoint(), 1e-10, 1e-6), "$p")
            val delta = p.deltaTo(q)
            assertTrue(q.isCloseTo(p.destinationPoint(delta), 1e-10, 1e-6), "$p to $q")
            val same = Ned.fromDistanceBearingElevation(delta.length, delta.bearing, delta.elevation)
            assertEquals(0.0, (Vector3d(delta.north, delta.east, delta.down) - Vector3d(same.north, same.east, same.down)).length, 1e-6)
        }
    }
}
