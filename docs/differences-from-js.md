# Differences from the JavaScript library

This compares with geodesy 2.4.0, commit `3a4a503`. For everything else,
`src/commonTest/kotlin/io/github/sfeatherstone/geodesy/reference` checks that results are the same.

## Bugs fixed

Each of these was reproduced by running the JavaScript library. `KnownDivergencesTest` checks both its result and the one
here, other than for 11 and 12.

| # | In JavaScript | Here |
|---:|---|---|
| 1 | On an ellipsoid, `toNvector()` drops the height, and `Nvector.toLatLon()` loses the datum. | Both are kept. |
| 2 | Vincenty’s `destinationPoint()` loses the datum. | It is kept. |
| 3 | `Utm.toMgrs()` changes the datum to WGS84. | It is kept. |
| 4 | `toUtm(zone)` checks that easting and northing are in the usual range only if a zone is given, which is when they might not be. | Not checked, as they can’t be out of range otherwise. |
| 5 | Converting between ITRF and WGS84 frames gives a point still labelled with the original frame. | It has the new frame. The ellipsoid also changes, which alters height by up to 0.1 mm. |
| 6 | Converting between 44 of the 144 pairs of reference frames crashes, such as NAD83 to GDA94. | Goes via another frame. For this, WGS84 (G1762 and G1674) is taken as ITRF2008, and WGS84 (G1150) as ITRF2000. |
| 7 | For n-vectors, `intersection()` of two paths given by end points can return the intersection on the far side of the earth, as it counts one end point twice and leaves another out. | The one nearer to the paths. |
| 8 | A cartesian point on the polar axis converts to latitude 0°, height −6,378,137 m. | Latitude ±90°, and the right height. |
| 9 | Spherical `distanceTo()` is `NaN` for some points on exactly opposite sides of the earth. | Half of the circumference. |
| 10 | Spherical `destinationPoint()` throws an error for some destinations at a pole. | Gives the pole. |
| 11 | `areaOf()` changes the caller’s array while it runs. | Lists are never changed. |
| 12 | Spherical `areaOf()` is wrong if an edge of the polygon passes exactly over a pole. | **Not fixed.** `io.github.sfeatherstone.geodesy.nvector.areaOf` doesn’t have this problem. |
| 13 | `Dms.toLocale()` and `Dms.fromLocale()` convert only the first number, so not the longitude of a point. | All numbers are converted. |
| 14 | `toUtm()` at longitude 180° throws an error, for zone 61. | Zone 1, as for −180°. |
| 15 | Points near 84°N at the edges of Svalbard’s wide zones can’t be converted to MGRS, as their northing is more than 9,329,006 m. | The limit is 9,331,738 m, the northing of the furthest such point. |
| 16 | `OsGridRef.parse()` rejects squares starting with J or O, though `toString()` gives them. These are at sea, in the east of the grid. | They are accepted. |
| 17 | `Dms.toBrng()` replaces 360 with 0 anywhere in the number, so 123.36° gives `123.00°`. | Only a bearing of 360° becomes 0°. |
| 18 | `Dms.parse()` treats text before a number as a zero, so `x45` gives 0.75°. | Not valid. |
| 19 | `OsGridRef.toString()` with 12, 14 or 16 digits often has a last digit that is one too low. | The right digits. |
| 20 | `toUtm(zone)` ignores the zone it is given for some points in Norway and Svalbard. | The zone given is used. |
| 21 | `Mgrs.parse()` accepts malformed text, and can misread it: `31UDQ123` gives easting 10000 and northing 30000. | Not valid. This includes easting and northing with different numbers of digits. |
| 22 | `equals()` is false for the same point at longitudes 180° and −180°. | `isCloseTo` is true. `==` is exact, so it is false. |
| 23 | Converting a point to the datum that it is already in moves it by up to 14 mm, as it goes via WGS84. | The same point. |
| 24 | `centreOf()` gives the point on the opposite side of the earth for some very wide polygons, if the first vertex is more than 90° from the centre. | The centre nearer to the vertices. |

## Behaviour that is different by design

- **`equals` is exact.** In JavaScript it allows for a small difference. Use `isCloseTo` for that, with a tolerance.
- **No answer is `null`**, rather than `NaN`.
- **Vincenty’s results aren’t rounded.** JavaScript rounds distances to 1 mm and bearings to 7 decimals of a degree.
- **Convergence and scale** are properties of `Utm`, rather than of a point converted from it. They are calculated from
  the easting and northing, so are also available for coordinates that were parsed.
- **`Ned.elevation` is 0 if there is no difference in position**, where JavaScript has `NaN`.
- **Paths can be mixed.** Spherical `intersection` accepts one path on a bearing and another towards a point.
- **Grid references** are accepted in lower case, for MGRS as well as OS. `OsGridRef.parse` also accepts what `format`
  and `formatNumeric` give for positions more precise than a metre.
- **The separator** between degrees, minutes and seconds is a parameter, not a global setting.
- **`toLocale` and `fromLocale`** are in `DmsLocale`, for the JVM and Android only. `Dms.toSeparators` and
  `Dms.fromSeparators` do the same with the decimal and grouping separators given.

## Left out

- Text where a number is expected, and numbers where text is.
- `{ lat, lon }` and GeoJSON objects in place of a point. `LatLon.toGeoJson()` is included.
- The synonyms `latitude`, `lng`, `longitude` and `centerOf`.
- Changing a point’s values. Use `copy`.
- The deprecated parameter of `Cartesian.toLatLon(ellipsoid)`.

## Limitations in common

These are the same in both, and come from the published formulae or parameters.

- Reversing a Helmert transformation by negating its parameters is approximate. Converting to another datum and back can
  move a point by up to 14 mm, for the datums included here.
- Converting WGS84 to OSGB36 has an error of up to 3.5 metres (95%). Ordnance Survey’s OSTN15 transformation is more
  accurate, but isn’t included.
- OS grid references are exact to the millimetre when converted to OSGB36 latitude and longitude and back between
  eastings of 150 km and 650 km. The error is up to 10 mm at the western edge of the grid, out at sea.
- The published dimensions of the Airy 1830 ellipsoid are not quite consistent with its flattening. Converting an OSGB36
  n-vector to cartesian coordinates and back changes height by up to 0.24 mm.
- For points almost on opposite sides of the earth, Vincenty’s formula doesn’t converge, so there is no result.
