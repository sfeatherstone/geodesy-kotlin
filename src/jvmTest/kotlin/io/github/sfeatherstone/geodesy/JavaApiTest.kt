package io.github.sfeatherstone.geodesy

import java.io.File
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Checks that everything public is convenient to use from Java, by looking at the compiled classes.
 * Tests which use the library from Java are in `src/jvmTest/java`.
 */
class JavaApiTest {
    private val root = File(LatLon::class.java.protectionDomain.codeSource.location.toURI())

    private val classes = root.walk().filter { it.extension == "class" }
        .map { Class.forName(it.relativeTo(root).path.removeSuffix(".class").replace(File.separatorChar, '.')) }
        .filter { Modifier.isPublic(it.modifiers) && !it.isSynthetic && it.packageName != "io.github.sfeatherstone.geodesy.internal" }
        .sortedBy { it.name }.toList()

    private val Class<*>.publicMethods
        get() = declaredMethods.filter { Modifier.isPublic(it.modifiers) && !it.isSynthetic && '$' !in it.name }

    private val Method.isStatic get() = Modifier.isStatic(modifiers)

    private fun Class<*>.has(name: String): Boolean = publicMethods.any { it.name == name }

    @Test
    fun `finds the classes`() = assertTrue(classes.size > 25)

    @Test
    fun checks() = cases {
        "optional parameters have overloads" {
            val missing = classes.filter { it.simpleName != "DefaultImpls" }.flatMap { type ->
                val isData = type.has("component1") && type.has("copy")
                // foo$default(receiver?, parameters…, mask, marker)
                val functions = type.declaredMethods.filter { it.isSynthetic && it.name.endsWith("\$default") }
                    .map { it.name.removeSuffix("\$default") to it.parameterTypes.dropLast(2) }
                    .filter { (name) -> type.has(name) && !(isData && name == "copy" && type.simpleName != "GeodeticPoint") }
                    .filterNot { (name, parameters) ->
                        // Kotlin can’t generate overloads for an interface, so there is a Java class for that
                        val declaring = if (type.isInterface) Class.forName("${type.name}s") else type
                        val overloads = declaring.publicMethods.filter { it.name == name }
                        val given = if (overloads.any { it.isStatic }) parameters else parameters.drop(1)
                        overloads.any { it.parameterCount < given.size && it.parameterTypes.toList() == given.take(it.parameterCount) }
                    }
                    .map { (name) -> "${type.name}.$name" }
                val constructors = type.declaredConstructors
                    .filter { it.isSynthetic && it.parameterTypes.takeLast(2).firstOrNull() == Int::class.java }
                    .map { it.parameterTypes.dropLast(2) }
                    .filterNot { given ->
                        type.constructors.any { it.parameterCount < given.size && it.parameterTypes.toList() == given.take(it.parameterCount) }
                    }
                    .map { "new ${type.name}(${it.joinToString { parameter -> parameter.simpleName }})" }
                functions + constructors
            }
            assertEquals("", missing.joinToString("\n"))
        }
        "functions are in classes with sensible names" {
            assertEquals("", classes.filter { it.name.endsWith("Kt") && it.publicMethods.isNotEmpty() }.joinToString("\n") { type -> type.name + type.publicMethods.map { it.name } })
        }
        "nothing needs Companion" {
            val missing = classes.filter { it.simpleName == "Companion" }.flatMap { companion ->
                val outer = companion.enclosingClass
                val constants = outer.fields.filter { Modifier.isStatic(it.modifiers) }.map { "get${it.name}" }
                companion.publicMethods.map { it.name }.distinct()
                    .filterNot { name -> name in constants || outer.publicMethods.any { it.name == name && it.isStatic } }
                    .map { "${outer.name}.$it" }
            }
            assertEquals("", missing.joinToString("\n"))
        }
        "nothing needs INSTANCE" {
            val objects = classes.filter { type -> type.fields.any { it.name == "INSTANCE" } }
            assertEquals("", objects.flatMap { type -> type.publicMethods.filterNot { it.isStatic }.map { "${type.name}.${it.name}" } }.joinToString("\n"))
        }
    }
}
