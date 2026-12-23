package io.github.sfeatherstone.geodesy

import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertTrue

/** Checks that the examples in README.md are the same as in [ReadmeTest], which runs them. */
class ReadmeSourceTest {
    @Test
    fun `every example is checked`() {
        val source = File("src/commonTest/kotlin/io/github/sfeatherstone/geodesy/ReadmeTest.kt").readText()
        val lines = Regex("```kotlin\n(.*?)```", RegexOption.DOT_MATCHES_ALL).findAll(File("README.md").readText())
            .flatMap { it.groupValues[1].lines() }.filter { it.isNotBlank() && !it.startsWith("import ") }.toList()
        assertTrue(lines.size > 20)
        for (line in lines) {
            val (code, result) = line.split(Regex("\\s+// ")).let { it[0] to it.getOrNull(1) }
            assertContains(source, if (result == null) "$code\n" else "example(\"$result\") { $code }\n")
        }
    }
}
