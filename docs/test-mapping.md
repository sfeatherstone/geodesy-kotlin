# Tests ported from the JavaScript library

The JavaScript library (geodesy 2.4.0, commit `3a4a503`) has 1,222 tests. 970 of them are ported, with the same names
and expected values except as listed below. The other 252 check things that don’t exist in Kotlin, such as rejecting
values of the wrong type, which the compiler now does.

| JavaScript | Kotlin | Tests | Ported | Not ported | Added |
|---|---|---:|---:|---:|---:|
| `dms-tests.js` | `DmsTest` | 276 | 252 | 24 | 21 |
| `latlon-ellipsoidal-datum-tests.js` | `DatumTest` | 25 | 20 | 5 | 124 |
| `latlon-ellipsoidal-referenceframe-tests.js` | `FramePointTest` | 46 | 28 | 18 | 158 |
| `latlon-ellipsoidal-tests.js` | `GeodeticPointTest` | 99 | 47 | 52 | 23 |
| `latlon-ellipsoidal-vincenty-tests.js` | `VincentyTest` | 88 | 85 | 3 | 15 |
| `latlon-nvector-ellipsoidal-tests.js` | `NvectorTest` | 99 | 97 | 2 | 12 |
| `latlon-nvector-spherical-tests.js` | `LatLonNvectorSphericalTest` | 210 | 152 | 58 | 2 |
| `latlon-spherical-tests.js` | `LatLonSphericalTest` | 191 | 120 | 71 | 1 |
| `os-gridref-tests.js` | `OsGridRefTest` | 40 | 39 | 1 | 119 |
| `utm-mgrs-tests.js` | `UtmMgrsTest` | 120 | 113 | 7 | 32 |
| `vector3d-tests.js` | `Vector3dTest` | 28 | 17 | 11 | 5 |

This table was made by comparing the names of the tests that each suite ran. In Kotlin these are the names given to `cases`,
which most test functions have several of, so Gradle reports fewer tests than this. As well as these, `LatLonTest`,
`DefaultsTest`, `NumbersTest`, `DecimalTest` and `ReadmeTest` are only in Kotlin, and
`src/commonTest/kotlin/io/github/sfeatherstone/geodesy/reference` compares results with those recorded from JavaScript.
`JavaApiTest` and `src/jvmTest/java` check that the library is convenient to use from Java.

Tests are in `src/commonTest`, to run on every platform, except for those that need Java: `JavaApiTest`, `DmsLocaleTest`,
`DecimalTest`, which compares with `BigDecimal`, and `ReadmeSourceTest`, which reads files.

## Ported with different expectations

| Test | Difference |
|---|---|
| `LatLonSphericalTest`: `brng+end 1a`, `brng+end 1b` | JavaScript refuses to mix a path by bearing with a path by end point. That works here, so these check the result. |
| `LatLonSphericalTest`: `rounding: φ3 requires clamp #71` | The destination is the South Pole, where any longitude is right, so only latitude is checked. |
| `UtmMgrsTest`: `northing N fail` | Uses 9,340 km in place of 9,330 km, which is a valid northing in Svalbard ([difference 15](differences-from-js.md)). |
| `UtmMgrsTest`: `bergen convergence`, `bergen scale` | Read from the `Utm`, as points don’t have them. |
| `VincentyTest`: distances and bearings | Rounded by the test, to 1 mm and 7 decimals, as this library doesn’t round them. |
| All: `JS equals` | Checks that two equal points are separate objects. |

Sections were renamed where a name isn’t allowed in Kotlin or would clash, such as `toString` to `string formats`.

## Not ported

| Reason | Tests | |
|---|---:|---|
| Wrong type | 140 | Values of the wrong type, null or missing, which don’t compile. |
| Setter | 40 | Values can’t be changed. Use `copy` instead. |
| Object literal | 18 | `{ lat, lon }` and similar in place of a point. |
| Synonym | 16 | `latitude`, `lng`, `longitude` and `centerOf` are only available as `lat`, `lon` and `centreOf`. |
| Text as a number (or number as text) | 15 | Kotlin has numbers for the constructor and text for `parse`. |
| Read by most tests | 8 | `lat` and `lon` getters. |
| Constant | 6 | `metresToMiles` and so on. These are now `METRES_PER_MILE` and `METRES_PER_NAUTICAL_MILE`. |
| GeoJSON | 5 | GeoJSON objects in place of a point. Writing GeoJSON is supported. |
| Tested in LatLonTest | 2 | Writing GeoJSON, which is the same for both kinds of calculation. |
| Tested in DatumTest | 1 | The list of ellipsoids. |
| Deprecated parameter | 1 | JavaScript’s deprecated `toLatLon(ellipsoid)`. The datum of the cartesian point is used. |

### `dms-tests.js`

- **0°** — text as a number (or number as text): `parse num 0`, `output str 0`
- **output variations** — wrong type: `output dms x`, `output dms x,6`
- **compass points** — wrong type: `bad precision`
- **misc** — text as a number (or number as text): `toLat str`, `toLon str`, `toBrng str`
- **misc** — wrong type: `toLat xxx`, `toLon xxx`, `toBrng xxx`
- **parse failures** — wrong type: `parse null`, `parse obj`, `parse true`, `parse false`
- **convert failures** — text as a number (or number as text): `output 0 0 0 0`
- **convert failures** — wrong type: `output xxx` ×2, `output ""`, `output " "`, `output null`, `output obj`, `output true`, `output false`

### `latlon-ellipsoidal-datum-tests.js`

- **valid datum** — wrong type: `constructor`, `parse`
- **convert datum (Greenwich)** — wrong type: `convert fails`
- **equals** — wrong type: `equals (fail)`
- **cartesian** — wrong type: `toLatLon fail`

### `latlon-ellipsoidal-referenceframe-tests.js`

- **constructor** — wrong type: `bad TRF fail`, `bad epoch fail`
- **@examples** — text as a number (or number as text): `parse p1`
- **@examples** — object literal: `parse p3`
- **parse** — text as a number (or number as text): `parse lat+lon`, `parse lat+lon+epoch`
- **parse fail** — wrong type: `empty`, `l,l bad TRF` ×2, `l/l bad TRF` ×2
- **convertReferenceFrame fail** — wrong type: `no TRF` ×2
- **Cartesian constructor fail** — wrong type: `empty` ×2
- **Cartesian setter fail** — setter: `bad TRF`, `bad epoch`
- **Cartesian.toLatLon fail** — wrong type: `empty`

### `latlon-ellipsoidal-tests.js`

- **constructor** — wrong type: `non-numeric lat fail`, `non-numeric lon fail`, `non-numeric height fail`
- **parse** — text as a number (or number as text): `@example p1`, `numeric lat, long`, `numeric lat, long, h`
- **parse** — object literal: `@example p3`, `@example p4`, `{ lat, lon }`, `{ lat, lon }, h`, `{ "lat", "lon" }`, `{ "lat", "lon" }, h`, `{ lat, lng }`, `{ lat, lng }, h`, `{ lat, lon, h }`, `{ lat’de, long’de }`, `{ lat’de, long’de }, h`
- **parse** — geojson: `GeoJSON`, `GeoJSON w/h`, `GeoJSON, h`
- **parse fail** — wrong type: `empty`, `single arg num`, `empty object`, `invalid object 1`, `invalid object 2`, `invalid lat,lon`
- **getters/setters** — synonym: `get latitude`, `get lng`, `get longitude`
- **getters/setters** — setter: `set lat`, `set latitude`, `set lon`, `set lng`, `set longitude`, `set height`, `set lat fail text`, `set lat fail null`, `set latitude fail text`, `set latitude fail null`, `set lon fail text`, `set lon fail null`, `set lng fail text`, `set lng fail null`, `set longitude fail text`, `set longitude fail null`, `set height fail text`, `set height fail null`
- **getters/setters** — tested in datumtest: `get ellipsoids`
- **equals** — wrong type: `equals fail`
- **cartesian** — deprecated parameter: `toLatLon w/ ellipse`
- **cartesian** — wrong type: `toLatLon fail (null)`, `toLatLon fail (str)`

### `latlon-ellipsoidal-vincenty-tests.js`

- **UK** — wrong type: `inverse distance (fail)`, `inverse init brng (fail)`, `inverse final brng (fail)`

### `latlon-nvector-ellipsoidal-tests.js`

- **deltaTo** — wrong type: `fail`
- **destinationPoint** — wrong type: `fail`

### `latlon-nvector-spherical-tests.js`

- **constructor fail** — wrong type: `non-numeric lat fail`, `non-numeric lon fail`
- **getters/setters** — read by most tests: `lat` ×2, `lon` ×2
- **getters/setters** — synonym: `latitude` ×2, `lng` ×2, `longitude` ×2
- **getters/setters** — constant: `metresToKm`, `metresToMiles`, `metresToNauticalMiles`
- **setters (fail)** — setter: `lat text`, `lat null`, `latitude text`, `latitude null`, `lon text`, `lon null`, `lgn text`, `lgn null`, `longitude text`, `longitude null`
- **toString** — wrong type: `bad fmt`
- **dist/brng/dest fails** — wrong type: `distance (fail p)` ×2, `distance (fail r)`, `init brng (fail)`, `final brng (fail)`, `midpoint (fail)`, `int.point (fail)`, `int.point.ch (fail)`, `dest (fail d)` ×2, `dest (fail b)` ×2, `dest (fail r)` ×2
- **intersection by bearings** — wrong type: `bad point 1`, `bad point 2`, `int’n (fail 1)`, `int’n (fail 2)`, `int’n (fail 3)`, `int’n (fail 4)`
- **cross-track / along-track** — wrong type: `cross-track (fail)` ×4, `along-track (fail)` ×2
- **area / centre / enclosed (polygon-based)** — synonym: `centerOf (en-us)`
- **area / centre / enclosed (polygon-based)** — wrong type: `centreOf (fail)`, `enclosed (fail 1)`, `enclosed (fail 2)`
- **misc** — wrong type: `equals (fail)`
- **misc** — tested in latlontest: `toGeoJSON`

### `latlon-spherical-tests.js`

- **@examples** — text as a number (or number as text): `parse p1`, `parse p6`
- **@examples** — object literal: `parse p7`
- **@examples** — geojson: `parse p8`
- **constructor fail** — wrong type: `non-numeric lat fail`, `non-numeric lon fail`
- **parse fail** — wrong type: `empty`, `single arg num`, `invalid object 1`, `invalid object 2`, `null 1`, `null 2`, `null 3`
- **getters/setters** — read by most tests: `lat` ×2, `lon` ×2
- **getters/setters** — synonym: `latitude` ×2, `lng` ×2, `longitude` ×2
- **getters/setters** — constant: `metresToKm`, `metresToMiles`, `metresToNauticalMiles`
- **setters (fail)** — setter: `lat text`, `lat null`, `latitude text`, `latitude null`, `lon text`, `lon null`, `lgn text`, `lgn null`, `longitude text`, `longitude null`
- **toString** — wrong type: `bad fmt`
- **alternate point formats** — object literal: `distance {lat,lon}`, `distance {lat,lng}`, `distance {latitude,longitude}`, `distance {x,y} fails`, `object (fail)`
- **alternate point formats** — geojson: `distance GeoJSON`
- **alternate point formats** — wrong type: `string (fail)`
- **dist/brng/dest fails** — wrong type: `distance (fail p)` ×2, `distance (fail r)`, `init brng (fail)`, `final brng (fail)`, `midpoint (fail)`, `int.point (fail)`, `dest’n (fail dist)`, `dest’n (fail brng)`, `dest’n (fail rad)`
- **intersection** — wrong type: `bad point 1`, `bad point 2`, `int’n (fail 1)`, `int’n (fail 2)`, `int’n (fail 3)`, `int’n (fail 4)`
- **cross-track / along-track** — wrong type: `cross-track (fail)` ×4, `along-track (fail)` ×2
- **rhumb lines** — wrong type: `distance err`, `bearing err`, `midpoint err`
- **misc** — wrong type: `equals (fail)`
- **misc** — tested in latlontest: `toGeoJSON`

### `os-gridref-tests.js`

- **constructor fail** — wrong type: `texts`

### `utm-mgrs-tests.js`

- **UTM constructor fail** — wrong type: `hemisphere fail`, `zone fail`
- **MGRS constructor fail** — wrong type: `bad zone`, `bad easting`, `bad northing`, `too far north`
- **MGRS parse** — wrong type: `parse fail 1`

### `vector3d-tests.js`

- **constructor fail** — wrong type: `texts`
- **methods** — text as a number (or number as text): `times str`
- **fails** — wrong type: `plus`, `minus`, `times`, `dividedBy`, `dot`, `cross`, `angleTo` ×2, `rotateAround`
