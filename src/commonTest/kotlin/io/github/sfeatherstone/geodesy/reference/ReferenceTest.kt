package io.github.sfeatherstone.geodesy.reference

import io.github.sfeatherstone.geodesy.EARTH_RADIUS_METRES
import io.github.sfeatherstone.geodesy.LatLon
import io.github.sfeatherstone.geodesy.Vector3d
import io.github.sfeatherstone.geodesy.cases
import io.github.sfeatherstone.geodesy.ellipsoidal.Datum
import io.github.sfeatherstone.geodesy.ellipsoidal.EllipsoidalPoint
import io.github.sfeatherstone.geodesy.ellipsoidal.GeodeticPoint
import io.github.sfeatherstone.geodesy.ellipsoidal.ReferenceFrame
import io.github.sfeatherstone.geodesy.nvector.toNvector
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.fail

/** Inputs or outputs recorded from the JavaScript library. */
class Values(private val array: JsonArray) {
    val size get() = array.size

    fun double(i: Int) = array[i].jsonPrimitive.double
    fun doubleOrNull(i: Int) = array[i].takeIf { it != JsonNull }?.jsonPrimitive?.double
    fun int(i: Int) = array[i].jsonPrimitive.int
    fun intOrNull(i: Int) = array[i].takeIf { it != JsonNull }?.jsonPrimitive?.int
    fun string(i: Int) = array[i].jsonPrimitive.content
    fun stringOrNull(i: Int) = array[i].takeIf { it != JsonNull }?.jsonPrimitive?.content
    fun values(i: Int) = Values(array[i].jsonArray)
    fun point(i: Int) = values(i).toPoint()
    fun points(i: Int) = array[i].jsonArray.map { Values(it.jsonArray).toPoint() }
    fun vector(i: Int) = values(i).run { Vector3d(double(0), double(1), double(2)) }
    fun datum(i: Int) = Datum.entries.single { it.name == string(i) }
    fun datumOrWgs84(i: Int) = if (stringOrNull(i) == null) Datum.WGS84 else datum(i)
    fun frame(i: Int) = ReferenceFrame.entries.single { it.label == string(i) }

    /** A point [ lat, lon ] or [ lat, lon, height ]. */
    fun geodetic(i: Int, datum: Datum = Datum.WGS84) =
        values(i).run { GeodeticPoint(double(0), double(1), if (size > 2) double(2) else 0.0, datum) }

    private fun toPoint() = LatLon(double(0), double(1))
}

data class Case(val input: JsonArray, val output: JsonElement) {
    val values get() = Values(input)
    val isError get() = output is JsonObject
    val error get() = output.jsonObject.getValue("error").jsonPrimitive.content
}

/** The text of a file in `src/commonTest/resources/reference`. */
expect fun readReference(file: String): String

fun loadReference(file: String): Map<String, List<Case>> =
    Json.parseToJsonElement(readReference("$file.json")).jsonObject.mapValues { (_, cases) ->
        cases.jsonArray.map { Case(it.jsonObject.getValue("in").jsonArray, it.jsonObject.getValue("out")) }
    }

/** Compares a (non-null) result with the recorded one, giving the error as a multiple of what is allowed. */
fun interface Comparison {
    fun error(actual: Any, expected: JsonElement): Double
}

private fun allowed(difference: Double, tolerance: Double) = if (difference == 0.0) 0.0 else difference / tolerance

val exactly = Comparison { actual, expected -> if (matches(actual, expected)) 0.0 else Double.POSITIVE_INFINITY }

private fun matches(actual: Any?, expected: JsonElement): Boolean = when {
    actual is List<*> ->
        expected is JsonArray && actual.size == expected.size &&
            actual.zip(expected).all { (a, e) -> matches(a, e) }

    actual == null || expected == JsonNull -> actual == null && expected == JsonNull

    actual is Number -> actual.toDouble() == (expected as JsonPrimitive).double

    actual is Boolean -> actual == (expected as JsonPrimitive).boolean

    else -> actual.toString() == (expected as JsonPrimitive).content
}

/** To within an absolute amount, or for values over 1 that fraction of the value. */
fun within(tolerance: Double) = Comparison { actual, expected ->
    val e = expected.jsonPrimitive.double
    allowed(abs((actual as Double) - e) / max(1.0, abs(e)), tolerance)
}

/** To within an absolute amount. */
fun withinAbsolute(tolerance: Double) = Comparison { actual, expected ->
    allowed(abs((actual as Double) - expected.jsonPrimitive.double), tolerance)
}

/** An angle, where 0° and 360° are equal. */
fun bearingWithin(degrees: Double) = Comparison { actual, expected ->
    val difference = abs((actual as Double) - expected.jsonPrimitive.double) % 360
    allowed(minOf(difference, 360 - difference), degrees)
}

fun vectorWithin(tolerance: Double) = Comparison { actual, expected ->
    val (x, y, z) = expected.jsonArray.take(3).map { it.jsonPrimitive.double }
    val e = Vector3d(x, y, z)
    allowed(((actual as Vector3d) - e).length / max(1.0, e.length), tolerance)
}

/** A position, by its angular separation: longitude matters less nearer the poles, and wraps at ±180°. */
fun pointWithin(degrees: Double) = Comparison { actual, expected ->
    val e = Values(expected.jsonArray).run { LatLon(double(0), double(1)) }
    allowed(((actual as LatLon).toNvector() - e.toNvector()).length * 180 / PI, degrees)
}

/** A position [ lat, lon, height ], by the angular separation and the difference in height. */
fun geodeticWithin(degrees: Double, metres: Double) = Comparison { actual, expected ->
    val point = actual as EllipsoidalPoint
    max(
        pointWithin(degrees).error(LatLon(point.lat, point.lon), expected),
        allowed(abs(point.height - Values(expected.jsonArray).double(2)), metres),
    )
}

/** A list, with a comparison for each element. */
fun each(vararg comparisons: Comparison) = Comparison { actual, expected ->
    val pairs = (actual as List<*>).zip(expected.jsonArray)
    check(pairs.size == comparisons.size && expected.jsonArray.size == comparisons.size)
    comparisons.zip(pairs).maxOf { (comparison, pair) ->
        val (a, e) = pair
        if (a == null || e == JsonNull) {
            if (a == null && e == JsonNull) 0.0 else Double.POSITIVE_INFINITY
        } else {
            comparison.error(a, e)
        }
    }
}

/** Checks Kotlin calculations against results recorded from every function in a JavaScript module. */
abstract class ReferenceTest(file: String) {
    private val reference = loadReference(file)
    private val calculations = LinkedHashMap<String, Pair<Values.() -> Comparison, Values.() -> Any?>>()

    protected fun check(function: String, comparison: Comparison, calculate: Values.() -> Any?) =
        checkEach(function, { comparison }, calculate)

    /** For where the precision that can be expected depends on the inputs. */
    protected fun checkEach(function: String, comparison: Values.() -> Comparison, calculate: Values.() -> Any?) {
        check(calculations.put(function, comparison to calculate) == null) { "$function is already checked" }
    }

    @Test
    fun `every recorded function is checked`() = assertEquals(reference.keys, calculations.keys)

    @Test
    fun `matches JavaScript`() = cases {
        for ((function, check) in calculations) {
            val (comparison, calculate) = check
            function {
                val results = reference.getValue(function).map { case -> case to compare(case, case.values.comparison(), calculate) }
                println("$function: ${results.size} cases, largest error ${results.maxOf { it.second.first }} of allowed")

                val failures = results.filter { it.second.first > 1.0 }
                if (failures.isNotEmpty()) {
                    val details = failures.take(8).joinToString("\n") { (case, result) ->
                        "  ${case.input} -> ${result.second}, but JavaScript gives ${case.output} (${result.first})"
                    }
                    fail("$function: ${failures.size} of ${results.size} cases differ:\n$details")
                }
            }
        }
    }

    private fun compare(case: Case, comparison: Comparison, calculate: Values.() -> Any?): Pair<Double, Any?> {
        val actual = try {
            case.values.calculate()
        } catch (e: IllegalArgumentException) {
            return (if (case.isError) 0.0 else Double.POSITIVE_INFINITY) to e
        }
        val error = when {
            case.isError -> Double.POSITIVE_INFINITY

            actual == null || case.output == JsonNull ->
                if (actual == null && case.output == JsonNull) 0.0 else Double.POSITIVE_INFINITY

            else -> comparison.error(actual, case.output)
        }
        return error to actual
    }
}

/** About 0.1 mm on the ground. */
const val DEGREES = 1e-9

const val RELATIVE = 1e-12

/** A distance, to within a micrometre on the earth, or equivalently for another [radius]. */
fun distanceWithinMicrometre(radius: Double = EARTH_RADIUS_METRES) = withinAbsolute(1e-6 / EARTH_RADIUS_METRES * radius)

/**
 * Degrees that can be expected of a direction (or similar) determined from points [separation] radians
 * apart: rounding errors in their positions matter more the closer together they are.
 */
fun degreesAtSeparation(separation: Double) = max(DEGREES, 1e-15 / separation * 180 / PI)

fun Values.separation(i: Int, j: Int) = point(i).toNvector().angleTo(point(j).toNvector())
