# Technical debt

Known bugs that haven't been fixed. They were found by a review of commit `b2034af` in December 2026, and each was
reproduced by running the code at that commit.

- Paths are under `src/commonMain/kotlin/io/github/sfeatherstone/geodesy/` unless they start with `src/`. Line numbers were
  right when this was written and will drift, so functions are named too.
- The suggested fixes are the review's. Except where stated, they haven't been tried here.
- Remove an entry when it is fixed.

## Before fixing anything

Most of these bugs come from the JavaScript library, and the reference tests record its wrong answers as expected. A
correct fix will fail some of those tests until the cases are moved to
`src/commonTest/resources/reference/divergences.json`, which `KnownDivergencesTest` checks. Also add the fix to
[differences from the JavaScript library](docs/differences-from-js.md).

## Summary

| # | Problem | Where |
|---:|---|---|
| [1](#1-triangulate-can-give-the-opposite-side-of-the-earth) | `triangulate` can give the opposite side of the earth | `nvector/PositionFixing.kt` |
| [2](#2-datum-and-frame-rotations-have-the-wrong-sign) | Datum and frame rotations have the wrong sign | `ellipsoidal/Datum.kt`, `FrameTransforms.kt` |
| [3](#3-areaof-gives-half-the-earth-for-outlines-that-cross-themselves) | `areaOf` gives half the earth for outlines that cross themselves | `spherical/Area.kt`, `nvector/Polygons.kt` |
| [4](#4-intersection-is-wrong-for-paths-that-touch-or-coincide) | `intersection` is wrong for paths that touch or coincide | `spherical/` and `nvector/GreatCircle.kt` |
| [5](#5-rhumbmidpointto-is-wrong-going-east-across-180) | `rhumbMidpointTo` is wrong going east across 180° | `spherical/RhumbLine.kt` |
| [6](#6-rhumbmidpointto-is-wrong-for-almost-equal-latitudes) | `rhumbMidpointTo` is wrong for almost equal latitudes | `spherical/RhumbLine.kt` |
| [7](#7-centreof-is-inaccurate-for-small-polygons) | `centreOf` is inaccurate for small polygons | `nvector/Polygons.kt` |
| [8](#8-vincenty-takes-coincident-points-for-opposite-ones) | Vincenty takes coincident points for opposite ones | `ellipsoidal/Vincenty.kt` |
| [9](#9-points-that-differ-by-rounding-count-as-different) | Points that differ by rounding count as different | `LatLon.kt` |
| [10](#10-grid-references-move-a-square-on-a-round-trip) | Grid references move a square on a round trip | `ellipsoidal/GeodeticPoint.kt`, `grid/Mgrs.kt` |
| [11](#11-text-that-isnt-understood-gives-a-wrong-place) | Text that isn't understood gives a wrong place | `Dms.kt` |
| [12](#12-a-final-s-is-always-read-as-south) | A final "s" is always read as south | `Dms.kt` |
| [13](#13-osgridrefparse-accepts-latitude-and-longitude) | `OsGridRef.parse` accepts latitude and longitude | `grid/OsGridRef.kt` |
| [14](#14-security-parsing-long-numbers-is-very-slow) | **Security:** parsing long numbers is very slow | `internal/Numbers.kt` |
| [15](#15-parseornull-throws-on-android-for-other-digits) | `parseOrNull` throws on Android for other digits | `internal/Numbers.kt`, `grid/OsGridRef.kt` |

[Smaller problems](#smaller-problems) are listed at the end.

Suggested order: 2, 1, then parsing (11 to 15). 14 is a small change to one pattern.

## Wrong positions, distances and areas

### 1. `triangulate` can give the opposite side of the earth

`nvector/PositionFixing.kt:21`, `triangulate`

Two great circles cross at two opposite points. This always takes c1 × c2, without checking which one the bearings lead
to, so about half of all inputs give the wrong one, depending on which sight is first.

- **Example:** sights from (0, 0) on 45° and (0, 10) on 315° give 4.98°N 5°E. In the other order they give 4.98°S 175°W.
- **Fix:** take the crossing that both bearings lead towards, and return null if they lead to different ones.

### 2. Datum and frame rotations have the wrong sign

- `ellipsoidal/Datum.kt:64` (NAD83), `:82` (Potsdam), `:90` (WGS72)
- `ellipsoidal/FrameTransforms.kt:339-340`, `:374-375`, `:388-389`

These six sets of rotations have the opposite sign to the one that the formula in `helmert()` expects. Conversions are
out by about 170 m for Potsdam, up to 34 m for WGS72, and mostly 1 to 5 m for NAD83 and GDA94.

- **Examples:** the worked example in the source cited for Potsdam comes out 176 m off, and EPSG's example for WGS72 20 m
  off. Alice Springs from ITRF2014 at 2020.0 to GDA94 is 3.63 m off, growing by over 10 cm a year.
- **Fix:** negate rx, ry, rz and their yearly rates in all six. For NAD83 in `Datum.kt`, also change ty from -1.9103 to
  -1.9013 (digits swapped) and the scale from -0.00062 to +0.00062. With the signs negated, all three examples were right
  to about 1 cm.

### 3. `areaOf` gives half the earth for outlines that cross themselves

`spherical/Area.kt:67` and `nvector/Polygons.kt:59`, both `areaOf`

Both rely on the sum of the turns, which even a tiny loop changes by a full circle. A GPS track that overshoots its start
is enough.

- **Example:** the field (52, 0) (52, 0.001) (52.001, 0.001) (52.001, 0) is 0.0076 km². With another vertex about a metre
  past the first, at (51.99999, 0.00001), both functions give 255,032,236 km².
- **Fix:** for the spherical version, count a pole as enclosed only if the wrapped differences in longitude add up to
  ±360°. For n-vectors, add up signed triangles from the polygon's centre.

### 4. `intersection` is wrong for paths that touch or coincide

`spherical/GreatCircle.kt:180-184`, `nvector/GreatCircle.kt:129`, `:132` and `:165`

When one path starts on the other, or both follow the same great circle, rounding decides the answer. It can be a wrong
point, or null where there is an intersection.

- **Spherical:** New York→Chicago with Chicago→Denver gives a point 287 km from Chicago.
- **N-vector:** (50, 1) heading 0° with (52, 1) heading 90° gives 52°S 179°W instead of 52°N 1°E.
- **N-vector:** (0, 0) and (0, 10), both heading 90°, give 0° 95°E instead of the documented null.
- **Fix:** treat values within rounding error as zero, return the shared point when a path starts on the other, and
  return null for the same great circle.

### 5. `rhumbMidpointTo` is wrong going east across 180°

`spherical/RhumbLine.kt:82`

It adds 360° to the first longitude whichever way the line crosses the 180° meridian, which is right only going west. The
result can be thousands of kilometres out when the latitudes differ.

- **Example:** Tokyo (35.55, 139.78) to Anchorage (61.17, -150) gives longitude 143.28°W. Anchorage to Tokyo gives
  170.37°E, which is right and 3,371 km away.
- **Fix:** add 360° when λ2 − λ1 is over 180°, and subtract 360° when it is under −180°. The review tried this.

### 6. `rhumbMidpointTo` is wrong for almost equal latitudes

`spherical/RhumbLine.kt:90`

The check for a shared parallel catches only a result that isn't finite, not latitudes that are equal except for
rounding. That affects 2-3% of due east or west lines made with `rhumbDestinationPoint`.

- **Example:** (-33.9, 18.4) to (-33.900000000000006, 151.2) gives longitude 114.59° rather than 84.80°, about 2,750 km
  out.
- **Fix:** interpolate with (ψ3 − ψ1)/(ψ2 − ψ1), and use one half when |ψ2 − ψ1| is below about 1e-8. The review tried
  this.

### 7. `centreOf` is inaccurate for small polygons

`nvector/Polygons.kt:77`

The vectors for the sides nearly cancel, which leaves mostly rounding error. The smaller the polygon, the worse it gets,
and for a building the centre is usually outside it.

- **Example:** a 10 m square at 51.5°N 0.1°W gives a centre 81.5 m from its middle. The typical error for squares is about
  50 m at 10 m across, 5 m at 30 m and 0.5 m at 100 m.
- **Fix:** for each side use `c = a cross (b - a)`, and add `c.unit() * (atan2(c.length, a dot b) / 2)`.

### 8. Vincenty takes coincident points for opposite ones

`ellipsoidal/Vincenty.kt:187` and `:226`, `geodesicTo`

Line 187 looks only at differences in coordinates, and line 226 only at sin²σ, which is also zero for coincident points.

- **Example:** (52, 180) to (52, -180), the same place, gives 20,003,931 m.
- **Example:** points under 9.5 cm apart always get bearings of 0° and 180°. (50, 0) to (50, 0.000001) is 7 cm due east,
  but `intermediatePointTo` goes north.
- **Fix:** treat points as opposite only when cos σ is negative, and use the loop's 1e-24 limit on line 226. The review
  tried this.

### 9. Points that differ by rounding count as different

`LatLon.kt:71`, `coincidesWith`

It allows 2.2e-16°, which is less than one step between doubles above 2°, and doesn't treat 180° and −180° as equal.

- **Example:** with p = (52.205, 0.119), `p.intermediatePointTo(p.destinationPoint(0.0, 0.0), 0.5)` throws
  "invalid latitude ‘NaN’".
- **Example:** spherical `areaOf` for (10, 180) (11, 180) (11, 179) (10, 179) (10, -180) gives 255 million km² rather than
  12,157.
- **Fix:** use `isCloseTo` with a tolerance of about 1e-12°. Change how `Area.kt` detects a pole (3) at the same time, or
  outlines drawn along the map edge to a pole will go wrong. The review tried both together.

### 10. Grid references move a square on a round trip

`ellipsoidal/GeodeticPoint.kt:178`, `toDatum`; `grid/Mgrs.kt:186-187`, `of`

Converting an OS grid reference to latitude and longitude and back gives the next square, whatever its precision. So do
about 40% of MGRS references. The corner comes back slightly low and is then truncated: by up to 4 mm for OS, as reversing
a Helmert transformation by negating it is approximate, and by a few nanometres for MGRS.

- **Example:** `OsGridRef.parse("TQ 30 79").toGeodeticPoint().toOsGridRef().format(4)` gives `TQ 29 79`. `TQ 3 7` becomes
  `TQ 2 7`, 10 km away. MGRS `31U DQ 48251 11932` becomes `31U DQ 48250 11932`.
- **Fix:** refine the reverse transformation with one or two correction steps, and round UTM coordinates to 6 decimals
  before truncating. This would also remove the first of the "limitations in common" in
  [differences from the JavaScript library](docs/differences-from-js.md).

## Parsing

### 11. Text that isn't understood gives a wrong place

`Dms.kt:67`, `parseOrNull`

It splits on anything that isn't a digit, so text after a number is ignored, or its digits are read as minutes. The result
is a wrong place instead of null or an exception, and `FramePoint` can't read back its own `toString()`.

| Text | Read as |
|---|---|
| `51.4779° N, 000.0015° W (ITRF2014)` | longitude 33.5682°E |
| `51°30′ South` | +51.5 |
| `098 32 31.74540(W)` | +98.54 |
| `5.0E-4°E` | 5.0667 |

- **Fix:** match the whole text against what is allowed (numbers with units, exponents, and a direction letter or word),
  and return null for anything else.
- **Test to correct:** `NGS Data Sheet Meades Ranch` in
  `src/commonTest/kotlin/io/github/sfeatherstone/geodesy/ellipsoidal/FramePointTest.kt:79` expects the wrong sign because of
  this.

### 12. A final "s" is always read as south

`Dms.kt:222`, `negative`

The pattern ignores case and what comes before the letter, so an "s" for seconds, or just a plural, makes a northern or
eastern position negative.

- **Example:** `51d28m40s` gives -51.4778, `45 degrees` gives -45, and `45° 30 mins` gives -45.5.
- **Fix:** read a final "s" as seconds when the minutes also have a letter, and recognise words such as degrees, mins and
  secs. Best done with 11.

### 13. `OsGridRef.parse` accepts latitude and longitude

`grid/OsGridRef.kt:167`, `numeric`

A decimal latitude and longitude is read as metres east and north, which gives a point in the Atlantic. It happens east of
Greenwich, as a minus sign is rejected. The JavaScript library rejects all such text.

- **Example:** `OsGridRef.parse("52.6280, 1.2920")`, which is Norwich, gives SV 00052 00001, 693 km away. So
  `OsGridRef.parseOrNull(text) ?: LatLon.parseOrNull(text)` works for Bristol and is silently wrong for Norwich.
- **Fix:** allow decimals only after at least 6 digits, which is how `formatNumeric` writes them.

### 14. Security: parsing long numbers is very slow

`internal/Numbers.kt:35`, `decimalNumber`

`\d+\.?\d*` can split the same digits in many ways before it fails, so the time taken grows with the square of the length.
Untrusted text can tie up a server thread. This affects degrees, points and UTM coordinates.

- **Example:** `Dms.parseOrNull("1".repeat(80_000) + "N")` took 35 seconds, and 40,000 digits took 9 seconds.
- **Fix:** use `[0-9]+(\.[0-9]*)?`, which took 8 ms for the same length. This also covers part of 15.

### 15. `parseOrNull` throws on Android for other digits

`internal/Numbers.kt:35`, `decimalNumber`; `grid/OsGridRef.kt:167-169`

Android's `\d` matches digits in any script, such as Bengali or Arabic, but `toDouble()` accepts only 0-9. So
`parseOrNull` throws `NumberFormatException` instead of returning null.

- **Example:** `Dms.parseOrNull("٤٥")` throws on Android emulators (API 26 and 37). It returns null on the JVM, so the
  tests there can't show it. An app could hit this by reading back coordinates that it formatted with `String.format` on a
  phone set to Bengali or Marathi.
- **Fix:** use `[0-9]` instead of `\d` in these patterns.

## Smaller problems

| Where | Problem |
|---|---|
| `LatLon.kt:108`, `parseOrNull` | `5°W, 51°N` is read with latitude and longitude swapped. |
| `spherical/GreatCircle.kt:141`, `destinationPoint`, and `:169`, `intersection` | Paths that start exactly at a pole go the wrong way. |
| `spherical/GreatCircle.kt:258`, `crossingParallels` | Gives NaN, not null, for a path along the equator. |
| `spherical/RhumbLine.kt:48`, `rhumbBearingTo`, and `:71`, `rhumbDestinationPoint` | NaN or an exception at the South Pole. |
| `nvector/GreatCircle.kt:193`, `crossTrackDistanceTo` | Gives ±10,007 km for a path of zero length. |
| `nvector/GreatCircle.kt:242`, `isWithinExtentOf` | `nearestPointOn` can return an end for segments over 10,000 km. |
| `nvector/Polygons.kt:30`, `isEnclosedBy` | True on the far side of polygons over about 6,200 km in radius. |
| `nvector/Polygons.kt:58`, `areaOf` | Wrong if a vertex is over 90° from the first. |
| `nvector/Polygons.kt:77`, `centreOf` | Meaningless for one, two or collinear vertices. |
| `nvector/PositionFixing.kt:64`, `trilaterate` | Doesn't return the documented null for stations in line. |
| `grid/Mgrs.kt:73`, `toUtm` | Doesn't throw the documented exception for squares that don't exist. |
| `grid/Mgrs.kt:170`, `of` | Calculated points up to 5e-13° south of the equator get a reference 2,000 km further north. |
| `grid/Utm.kt:40`, `MAX_NORTHING` | The limits on northing are too tight for ED50. |
| `grid/Utm.kt:269`, `zoneOf` | Still throws "zone 61" at longitude 179.99999999999997°. |
| `grid/Utm.kt:300`, `Krüger` | The class name breaks builds on Linux without a UTF-8 locale. |
| `grid/OsGridRef.kt:167`, `grid/Utm.kt:224`, `grid/Mgrs.kt:120` | Grid references pasted with no-break spaces are rejected. |
| `src/commonTest/kotlin/io/github/sfeatherstone/geodesy/reference/ReferenceTest.kt:169`, `matches JavaScript` | A NaN result passes the comparison, as `NaN > 1.0` is false. |
