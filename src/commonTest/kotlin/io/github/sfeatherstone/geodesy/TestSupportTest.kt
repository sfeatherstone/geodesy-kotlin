package io.github.sfeatherstone.geodesy

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

/** Checks [cases], as nearly all of the other tests rely on it to report failures. */
class TestSupportTest {
    @Test
    fun `cases reports every failure and runs the rest`() {
        val ran = mutableListOf<String>()
        val error = assertFailsWith<AssertionError> {
            cases {
                "first" {
                    ran += "first"
                    assertEquals(1, 2)
                }
                "second" { ran += "second" }
                "third" {
                    ran += "third"
                    error("broken")
                }
            }
        }
        assertEquals(listOf("first", "second", "third"), ran)
        val message = error.message!!
        assertContains(message, "2 of 3 cases failed")
        assertContains(message, "‘first’")
        assertContains(message, "‘third’: broken")
        assertFalse("‘second’" in message)
    }

    @Test
    fun `cases must not be empty`() {
        assertFailsWith<AssertionError> { cases {} }
    }
}
