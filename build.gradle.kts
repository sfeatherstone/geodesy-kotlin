import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation
import org.jetbrains.kotlin.gradle.targets.js.testing.KotlinJsTest
import org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeSimulatorTest

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kover)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.maven.publish)
}

group = "io.github.sfeatherstone.geodesy"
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
    js {
        nodejs() // where tests run: the library works in browsers too
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        // The library itself has no dependencies beyond the Kotlin standard library.
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.serialization.json)
        }
        jvmTest.dependencies {
            implementation(project.dependencies.platform(libs.junit.bom))
            implementation(libs.junit.jupiter)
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

// other platforms don’t have resources, so their tests are told where to find the files
val referenceDir = layout.projectDirectory.dir("src/commonTest/resources/reference").asFile

tasks.withType<KotlinJsTest>().configureEach {
    environment("GEODESY_REFERENCE", referenceDir.path)
    inputs.dir(referenceDir)
}

tasks.withType<KotlinNativeSimulatorTest>().configureEach {
    environment("SIMCTL_CHILD_GEODESY_REFERENCE", referenceDir.path) // the simulator removes the prefix
    inputs.dir(referenceDir)
}

// ---- publishing: gradle.properties turns on Maven Central and signing

mavenPublishing {
    pom {
        name = "geodesy for Kotlin"
        description = "Calculations with latitude and longitude: distances, bearings, datums, UTM, MGRS and OS grids"
        inceptionYear = "2026"
        url = "https://github.com/sfeatherstone/geodesy-kotlin"
        licenses {
            license {
                name = "MIT License"
                url = "https://opensource.org/license/mit"
                distribution = "repo"
            }
        }
        developers {
            developer {
                id = "sfeatherstone"
                name = "Simon Featherstone"
                url = "https://github.com/sfeatherstone"
            }
        }
        contributors {
            contributor {
                name = "Chris Veness"
                url = "https://github.com/chrisveness/geodesy"
                roles = listOf("Author of the original JavaScript library")
            }
        }
        scm {
            url = "https://github.com/sfeatherstone/geodesy-kotlin"
            connection = "scm:git:https://github.com/sfeatherstone/geodesy-kotlin.git"
            developerConnection = "scm:git:ssh://git@github.com/sfeatherstone/geodesy-kotlin.git"
        }
    }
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
