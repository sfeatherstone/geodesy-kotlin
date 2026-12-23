package io.github.sfeatherstone.geodesy.ellipsoidal

import io.github.sfeatherstone.geodesy.Vector3d
import io.github.sfeatherstone.geodesy.internal.toRadians
import kotlin.jvm.JvmSynthetic

/** Helmert parameters: shifts in mm, scale in ppb, rotations in milliarcseconds. */
internal class FrameParameters(
    val tx: Double,
    val ty: Double,
    val tz: Double,
    val s: Double,
    val rx: Double,
    val ry: Double,
    val rz: Double,
) {
    val shift get() = Vector3d(tx / 1000, ty / 1000, tz / 1000)
    val scale get() = s / 1e9
    val rotation get() = Vector3d(radians(rx), radians(ry), radians(rz))

    private fun radians(milliarcseconds: Double) = (milliarcseconds / 3600 / 1000).toRadians()

    operator fun unaryMinus() = FrameParameters(-tx, -ty, -tz, -s, -rx, -ry, -rz)
}

/** 14-parameter Helmert transformation: [params] at [epoch], changing by [rates] each year. */
internal class FrameTransform(
    val from: String,
    val to: String,
    val epoch: Double,
    val params: FrameParameters,
    val rates: FrameParameters,
) {
    fun reversed() = FrameTransform(to, from, epoch, -params, -rates)

    fun apply(v: Vector3d, observed: Double): Vector3d {
        val δt = observed - epoch
        return helmert(
            v,
            shift = params.shift + rates.shift * δt,
            scale = 1 + params.scale + rates.scale * δt,
            rotation = params.rotation + rates.rotation * δt,
        )
    }
}

/** The transformations to apply in turn, to convert between two frames. */
@JvmSynthetic
internal fun frameTransforms(from: ReferenceFrame, to: ReferenceFrame): List<FrameTransform> {
    if ((from.isItrf && to.isWgs84) || (from.isWgs84 && to.isItrf)) return emptyList()
    return route(from.inTable, to.inTable)
}

/** WGS84 frames have no transformations of their own, so use those of the ITRF frame each was aligned to. */
private val ReferenceFrame.inTable: String
    get() = when (this) {
        ReferenceFrame.WGS84_G1762, ReferenceFrame.WGS84_G1674 -> "ITRF2008"
        ReferenceFrame.WGS84_G1150 -> "ITRF2000"
        else -> label
    }

private fun route(from: String, to: String): List<FrameTransform> {
    if (from == to) return emptyList()
    direct(from, to)?.let { return listOf(it) }

    // otherwise go via the first frame for which there are transformations both to and from: by preference used in
    // the direction they are given, or both reversed, or otherwise one of each
    val given = frameTransforms.filter { it.from == from }.map { it.to }.filter { given(it, to) != null }
    val reversed = frameTransforms.filter { it.from == to }.map { it.to }.filter { given(it, from) != null }
    val either = frameTransforms.map { it.from }.filter { direct(from, it) != null && direct(it, to) != null }
    val via = (given + reversed + either).first()
    return listOf(direct(from, via)!!, direct(via, to)!!)
}

private fun given(from: String, to: String) = frameTransforms.find { it.from == from && it.to == to }

private fun direct(from: String, to: String) = given(from, to) ?: given(to, from)?.reversed()

private fun transform(from: String, to: String, epoch: Double, params: FrameParameters, rates: FrameParameters) =
    FrameTransform(from, to, epoch, params, rates)

private fun params(tx: Double, ty: Double, tz: Double, s: Double, rx: Double, ry: Double, rz: Double) =
    FrameParameters(tx, ty, tz, s, rx, ry, rz)

/**
 * Transformations between (dynamic) ITRS frames, and from ITRS frames to (static) regional frames NAD83, ETRF2000
 * and GDA94: parameters at the epoch, then their rates of change. The order matters, as the first usable is chosen.
 *
 * Note WGS84(G730/G873/G1150) are coincident with ITRF at 10-centimetre level; WGS84(G1674) and ITRF2014 /
 * ITRF2008 ‘are likely to agree at the centimeter level’ (QPS).
 *
 * Sources:
 * - ITRS: itrf.ensg.ign.fr/trans_para.php
 * - NAD83: Transforming Positions and Velocities between the International Terrestrial Reference Frame of 2000 and
 *   North American Datum of 1983, Soler & Snay, 2004; www.ngs.noaa.gov/CORS/Articles/SolerSnayASCE.pdf
 * - ETRS: etrs89.ensg.ign.fr/memo-V8.pdf / www.euref.eu/symposia/2016SanSebastian/01-02-Altamimi.pdf
 * - GDA: ITRF to GDA94 coordinate transformations, Dawson & Woods, 2010
 *   (note sign of rotations for GDA94 reversed from Dawson & Woods 2010 as “Australia assumes rotation to be of
 *   coordinate axes” rather than the more conventional “position around the coordinate axes”)
 */
//                 tx(mm)   ty(mm)   tz(mm)   s(ppb)  rx(mas)  ry(mas)  rz(mas)
@get:JvmSynthetic
internal val frameTransforms: List<FrameTransform> = listOf(
    transform(
        "ITRF2014",
        "ITRF2008",
        2010.0,
        params(1.6,     1.9,     2.4,   -0.02,     0.0,     0.0,     0.0),
        params(0.0,     0.0,    -0.1,    0.03,     0.0,     0.0,     0.0),
    ),
    transform(
        "ITRF2014",
        "ITRF2005",
        2010.0,
        params(2.6,     1.0,    -2.3,    0.92,     0.0,     0.0,     0.0),
        params(0.3,     0.0,    -0.1,    0.03,     0.0,     0.0,     0.0),
    ),
    transform(
        "ITRF2014",
        "ITRF2000",
        2010.0,
        params(0.7,     1.2,   -26.1,    2.12,     0.0,     0.0,     0.0),
        params(0.1,     0.1,    -1.9,    0.11,     0.0,     0.0,     0.0),
    ),
    transform(
        "ITRF2014",
        "ITRF97",
        2010.0,
        params(7.4,    -0.5,   -62.8,     3.8,     0.0,     0.0,    0.26),
        params(0.1,    -0.5,    -3.3,    0.12,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2014",
        "ITRF96",
        2010.0,
        params(7.4,    -0.5,   -62.8,     3.8,     0.0,     0.0,    0.26),
        params(0.1,    -0.5,    -3.3,    0.12,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2014",
        "ITRF94",
        2010.0,
        params(7.4,    -0.5,   -62.8,     3.8,     0.0,     0.0,    0.26),
        params(0.1,    -0.5,    -3.3,    0.12,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2014",
        "ITRF93",
        2010.0,
        params(-50.4,     3.3,   -60.2,    4.29,   -2.81,   -3.38,     0.4),
        params(-2.8,    -0.1,    -2.5,    0.12,   -0.11,   -0.19,    0.07),
    ),
    transform(
        "ITRF2014",
        "ITRF92",
        2010.0,
        params(15.4,     1.5,   -70.8,    3.09,     0.0,     0.0,    0.26),
        params(0.1,    -0.5,    -3.3,    0.12,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2014",
        "ITRF91",
        2010.0,
        params(27.4,    15.5,   -76.8,    4.49,     0.0,     0.0,    0.26),
        params(0.1,    -0.5,    -3.3,    0.12,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2014",
        "ITRF90",
        2010.0,
        params(25.4,    11.5,   -92.8,    4.79,     0.0,     0.0,    0.26),
        params(0.1,    -0.5,    -3.3,    0.12,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2014",
        "ITRF89",
        2010.0,
        params(30.4,    35.5,  -130.8,    8.19,     0.0,     0.0,    0.26),
        params(0.1,    -0.5,    -3.3,    0.12,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2014",
        "ITRF88",
        2010.0,
        params(25.4,    -0.5,  -154.8,   11.29,     0.1,     0.0,    0.26),
        params(0.1,    -0.5,    -3.3,    0.12,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2008",
        "ITRF2005",
        2000.0,
        params(-2.0,    -0.9,    -4.7,    0.94,     0.0,     0.0,     0.0),
        params(0.3,     0.0,     0.0,     0.0,     0.0,     0.0,     0.0),
    ),
    transform(
        "ITRF2008",
        "ITRF2000",
        2000.0,
        params(-1.9,    -1.7,   -10.5,    1.34,     0.0,     0.0,     0.0),
        params(0.1,     0.1,    -1.8,    0.08,     0.0,     0.0,     0.0),
    ),
    transform(
        "ITRF2008",
        "ITRF97",
        2000.0,
        params(4.8,     2.6,   -33.2,    2.92,     0.0,     0.0,    0.06),
        params(0.1,    -0.5,    -3.2,    0.09,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2008",
        "ITRF96",
        2000.0,
        params(4.8,     2.6,   -33.2,    2.92,     0.0,     0.0,    0.06),
        params(0.1,    -0.5,    -3.2,    0.09,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2008",
        "ITRF94",
        2000.0,
        params(4.8,     2.6,   -33.2,    2.92,     0.0,     0.0,    0.06),
        params(0.1,    -0.5,    -3.2,    0.09,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2008",
        "ITRF93",
        2000.0,
        params(-24.0,     2.4,   -38.6,    3.41,   -1.71,   -1.48,    -0.3),
        params(-2.8,    -0.1,    -2.4,    0.09,   -0.11,   -0.19,    0.07),
    ),
    transform(
        "ITRF2008",
        "ITRF92",
        2000.0,
        params(12.8,     4.6,   -41.2,    2.21,     0.0,     0.0,    0.06),
        params(0.1,    -0.5,    -3.2,    0.09,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2008",
        "ITRF91",
        2000.0,
        params(24.8,    18.6,   -47.2,    3.61,     0.0,     0.0,    0.06),
        params(0.1,    -0.5,    -3.2,    0.09,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2008",
        "ITRF90",
        2000.0,
        params(22.8,    14.6,   -63.2,    3.91,     0.0,     0.0,    0.06),
        params(0.1,    -0.5,    -3.2,    0.09,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2008",
        "ITRF89",
        2000.0,
        params(27.8,    38.6,  -101.2,    7.31,     0.0,     0.0,    0.06),
        params(0.1,    -0.5,    -3.2,    0.09,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2008",
        "ITRF88",
        2000.0,
        params(22.8,     2.6,  -125.2,   10.41,     0.1,     0.0,    0.06),
        params(0.1,    -0.5,    -3.2,    0.09,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2005",
        "ITRF2000",
        2000.0,
        params(0.1,    -0.8,    -5.8,     0.4,     0.0,     0.0,     0.0),
        params(-0.2,     0.1,    -1.8,    0.08,     0.0,     0.0,     0.0),
    ),
    transform(
        "ITRF2000",
        "ITRF97",
        1997.0,
        params(0.67,    0.61,   -1.85,    1.55,     0.0,     0.0,     0.0),
        params(0.0,   -0.06,   -0.14,    0.01,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2000",
        "ITRF96",
        1997.0,
        params(0.67,    0.61,   -1.85,    1.55,     0.0,     0.0,     0.0),
        params(0.0,   -0.06,   -0.14,    0.01,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2000",
        "ITRF94",
        1997.0,
        params(0.67,    0.61,   -1.85,    1.55,     0.0,     0.0,     0.0),
        params(0.0,   -0.06,   -0.14,    0.01,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2000",
        "ITRF93",
        1988.0,
        params(12.7,     6.5,   -20.9,    1.95,   -0.39,     0.8,   -1.14),
        params(-2.9,    -0.2,    -0.6,    0.01,   -0.11,   -0.19,    0.07),
    ),
    transform(
        "ITRF2000",
        "ITRF92",
        1988.0,
        params(1.47,    1.35,   -1.39,    0.75,     0.0,     0.0,   -0.18),
        params(0.0,   -0.06,   -0.14,    0.01,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2000",
        "ITRF91",
        1988.0,
        params(26.7,    27.5,   -19.9,    2.15,     0.0,     0.0,   -0.18),
        params(0.0,    -0.6,    -1.4,    0.01,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2000",
        "ITRF90",
        1988.0,
        params(2.47,    2.35,   -3.59,    2.45,     0.0,     0.0,   -0.18),
        params(0.0,   -0.06,   -0.14,    0.01,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2000",
        "ITRF89",
        1988.0,
        params(2.97,    4.75,   -7.39,    5.85,     0.0,     0.0,   -0.18),
        params(0.0,   -0.06,   -0.14,    0.01,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2000",
        "ITRF88",
        1988.0,
        params(2.47,    1.15,   -9.79,    8.95,     0.1,     0.0,   -0.18),
        params(0.0,   -0.06,   -0.14,    0.01,     0.0,     0.0,    0.02),
    ),
    transform(
        "ITRF2000",
        "NAD83",
        1997.0,
        params(995.6, -1901.3,  -521.5,    0.62,  25.915,   9.426,  11.599),
        params(0.7,    -0.7,     0.5,   -0.18,   0.067,  -0.757,  -0.051),
    ),
    transform(
        "ITRF2014",
        "ETRF2000",
        2000.0,
        params(53.7,    51.2,   -55.1,    1.02,   0.891,    5.39,  -8.712),
        params(0.1,     0.1,    -1.9,    0.11,   0.081,    0.49,  -0.792),
    ),
    transform(
        "ITRF2008",
        "ETRF2000",
        2000.0,
        params(52.1,    49.3,   -58.5,    1.34,   0.891,    5.39,  -8.712),
        params(0.1,     0.1,    -1.8,    0.08,   0.081,    0.49,  -0.792),
    ),
    transform(
        "ITRF2005",
        "ETRF2000",
        2000.0,
        params(54.1,    50.2,   -53.8,     0.4,   0.891,    5.39,  -8.712),
        params(-0.2,     0.1,    -1.8,    0.08,   0.081,    0.49,  -0.792),
    ),
    transform(
        "ITRF2000",
        "ETRF2000",
        2000.0,
        params(54.0,    51.0,   -48.0,     0.0,   0.891,    5.39,  -8.712),
        params(0.0,     0.0,     0.0,     0.0,   0.081,    0.49,  -0.792),
    ),
    transform(
        "ITRF2008",
        "GDA94",
        1994.0,
        params(-84.68,  -19.42,   32.01,    9.71, -0.4254,  2.2578,  2.4015),
        params(1.42,    1.34,     0.9,   0.109,  1.5461,   1.182,  1.1551),
    ),
    transform(
        "ITRF2005",
        "GDA94",
        1994.0,
        params(-79.73,   -6.86,   38.03,   6.636,  0.0351, -2.1211, -2.1411),
        params(2.25,   -0.62,   -0.56,   0.294, -1.4707, -1.1443, -1.1701),
    ),
    transform(
        "ITRF2000",
        "GDA94",
        1994.0,
        params(-45.91,  -29.85,  -20.37,    7.07, -1.6705,  0.4594,  1.9356),
        params(-4.66,    3.55,   11.24,   0.249,  1.7454,  1.4868,   1.224),
    ),
)
