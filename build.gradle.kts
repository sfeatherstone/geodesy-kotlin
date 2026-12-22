import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kover)
    alias(libs.plugins.ktlint)
    `java-library`
}

group = "geodesy"
version = "0.1.0"

kotlin {
    explicitApi()
    jvmToolchain(17)
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
        allWarningsAsErrors = true
    }
    // The public API is recorded in api/, and `check` fails if it differs.
    @OptIn(ExperimentalAbiValidation::class)
    abiValidation()
}

java {
    withSourcesJar()
}

ktlint {
    version = libs.versions.ktlint
}

dependencies {
    // The library itself has no dependencies beyond the Kotlin standard library.
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlinx.serialization.json)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
    inputs.files("README.md", "README-java.md") // their examples are tested
}

// ---- comparison data: results recorded from the original JavaScript library

val geodesyJs = providers.gradleProperty("geodesyJs").orElse("../geodesy")

fun Exec.referenceScript(vararg options: String) {
    group = "reference"
    workingDir = projectDir
    commandLine(listOf("node", "reference/generate.mjs", "--source", geodesyJs.get()) + options)
}

tasks.register<Exec>("generateReference") {
    description = "Records reference results from the JavaScript library (-PgeodesyJs=<path>)."
    referenceScript()
}

tasks.register<Exec>("verifyReference") {
    description = "Fails if the recorded reference results no longer match the JavaScript library."
    referenceScript("--check")
}
