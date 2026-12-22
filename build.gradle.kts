import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kover)
    alias(libs.plugins.ktlint)
}

group = "geodesy"
version = "0.1.0"

kotlin {
    explicitApi()
    jvmToolchain(17)
    compilerOptions {
        allWarningsAsErrors = true
    }
    // The public API is recorded in api/, and `check` fails if it differs.
    @OptIn(ExperimentalAbiValidation::class)
    abiValidation()

    jvm {
        compilerOptions {
            jvmTarget = JvmTarget.JVM_17
        }
    }

    sourceSets {
        // The library itself has no dependencies beyond the Kotlin standard library.
        jvmTest.dependencies {
            implementation(project.dependencies.platform(libs.junit.bom))
            implementation(libs.junit.jupiter)
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.serialization.json)
            runtimeOnly(libs.junit.platform.launcher)
        }
    }
}

ktlint {
    version = libs.versions.ktlint
}

tasks.named<Test>("jvmTest") {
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
