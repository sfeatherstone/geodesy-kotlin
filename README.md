# geodesy for Kotlin

Calculations with latitude and longitude: distances, bearings and destinations on a spherical or ellipsoidal earth,
datums and reference frames, UTM, MGRS and Ordnance Survey grid references, and parsing and formatting degrees.

This is a Kotlin conversion of Chris Veness’s [geodesy](https://github.com/chrisveness/geodesy) library for JavaScript
(version 2.4.0). It has the same formulae and the same results, which its tests check against nearly 49,000 results recorded
from the original, but an API designed for Kotlin. It also fixes a number of bugs:
see [differences from the JavaScript library](docs/differences-from-js.md).

It depends only on the Kotlin standard library. It isn’t published to a repository yet. To use it from another Gradle build
on the same machine, add `includeBuild("../geodesy-kotlin")` to its `settings.gradle.kts`, and
`implementation("io.github.sfeatherstone.geodesy:geodesy-kotlin")` to its dependencies. In a multiplatform project, that goes
in the dependencies of `commonMain`.

## Platforms

This is a Kotlin Multiplatform library. Everything apart from `DmsLocale` is the same on each platform, and so are the
results, other than differences in rounding that are far too small to matter.

| Platform | Notes |
|---|---|
| JVM | Java 17 or later. It can be [used from Java](README-java.md) too. |
| Android | Uses the JVM version. |
| iOS | Devices, and simulators on Apple silicon. For use from Kotlin: see below about Swift. |
| JavaScript | For use from Kotlin/JS: nothing is exported to JavaScript or TypeScript. |

- **Locales:** `DmsLocale`, which converts numbers to and from the separators of a locale, is only for the JVM and Android.
  Elsewhere, give the separators to `Dms.toSeparators` and `Dms.fromSeparators`.
- **Swift:** `io.github.sfeatherstone.geodesy.spherical` and `io.github.sfeatherstone.geodesy.nvector` have functions with
  the same names, and Swift can’t tell which package they are from. It sees both `distanceTo(point:radius:)` and
  `distanceTo(point:radius_:)`, for example. To call the library from Swift, write Kotlin functions with distinct names for
  the calculations you need, and call those.

## Which import?

| For | Use |
|---|---|
| Distances, bearings, destinations, intersections, areas and rhumb lines on a sphere (accurate to about 0.3%) | `LatLon` with functions from `io.github.sfeatherstone.geodesy.spherical` |
| The same using vectors, with triangulation, trilateration, segments and enclosing polygons, but no rhumb lines | `LatLon` with functions from `io.github.sfeatherstone.geodesy.nvector` |
| Heights, datums, cartesian coordinates, and distances accurate to a millimetre | `GeodeticPoint` from `io.github.sfeatherstone.geodesy.ellipsoidal` |
| Modern reference frames (ITRF, ETRF, NAD83…) that change with time | `FramePoint` from `io.github.sfeatherstone.geodesy.ellipsoidal` |
| UTM, MGRS and Ordnance Survey grid references | `io.github.sfeatherstone.geodesy.grid` |
| Parsing and formatting degrees | `Dms` |

## Examples

Angles are in degrees and distances in metres. Text has a narrow space after each degree, minute and second symbol; pass
`separator = ""` to leave it out.

### On a sphere

```kotlin
import io.github.sfeatherstone.geodesy.LatLon
import io.github.sfeatherstone.geodesy.spherical.*

val cambridge = LatLon(52.205, 0.119)
val paris = LatLon.parse("48°51′25″N, 002°21′04″E")

cambridge.distanceTo(paris).roundToInt()         // 404288
cambridge.initialBearingTo(paris)?.roundToInt()  // 156
cambridge.midpointTo(paris)                      // 50.5363° N, 001.2747° E
cambridge.destinationPoint(7794.0, 300.7)        // 52.2407° N, 000.0206° E
```

Paths are either towards a point, or on a bearing:

```kotlin
import io.github.sfeatherstone.geodesy.heading
import io.github.sfeatherstone.geodesy.towards

val stansted = LatLon(51.8853, 0.2545)
val charlesDeGaulle = LatLon(49.0034, 2.5735)

intersection(stansted heading 108.547, charlesDeGaulle heading 32.435)  // 50.9078° N, 004.5084° E
LatLon(53.2611, -0.7972).crossTrackDistanceTo(LatLon(53.3206, -1.7297) towards LatLon(53.1887, 0.1334)).roundToInt()  // -308
```

### On an ellipsoid

```kotlin
import io.github.sfeatherstone.geodesy.ellipsoidal.*

val landsEnd = GeodeticPoint(50.06632, -5.71475)
val johnOGroats = GeodeticPoint(58.64402, -3.07009)

landsEnd.distanceTo(johnOGroats)?.roundToInt()      // 969954
landsEnd.geodesicTo(johnOGroats)?.finalBearing?.roundToInt()  // 11
landsEnd.toDatum(Datum.OSGB36)                      // 50.0657° N, 005.7138° W
landsEnd.toCartesian()                              // [4081822,-408481,4867527]
FramePoint(51.47788, -0.00147, frame = ReferenceFrame.ITRF2000).toFrame(ReferenceFrame.ETRF2000).format(decimals = 8)  // 51.47787826° N, 000.00147125° W
```

### Grid references

```kotlin
import io.github.sfeatherstone.geodesy.grid.*

val eiffelTower = GeodeticPoint(48.8582, 2.2945)

eiffelTower.toUtm()                                // 31 N 448252 5411933
eiffelTower.toUtm().toMgrs()                       // 31U DQ 48251 11932
Mgrs.parse("31U DQ 48251 11932").toUtm().toGeodeticPoint()  // 48.8582° N, 002.2945° E
```

### From GPS to a UK grid reference, and back

GPS gives WGS84 latitude and longitude, which is the default datum for `GeodeticPoint`. On Android these are
`location.latitude` and `location.longitude`. The National Grid uses the OSGB36 datum, and the conversion is done for you
in both directions.

```kotlin
import io.github.sfeatherstone.geodesy.ellipsoidal.*
import io.github.sfeatherstone.geodesy.grid.*

val gps = GeodeticPoint(51.500729, -0.124625)
val gridRef = gps.toOsGridRef()

gridRef                                     // TQ 30268 79643
gridRef.format(digits = 6)                  // TQ 302 796
gridRef.formatNumeric()                     // 530268.084,179643.899

gridRef.toGeodeticPoint().formatNumeric(6)  // 51.500729, -0.124625
OsGridRef.parse("TQ 30268 79643").toGeodeticPoint().formatNumeric(6)  // 51.500721, -0.124627
```

- **Accuracy:** converting between WGS84 and OSGB36 has an error of up to 3.5 metres (95%). Surveying needs Ordnance
  Survey’s OSTN15 transformation, which isn’t included.
- **Rounding:** a grid reference is the south-west corner of a square, 1 m across for 10 digits or 100 m for 6. Going back
  from text gives that corner: here, 0.9 m or 81 m from where it started. An `OsGridRef` itself is precise to 1 mm.
- **Height:** grid references don’t have one, so ignore the height of a point converted from one. `distanceTo` rejects
  points with a height, so use `copy(height = 0.0)` first.
- **Coverage:** points outside the grid, such as Paris, throw `IllegalArgumentException`. The grid is a rectangle around
  Great Britain, so places such as Dublin and Calais convert too, but the results aren’t meaningful.

### Degrees

```kotlin
import io.github.sfeatherstone.geodesy.Dms
import io.github.sfeatherstone.geodesy.DmsFormat

Dms.parse("51° 28′ 40.37″ N")                                      // 51.47788055555556
Dms.format(51.47788, DmsFormat.DEGREES_MINUTES_SECONDS)            // 051° 28′ 40″
Dms.compassPoint(24.0)                                             // NNE
```

## From Java

The library works from Java too, without the Kotlin compiler. See [README-java.md](README-java.md) for the class names and
examples.

## Conventions

- Everything is immutable. Points have `copy` where that is useful.
- Values that can’t be used, such as text that can’t be parsed or a latitude that isn’t finite, throw
  `IllegalArgumentException`. Each `parse` has a `parseOrNull`.
- If there is no answer the result is `null`: a bearing between coincident points, paths which don’t intersect, or
  Vincenty’s formula not converging for points on opposite sides of the earth.
- `==` compares points exactly. Use `isCloseTo` to allow for rounding.
- Results aren’t rounded, other than UTM coordinates to 1 nm and Ordnance Survey grid references to 1 mm.

## From JavaScript to Kotlin

| JavaScript | Kotlin |
|---|---|
| `import LatLon from 'latlon-spherical.js'` | `import io.github.sfeatherstone.geodesy.LatLon`, `import io.github.sfeatherstone.geodesy.spherical.*` |
| `import LatLon from 'latlon-nvector-spherical.js'` | `import io.github.sfeatherstone.geodesy.LatLon`, `import io.github.sfeatherstone.geodesy.nvector.*` |
| `import LatLon from 'latlon-ellipsoidal-*.js'` | `import io.github.sfeatherstone.geodesy.ellipsoidal.*` |
| `new LatLon(52, 0, 10, LatLon.datums.OSGB36)` | `GeodeticPoint(52.0, 0.0, 10.0, Datum.OSGB36)` |
| `p.toString('dms', 2)` | `p.format(DmsFormat.DEGREES_MINUTES_SECONDS, 2)` |
| `p.toString('n')` | `p.formatNumeric()` |
| `p.equals(q)` | `p == q` or `p.isCloseTo(q)` |
| `LatLon.intersection(p, 45, q, 90)` | `intersection(p heading 45.0, q heading 90.0)` |
| `LatLon.intersection(p, p2, q, q2)` | `intersection(p towards p2, q towards q2)` |
| `p.crossTrackDistanceTo(start, end)` | `p.crossTrackDistanceTo(start towards end)` |
| `p.convertDatum(LatLon.datums.OSGB36)` | `p.toDatum(Datum.OSGB36)` |
| `p.convertReferenceFrame(LatLon.referenceFrames.ETRF2000)` | `p.toFrame(ReferenceFrame.ETRF2000)` |
| `cartesian.toLatLon()`, `utm.toLatLon()` | `cartesian.toGeodeticPoint()`, `utm.toGeodeticPoint()` |
| `p.toOsGrid()`, `gridRef.toString(0)` | `p.toOsGridRef()`, `gridRef.formatNumeric()` |
| `a.plus(b)`, `a.cross(b)`, `a.negate()` | `a + b`, `a cross b`, `-a` |
| `Dms.toLat(51.5)`, `Dms.toBrng(45)` | `Dms.formatLatitude(51.5)`, `Dms.formatBearing(45.0)` |
| `Dms.separator = ''` | `separator = ""` on each call |
| `Dms.toLocale(s)`, `Dms.fromLocale(s)` | `DmsLocale.toLocale(s)`, `DmsLocale.fromLocale(s)`, for the JVM and Android |

## Development

```
./gradlew build                   # compile, lint and test, for every platform
./gradlew jvmTest                 # test on the JVM
./gradlew jsNodeTest              # test JavaScript, using Node
./gradlew iosSimulatorArm64Test   # test on an iOS simulator
./gradlew updateKotlinAbi         # record the public API in api/, after changing it on purpose
./gradlew koverHtmlReport         # test coverage, on the JVM
./gradlew verifyReference         # check that recorded results still match the JavaScript library
./gradlew generateReference       # record them again
```

Testing on iOS, which `build` does on a Mac, needs Xcode. If it fails with an error from `xcrun`, the command line tools are
selected instead: run `sudo xcode-select -s /Applications/Xcode.app`, or set `DEVELOPER_DIR` to
`/Applications/Xcode.app/Contents/Developer`. The first time also downloads the Kotlin/Native compiler, of about 1.6 GB.

`verifyReference` and `generateReference` need Node, and a copy of the JavaScript library at `../geodesy` or
`-PgeodesyJs=<path>`.
The [tests ported from the JavaScript library](docs/test-mapping.md) are listed with the reasons for any left out.

`build` fails if the public API differs from the one recorded in `api/`, so that it is never changed by accident.

## Licence

MIT, as the original: see [LICENSE](LICENSE). Most formulae and explanations are Chris Veness’s work, and are described
at [movable-type.co.uk](https://www.movable-type.co.uk/scripts/geodesy-library.html).
