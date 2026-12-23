# geodesy from Java

This library is written in Kotlin and can be used from Java 17 or later, and on Android. This page covers what is different
in Java. See the [README](README.md) for what the library does and which kind of point to use.

It needs the Kotlin standard library, which Gradle and Maven add for you. You don’t need the Kotlin compiler or plugin.

The library is also for other platforms, so the part for Java has its own name, `geodesy-kotlin-jvm`. Gradle finds that by
itself from `io.github.sfeatherstone.geodesy:geodesy-kotlin`. Maven doesn’t, so there you will need to use
`geodesy-kotlin-jvm` once the library is published.

## Finding things

Most calculations in Kotlin are extension functions, such as `cambridge.distanceTo(paris)`. In Java they are static
methods, with the point as the first argument: `distanceTo(cambridge, paris)`. These are the classes that have them:

| Class | For |
|---|---|
| `io.github.sfeatherstone.geodesy.spherical.Spherical` | Distances, bearings, destinations, intersections, areas and rhumb lines on a sphere |
| `io.github.sfeatherstone.geodesy.nvector.NvectorSpherical` | The same using vectors, with triangulation, trilateration, segments and enclosing polygons |
| `io.github.sfeatherstone.geodesy.ellipsoidal.Ellipsoidal` | Accurate distances and bearings on an ellipsoid (Vincenty), and n-vectors |
| `io.github.sfeatherstone.geodesy.grid.Grid` | Converting points to UTM and Ordnance Survey grid references |
| `io.github.sfeatherstone.geodesy.ellipsoidal.EllipsoidalPoints` | Formatting a `GeodeticPoint` or `FramePoint` with fewer arguments. This one is only for Java |
| `io.github.sfeatherstone.geodesy.Geodesy` | Paths, for intersections and distances from a path, and constants such as `METRES_PER_MILE` |

Everything else is an ordinary method, constructor or constant: `gridRef.toGeodeticPoint()`, `Dms.parse(text)`,
`Datum.OSGB36`. Properties have getters, such as `point.getLat()`.

## Examples

Angles are in degrees and distances in metres. Text has a narrow space after each degree, minute and second symbol.

### On a sphere

```java
import io.github.sfeatherstone.geodesy.LatLon;
import io.github.sfeatherstone.geodesy.spherical.Spherical;

import static io.github.sfeatherstone.geodesy.Geodesy.heading;
import static io.github.sfeatherstone.geodesy.Geodesy.towards;

LatLon cambridge = new LatLon(52.205, 0.119);
LatLon paris = LatLon.parse("48°51′25″N, 002°21′04″E");

Math.round(Spherical.distanceTo(cambridge, paris));       // 404288
Math.round(Spherical.initialBearingTo(cambridge, paris)); // 156
Spherical.midpointTo(cambridge, paris);                   // 50.5363° N, 001.2747° E
Spherical.destinationPoint(cambridge, 7794.0, 300.7);     // 52.2407° N, 000.0206° E

LatLon stansted = new LatLon(51.8853, 0.2545);
LatLon charlesDeGaulle = new LatLon(49.0034, 2.5735);

Spherical.intersection(heading(stansted, 108.547), heading(charlesDeGaulle, 32.435)); // 50.9078° N, 004.5084° E
Math.round(Spherical.crossTrackDistanceTo(paris, towards(stansted, charlesDeGaulle))); // 21783
```

### On an ellipsoid

```java
import io.github.sfeatherstone.geodesy.ellipsoidal.*;

GeodeticPoint landsEnd = new GeodeticPoint(50.06632, -5.71475);
GeodeticPoint johnOGroats = new GeodeticPoint(58.64402, -3.07009);

Math.round(Ellipsoidal.distanceTo(landsEnd, johnOGroats)); // 969954
landsEnd.toDatum(Datum.OSGB36);                            // 50.0657° N, 005.7138° W
landsEnd.toCartesian();                                    // [4081822,-408481,4867527]
```

### From GPS to a UK grid reference, and back

The [notes in the README](README.md#from-gps-to-a-uk-grid-reference-and-back) about accuracy apply here too.

```java
import io.github.sfeatherstone.geodesy.ellipsoidal.EllipsoidalPoints;
import io.github.sfeatherstone.geodesy.ellipsoidal.GeodeticPoint;
import io.github.sfeatherstone.geodesy.grid.Grid;
import io.github.sfeatherstone.geodesy.grid.OsGridRef;

GeodeticPoint gps = new GeodeticPoint(51.500729, -0.124625);
OsGridRef gridRef = Grid.toOsGridRef(gps);

gridRef.toString();                                               // TQ 30268 79643
gridRef.format(6);                                                // TQ 302 796
EllipsoidalPoints.formatNumeric(gridRef.toGeodeticPoint(), 6);    // 51.500729, -0.124625

OsGridRef parsed = OsGridRef.parse("TQ 30268 79643");
EllipsoidalPoints.formatNumeric(parsed.toGeodeticPoint(), 6);     // 51.500721, -0.124627
```

### Degrees

```java
import io.github.sfeatherstone.geodesy.Dms;
import io.github.sfeatherstone.geodesy.DmsFormat;

Dms.parse("51° 28′ 40.37″ N");                           // 51.47788055555556
Dms.format(51.47788, DmsFormat.DEGREES_MINUTES_SECONDS); // 051° 28′ 40″
Dms.compassPoint(24.0);                                  // NNE
```

## Things to know

- **Optional arguments** can be left off from the end only. `new GeodeticPoint(51.5, -0.1)` works, but to give a datum you
  must also give the height: `new GeodeticPoint(51.5, -0.1, 0.0, Datum.OSGB36)`.
- **No answer is `null`.** Methods that may have none, such as `initialBearingTo`, return `Double` rather than `double`.
  Keep the result as a `Double` and check it: assigning `null` to a `double` throws `NullPointerException`. These methods
  are marked `@Nullable`, so most editors warn you.
- **Invalid values** throw `IllegalArgumentException`, and passing `null` where it isn’t allowed throws
  `NullPointerException`. Each `parse` has a `parseOrNull`.
- **Vectors** use method names for operators: `a.plus(b)`, `a.minus(b)`, `a.times(2.0)`, `a.div(2.0)`, `a.unaryMinus()`.
- **`equals`** compares points exactly. Use `isCloseTo` to allow for rounding.
- **To change one value** of a `GeodeticPoint`, give `copy` everything up to it: `p.copy(p.getLat(), p.getLon(), 0.0)`
  sets the height and keeps the datum.
