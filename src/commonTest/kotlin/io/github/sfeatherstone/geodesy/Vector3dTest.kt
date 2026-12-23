package io.github.sfeatherstone.geodesy

import io.github.sfeatherstone.geodesy.internal.toDegrees
import io.github.sfeatherstone.geodesy.internal.toFixed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

class Vector3dTest {
    @Test
    fun examples() = cases {
        "Constructor" {
            val (x, y, z) = Vector3d(0.267, 0.535, 0.802)
            assertEquals(listOf(0.267, 0.535, 0.802), listOf(x, y, z))
        }
    }

    @Test
    fun methods() = cases {
        val v123 = Vector3d(1.0, 2.0, 3.0)
        val v321 = Vector3d(3.0, 2.0, 1.0)
        "plus" { assertEquals(Vector3d(4.0, 4.0, 4.0), v123 + v321) }
        "minus" { assertEquals(Vector3d(-2.0, 0.0, 2.0), v123 - v321) }
        "times" { assertEquals(Vector3d(2.0, 4.0, 6.0), v123 * 2.0) }
        "dividedBy" { assertEquals(Vector3d(0.5, 1.0, 1.5), v123 / 2.0) }
        "dot" { assertEquals(10.0, v123 dot v321) }
        "cross" { assertEquals(Vector3d(-4.0, 8.0, -4.0), v123 cross v321) }
        "negate" { assertEquals(Vector3d(-1.0, -2.0, -3.0), -v123) }
        "length" { assertEquals(3.7416573867739413, v123.length) }
        "unit" { assertEquals("[0.267,0.535,0.802]", v123.unit().format()) }
        "angleTo" { assertEquals("44.415", v123.angleTo(v321).toDegrees().toFixed(3)) }
        "angleTo +" { assertEquals("44.415", v123.angleTo(v321, v123.cross(v321)).toDegrees().toFixed(3)) }
        "angleTo -" { assertEquals("-44.415", v123.angleTo(v321, v321.cross(v123)).toDegrees().toFixed(3)) }
        "angleTo 0" { assertEquals("44.415", v123.angleTo(v321, v123).toDegrees().toFixed(3)) }
        "rotateAround" { assertEquals("[-0.535,0.267,0.802]", v123.rotateAround(Vector3d(0.0, 0.0, 1.0), 90.0).format()) }
        "toString" { assertEquals("[1.000,2.000,3.000]", v123.format()) }
        "toString" { assertEquals("[1.000000,2.000000,3.000000]", v123.format(6)) }
    }

    @Test
    fun `Kotlin additions`() = cases {
        val v = Vector3d(1.0, 2.0, 3.0)
        "scalar on the left" { assertEquals(v * 2.0, 2.0 * v) }
        "unit of zero vector" { assertEquals(Vector3d(0.0, 0.0, 0.0), Vector3d(0.0, 0.0, 0.0).unit()) }
        "unit of unit vector is unchanged" { assertEquals(Vector3d(0.0, 1.0, 0.0), Vector3d(0.0, 1.0, 0.0).unit()) }
        "equality and hash code" {
            assertEquals(v, Vector3d(1.0, 2.0, 3.0))
            assertEquals(v.hashCode(), Vector3d(1.0, 2.0, 3.0).hashCode())
            assertNotEquals(v, Vector3d(1.0, 2.0, 4.0))
        }
        "not a number" { assertFailsWith<IllegalArgumentException> { Vector3d(Double.NaN, 0.0, 0.0) } }
    }
}
