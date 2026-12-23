/*
 * Records results from the original JavaScript geodesy library, for the Kotlin comparison tests.
 *
 *   node reference/generate.mjs --source ../geodesy           write src/commonTest/resources/reference/*.json
 *   node reference/generate.mjs --source ../geodesy --check   compare against the recorded files instead
 *
 * Each file holds { function: [ { in: [ ... ], out: ... }, ... ] }. Points are [ lat, lon ] or
 * [ lat, lon, height ]; "no answer" (NaN / null) is null; a thrown error is { "error": message }.
 *
 * Inputs come from a fixed seed plus hand-picked edge cases, so output is reproducible. Cases where
 * the JavaScript is known to be wrong go to divergences.json, tagged with the number used in
 * docs/differences-from-js.md; everything in the other files must be matched by the Kotlin library.
 */
import { execFileSync } from 'node:child_process';
import { mkdirSync, readFileSync, readdirSync, writeFileSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';

const args = process.argv.slice(2);
const check = args.includes('--check');
const source = resolve(args.includes('--source') ? args[args.indexOf('--source') + 1] : '../geodesy');
const outDir = join(dirname(fileURLToPath(import.meta.url)), '../src/commonTest/resources/reference');
const SEED = 20261222;

const load = file => import(pathToFileURL(join(source, file)).href);

const { default: Dms }                                                      = await load('dms.js');
const { default: Vector3d }                                                 = await load('vector3d.js');
const { default: LatLonS }                                                  = await load('latlon-spherical.js');
const { default: LatLonN, Nvector: NvectorS }                               = await load('latlon-nvector-spherical.js');
const { default: LatLonE, Cartesian }                                       = await load('latlon-ellipsoidal.js');
const { default: LatLonD, Cartesian: CartesianD, datums }                   = await load('latlon-ellipsoidal-datum.js');
const { default: LatLonF, Cartesian: CartesianF }                           = await load('latlon-ellipsoidal-referenceframe.js');
const { default: LatLonV }                                                  = await load('latlon-ellipsoidal-vincenty.js');
const { default: LatLonNE, Nvector: NvectorE, Cartesian: CartesianN, Ned }  = await load('latlon-nvector-ellipsoidal.js');
const { default: Utm, LatLon: LatLonU }                                     = await load('utm.js');
const { default: Mgrs, Utm: UtmM, LatLon: LatLonM }                         = await load('mgrs.js');
const { default: OsGridRef, LatLon: LatLonOs }                              = await load('osgridref.js');

Dms.separator = '';

// ---- helpers

let seed = SEED;
const random = () => (seed = (seed * 48271) % 2147483647) / 2147483647;      // Lehmer generator
const between = (min, max) => min + random() * (max - min);
const pick = list => list[Math.floor(random() * list.length)];
const times = (n, f) => Array.from({ length: n }, (_, i) => f(i));
const round = (x, dp) => Number(x.toFixed(dp));

const files = {};
const divergences = {};

/** Runs f, giving null for "no answer" and { error } if it throws. */
function run(f) {
    try {
        const out = f();
        return out === undefined || Number.isNaN(out) ? null : out;
    } catch (e) {
        return { error: e.message };
    }
}
function record(file, fn, inputs, f) {
    files[file] ??= {};
    files[file][fn] = inputs.map(input => ({ in: input, out: run(() => f(...input)) }));
}
function diverge(id, inputs, f) {
    divergences[id] = inputs.map(input => ({ in: input, out: run(() => f(...input)) }));
}

const ll = p => p === null ? null : [ p.lat, p.lon ];
const llh = p => [ p.lat, p.lon, p.height ];
const xyz = v => [ v.x, v.y, v.z ];
const orNull = x => Number.isNaN(x) ? null : x;

const S = p => new LatLonS(...p);
const N = p => new LatLonN(...p);

// ---- inputs

const randomPoint = () => [ round(Math.asin(between(-1, 1)) * 180 / Math.PI, 6), round(between(-180, 180), 6) ];
const near = ([ lat, lon ], d) => [ Math.max(-90, Math.min(90, lat + between(-d, d))), lon + between(-d, d) ];
const edgePoints = [
    [ 0, 0 ], [ 0, 90 ], [ 0, 180 ], [ 0, -180 ], [ 0, -90 ], [ 90, 0 ], [ -90, 0 ], [ 89.999, 45 ], [ -89.999, -135 ],
    [ 1, 1 ], [ -1, -1 ], [ 45, 45 ], [ 51.47788, -0.00147 ], [ 30, 179.999 ], [ 30, -179.999 ],
];
const samePoint = (p, q) => Math.abs(p[0] - q[0]) < 1e-9 && (Math.abs(p[1] - q[1]) < 1e-9 || Math.abs(p[0]) == 90);
/** Within ~0.0001° of antipodal, where bearings, midpoints etc are arbitrary. */
const antipodal = (p, q) => N(p).toNvector().plus(N(q).toNvector()).length < 2e-6;
const edgePairs = edgePoints.flatMap(p => edgePoints.map(q => [ p, q ]));
const randomPairs = [ ...times(400, () => [ randomPoint(), randomPoint() ]), ...times(100, () => {
    const p = randomPoint();
    return [ p, near(p, pick([ 1, 0.01, 0.0001 ])) ];
}) ];
const pairs = [ ...edgePairs, ...randomPairs ];
const properPairs = pairs.filter(([ p, q ]) => !antipodal(p, q));
const points = [ ...edgePoints, ...times(400, randomPoint) ];
const bearing = () => round(between(0, 360), 4);
const radii = [ 6371e3, 6371e3, 6371e3, 3959, 1 ];

// ================================================================ dms

const degreeText = times(120, () => {
    const d = Math.floor(between(0, 180)), m = Math.floor(between(0, 60)), s = round(between(0, 60), 3);
    const text = pick([
        `${d + m / 60}`, `${d}°`, `${d}° ${m}′`, `${d}°${m}.5′`, `${d}° ${m}′ ${s}″`, `${d}°${m}'${s}"`, `${d} ${m} ${s}`,
        `${d}º ${m}’ ${s}”`, `${d}:${m}:${s}`, ` ${d}°${m}′${s}″ `,
    ]);
    return [ pick([ '', '-' ]) + text.trim() + pick([ '', 'N', 'S', 'E', 'W', ' N', ' s', ' e', ' W' ]) ];
});
record('dms', 'parse', [
    ...degreeText, ...[ '', ' ', '-', '°', 'x', 'xxx', '0 0 0 0', '1e2', '0.0', '-0', '.5', '5.', '+5', '1,5', '185', '-365', 'N', '45N', '45NE',
        '45°45′', '1.2.3', '12abc', '45 45.756', '0033709W', '39 13 26.71220(N)', ' 45°45′45.36″ ' ].map(s => [ s ]),
], s => Dms.parse(s));

const degrees = [
    0, 1, 9.1525, 10, 45.7626, 51.99999999999999, 51.19999999999999, 59.99999999, 90, 99.99999, 100, 179.99999999, 180, 359.99999, 359.9999999,
    360, 1.00005, 0.00005, 0.5, 2.5, 1 / 3, -0.00001, -51.2, -180, -190, 190, 225, -225, 450, -450,
    ...times(150, () => round(between(-400, 400), pick([ 0, 2, 6, 12 ]))),
];
const formatInputs = degrees.flatMap(d => [ [ 'd', null ], [ 'dm', null ], [ 'dms', null ], [ 'd', 0 ], [ 'dm', 5 ], [ 'dms', 3 ] ]
    .map(([ format, dp ], i) => [ d, format, dp, i % 2 ? '\u202f' : '' ]));
const formatted = fn => (d, format, dp, separator) => {
    Dms.separator = separator;
    const out = Dms[fn](d, format, dp ?? undefined);
    Dms.separator = '';
    return out;
};
for (const fn of [ 'toDms', 'toLat', 'toLon' ]) record('dms', fn, formatInputs, formatted(fn));
const contains360 = ([ d, ...rest ]) => formatted('toDms')(Dms.wrap360(d), ...rest).includes('360');
record('dms', 'toBrng', formatInputs.filter(i => !contains360(i)), formatted('toBrng'));
diverge('17-bearing-containing-360', [ [ 123.36, 'd', null, '' ], [ 0.36, 'd', null, '' ], ...formatInputs.filter(contains360) ], formatted('toBrng'));
diverge('18-parse-ignores-leading-text', [ 'x45', '(52°)', 'lat 51 28', 'abc 7' ].map(s => [ s ]), s => Dms.parse(s));
record('dms', 'compassPoint', [ ...degrees, 11.25, 33.75, 348.75, 22.5, 45, 337.5 ].flatMap(d => [ 1, 2, 3 ].map(p => [ d, p ])), Dms.compassPoint);
for (const fn of [ 'wrap90', 'wrap180', 'wrap360' ]) {
    record('dms', fn, [ ...times(41, i => [ i * 45 - 900 ]), ...times(200, () => [ between(-1000, 1000) ]) ], Dms[fn]);
}

// the library uses the default locale; force it, so that several can be recorded
const toLocaleString = Number.prototype.toLocaleString;
const withLocale = (locale, f) => {
    Number.prototype.toLocaleString = function(l, options) { return toLocaleString.call(this, l ?? locale, options); };
    try { return f(); } finally { Number.prototype.toLocaleString = toLocaleString; }
};
record('dms', 'toLocale', [ 'en', 'de', 'fr' ].flatMap(l => [ '123,456.789', '51°28′40.12″N', '51.4779°N', '51°N' ].map(s => [ s, l ])),
    (s, l) => withLocale(l, () => Dms.toLocale(s)));
record('dms', 'fromLocale', [
    [ '123,456.789', 'en' ], [ '51°28′40.12″N', 'en' ], [ '123.456,789', 'de' ], [ '51°28′40,12″N', 'de' ], [ '51,4779°N', 'fr' ], [ '51°N', 'fr' ],
], (s, l) => withLocale(l, () => Dms.fromLocale(s)));
diverge('13-locale-converts-first-number-only', [
    [ 'toLocale', '51.4779°N, 000.0015°W', 'de' ], [ 'fromLocale', '51,4779°N, 000,0015°W', 'de' ],
], (fn, s, l) => withLocale(l, () => Dms[fn](s)));

// ================================================================ vector3d

const vector = () => times(3, () => between(-10, 10));
const V = v => new Vector3d(...v);
const vectorPairs = [ [ [ 1, 0, 0 ], [ 0, 1, 0 ] ], [ [ 0, 0, 0 ], [ 1, 2, 3 ] ], [ [ 1, 2, 3 ], [ 1, 2, 3 ] ], ...times(150, () => [ vector(), vector() ]) ];
record('vector3d', 'plus', vectorPairs, (a, b) => xyz(V(a).plus(V(b))));
record('vector3d', 'minus', vectorPairs, (a, b) => xyz(V(a).minus(V(b))));
record('vector3d', 'cross', vectorPairs, (a, b) => xyz(V(a).cross(V(b))));
record('vector3d', 'dot', vectorPairs, (a, b) => V(a).dot(V(b)));
record('vector3d', 'angleTo', vectorPairs, (a, b) => V(a).angleTo(V(b)));
record('vector3d', 'angleToAbout', vectorPairs.map(([ a, b ]) => [ a, b, vector() ]), (a, b, n) => V(a).angleTo(V(b), V(n)));
record('vector3d', 'times', vectorPairs.map(([ a ]) => [ a, between(-5, 5) ]), (a, x) => xyz(V(a).times(x)));
record('vector3d', 'dividedBy', vectorPairs.map(([ a ]) => [ a, between(0.1, 5) ]), (a, x) => xyz(V(a).dividedBy(x)));
record('vector3d', 'rotateAround', vectorPairs.map(([ a, b ]) => [ a, b, between(-360, 360) ]), (a, b, x) => xyz(V(a).rotateAround(V(b), x)));
record('vector3d', 'negate', vectorPairs.map(([ a ]) => [ a ]), a => xyz(V(a).negate()));
record('vector3d', 'unit', vectorPairs.map(([ a ]) => [ a ]), a => xyz(V(a).unit()));
record('vector3d', 'length', vectorPairs.map(([ a ]) => [ a ]), a => V(a).length);
record('vector3d', 'toString', vectorPairs.map(([ a ], i) => [ a, i % 6 ]), (a, dp) => V(a).toString(dp));

// ================================================================ spherical

const pointText = [
    ...times(100, () => { const p = N(randomPoint()); return [ p.toString(pick([ 'd', 'dm', 'dms', 'n' ]), pick([ 0, 2, 4 ])) ]; }),
    ...[ '51.47788, -0.00147', '51°28′40″N, 000°00′05″W', '0,0', '91, 181', 'cam, bridge', '51.5', '', ',' ].map(s => [ s ]),
];
const parsed = f => { const p = f(); if (Number.isNaN(p.lat) || Number.isNaN(p.lon)) throw new Error('invalid'); return ll(p); };
record('spherical', 'parse', pointText, s => parsed(() => LatLonS.parse(s)));
const toStringInputs = points.slice(0, 150).flatMap(p => [ [ 'd', null ], [ 'dm', null ], [ 'dms', null ], [ 'n', null ], [ 'dms', 2 ], [ 'n', 0 ] ].map(f => [ p, ...f ]));
record('spherical', 'toString', toStringInputs, (p, format, dp) => S(p).toString(format, dp ?? undefined));
record('spherical', 'constructor', times(200, () => [ [ between(-400, 400), between(-800, 800) ] ]), p => ll(S(p)));
const sameAcrossAntimeridian = ([ p, q ]) => p[0] == q[0] && Math.abs(p[1] - q[1]) == 360;
record('spherical', 'equals', edgePairs.filter(s => !sameAcrossAntimeridian(s)), (p, q) => S(p).equals(S(q)));
diverge('22-equals-across-antimeridian', edgePairs.filter(sameAcrossAntimeridian), (p, q) => S(p).equals(S(q)));

const haversineNaN = ([ p, q ]) => Number.isNaN(S(p).distanceTo(S(q)));
// haversines lose precision approaching antipodal points, so these are recorded separately
const nearlyAntipodal = ([ p, q ]) => N(p).toNvector().plus(N(q).toNvector()).length < 0.01;
const nearAntipodes = [ ...pairs.filter(nearlyAntipodal), ...times(50, () => { const p = randomPoint(); return [ p, near([ -p[0], p[1] - 180 ], 0.3) ]; }) ]
    .filter(pq => !haversineNaN(pq) && nearlyAntipodal(pq));
record('spherical', 'distanceTo', pairs.filter(pq => !nearlyAntipodal(pq)).map(([ p, q ]) => [ p, q, pick(radii) ]), (p, q, r) => S(p).distanceTo(S(q), r));
record('spherical', 'distanceToNearAntipode', nearAntipodes, (p, q) => S(p).distanceTo(S(q)));
diverge('9-haversine-nan-at-antipodes',
    times(2000, i => [ [ i / 23, i / 11 ], [ -i / 23, i / 11 - 180 ] ]).filter(haversineNaN).slice(0, 40), (p, q) => S(p).distanceTo(S(q)));

record('spherical', 'initialBearingTo', properPairs, (p, q) => S(p).initialBearingTo(S(q)));
record('spherical', 'finalBearingTo', properPairs, (p, q) => S(p).finalBearingTo(S(q)));
record('spherical', 'midpointTo', properPairs, (p, q) => ll(S(p).midpointTo(S(q))));
record('spherical', 'intermediatePointTo', pairs.filter(pq => !samePoint(...pq) && !nearlyAntipodal(pq))
    .map(([ p, q ]) => [ p, q, pick([ 0, 0.25, 0.5, 1, random() ]) ]), (p, q, f) => ll(S(p).intermediatePointTo(S(q), f)));

const journeys = points.flatMap(p => [ [ p, round(between(0, 20000e3), 3), bearing(), 6371e3 ], [ p, round(between(0, 1000), 3), pick([ 0, 90, 180, 270 ]), 6371e3 ] ])
    .concat(times(50, () => [ randomPoint(), between(0, 3), bearing(), 1 ]), [ [ [ 0, 0 ], 0, 0, 6371e3 ], [ [ 10, 10 ], 1000, -90, 6371e3 ] ]);
const destinationFails = ([ p, d, b, r ]) => { try { S(p).destinationPoint(d, b, r); return false; } catch { return true; } };
record('spherical', 'destinationPoint', journeys.filter(j => !destinationFails(j)), (p, d, b, r) => ll(S(p).destinationPoint(d, b, r)));
diverge('10-destination-at-pole-throws',
    times(2000, i => [ [ 90 - i / 50, 0 ], 6371e3 * (i / 50) * Math.PI / 180, 0, 6371e3 ]).filter(destinationFails), (p, d, b, r) => ll(S(p).destinationPoint(d, b, r)));

const bearingPairs = [ ...times(400, () => [ randomPoint(), bearing(), randomPoint(), bearing() ]), ...times(150, () => {
    const p = randomPoint();
    return [ p, bearing(), near(p, 2), bearing() ];
}), [ [ 51.8853, 0.2545 ], 108.547, [ 49.0034, 2.5735 ], 32.435 ], [ [ 1, 1 ], 0, [ 1, 1 ], 90 ], [ [ 0, 1 ], 0, [ 1, 0 ], 90 ], [ [ 2, 1 ], 0, [ 1, 0 ], 90 ] ];
record('spherical', 'intersection', bearingPairs, (p1, b1, p2, b2) => ll(LatLonS.intersection(S(p1), b1, S(p2), b2)));

const tracks = [ ...times(300, () => [ randomPoint(), randomPoint(), randomPoint() ]), ...times(200, () => {
    const p = randomPoint();
    return [ near(p, 1), near(p, 1), near(p, 1) ];
}), [ [ 1, 1 ], [ 1, 1 ], [ 2, 2 ] ], [ [ 53.2611, -0.7972 ], [ 53.3206, -1.7297 ], [ 53.1887, 0.1334 ] ], [ [ 0, -1 ], [ 0, 0 ], [ 0, 10 ] ] ];
record('spherical', 'crossTrackDistanceTo', tracks.map(t => [ ...t, pick(radii) ]), (p, a, b, r) => S(p).crossTrackDistanceTo(S(a), S(b), r));
record('spherical', 'alongTrackDistanceTo', tracks.map(t => [ ...t, pick(radii) ]), (p, a, b, r) => S(p).alongTrackDistanceTo(S(a), S(b), r));
record('spherical', 'maxLatitude', points.map(p => [ p, bearing() ]), (p, b) => S(p).maxLatitude(b));
record('spherical', 'crossingParallels', [
    ...times(400, () => [ randomPoint(), randomPoint(), round(between(-80, 80), 3) ]), [ [ 0, 0 ], [ 60, 30 ], 30 ], [ [ 1, 1 ], [ 1, 1 ], 1 ], [ [ 0, 0 ], [ 1, 90 ], 80 ],
], (p, q, lat) => { const r = LatLonS.crossingParallels(S(p), S(q), lat); return r && [ r.lon1, r.lon2 ]; });

// rhumb lines are infinite spirals at the poles
const rhumbPairs = pairs.filter(([ p, q ]) => Math.abs(p[0]) != 90 && Math.abs(q[0]) != 90);
record('spherical', 'rhumbDistanceTo', rhumbPairs.map(([ p, q ]) => [ p, q, pick(radii) ]), (p, q, r) => S(p).rhumbDistanceTo(S(q), r));
record('spherical', 'rhumbBearingTo', rhumbPairs, (p, q) => S(p).rhumbBearingTo(S(q)));
record('spherical', 'rhumbMidpointTo', rhumbPairs, (p, q) => ll(S(p).rhumbMidpointTo(S(q))));
record('spherical', 'rhumbDestinationPoint', journeys.filter(([ p ]) => Math.abs(p[0]) != 90 && Math.abs(p[0]) < 89.99), (p, d, b, r) => ll(S(p).rhumbDestinationPoint(d, b, r)));

/** Star-shaped polygon about a centre, clockwise or anticlockwise, optionally closed. */
const polygon = () => {
    const centre = randomPoint(), n = 3 + Math.floor(random() * 6), size = pick([ 1e3, 1e5, 2e6 ]);
    const vertices = times(n, i => ll(N(centre).destinationPoint(size * between(0.5, 1), 360 / n * i)));
    if (random() < 0.5) vertices.reverse();
    if (random() < 0.5) vertices.push(vertices[0]);
    return vertices;
};
const polygons = [
    [ [ 0, 0 ], [ 1, 0 ], [ 0, 1 ] ], [ [ 1, 1 ], [ 5, 5 ], [ 1, 5 ] ], [ [ 0, 0 ], [ 0, 90 ], [ 90, 0 ] ], [ [ 60, 0 ], [ 60, 120 ], [ 60, -120 ] ],
    [ [ -60, 0 ], [ -60, 120 ], [ -60, -120 ] ], [ [ 1, 1 ], [ 5, 1 ], [ 5, 3 ], [ 1, 3 ], [ 3, 2 ] ], [ [ 0, 0 ], [ 1, 0 ], [ 1, 1 ], [ 0, 1 ], [ 0, 0 ] ],
    ...times(200, polygon),
];
record('spherical', 'areaOf', [ ...polygons, [ [ 85, 90 ], [ 85, 0 ], [ 85, -90 ] ] ].map(p => [ p, pick(radii) ]), (p, r) => LatLonS.areaOf(p.map(S), r));

// ================================================================ n-vector spherical

record('nvector-spherical', 'toNvector', points.map(p => [ p ]), p => xyz(N(p).toNvector()));
record('nvector-spherical', 'nvectorToLatLon', times(200, () => [ vector() ]), v => ll(new NvectorS(...v).toLatLon()));
record('nvector-spherical', 'nvectorToString', times(50, i => [ vector(), i % 5 ]), (v, dp) => new NvectorS(...v).toString(dp));
record('nvector-spherical', 'greatCircle', points.map(p => [ p, bearing() ]), (p, b) => xyz(N(p).greatCircle(b)));
record('nvector-spherical', 'nvectorGreatCircle', points.map(p => [ p, bearing() ]), (p, b) => xyz(N(p).toNvector().greatCircle(b)));
record('nvector-spherical', 'distanceTo', pairs.map(([ p, q ]) => [ p, q, pick(radii) ]), (p, q, r) => N(p).distanceTo(N(q), r));
record('nvector-spherical', 'initialBearingTo', properPairs, (p, q) => N(p).initialBearingTo(N(q)));
record('nvector-spherical', 'finalBearingTo', properPairs, (p, q) => N(p).finalBearingTo(N(q)));
record('nvector-spherical', 'midpointTo', properPairs, (p, q) => ll(N(p).midpointTo(N(q))));
record('nvector-spherical', 'intermediatePointTo', properPairs.map(([ p, q ]) => [ p, q, pick([ 0, 0.25, 0.5, 1, random() ]) ]), (p, q, f) => ll(N(p).intermediatePointTo(N(q), f)));
record('nvector-spherical', 'intermediatePointOnChordTo', properPairs.map(([ p, q ]) => [ p, q, pick([ 0, 0.25, 0.5, 1, random() ]) ]), (p, q, f) => ll(N(p).intermediatePointOnChordTo(N(q), f)));
record('nvector-spherical', 'destinationPoint', journeys, (p, d, b, r) => ll(N(p).destinationPoint(d, b, r)));

record('nvector-spherical', 'intersectionByBearings', bearingPairs, (p1, b1, p2, b2) => ll(LatLonN.intersection(N(p1), b1, N(p2), b2)));
record('nvector-spherical', 'intersectionMixed', times(200, () => [ randomPoint(), randomPoint(), randomPoint(), bearing() ]), (p1, e1, p2, b2) => ll(LatLonN.intersection(N(p1), N(e1), N(p2), b2)));
const segments = [ ...times(300, () => times(4, randomPoint)), ...times(200, () => { const p = randomPoint(); return times(4, () => near(p, 5)); }),
    [ [ 1, 1 ], [ 2, 2 ], [ 1, 4 ], [ 2, 3 ] ], [ [ 70, 0 ], [ 10, -10 ], [ 30, -40 ], [ 45, 10 ] ], [ [ 1, 1 ], [ 1, 1 ], [ 2, 2 ], [ 3, 4 ] ],
    [ [ 70, 0 ], [ 10, -10 ], [ 70, 0 ], [ 45, 10 ] ], [ [ 70, 0 ], [ 10, -10 ], [ 30, -40 ], [ 10, -10 ] ] ];
const byEndpoints = (a1, a2, b1, b2, limit) => ll(LatLonN.intersection(N(a1), N(a2), N(b1), N(b2), limit));
record('nvector-spherical', 'intersectionLimited', segments, (...s) => byEndpoints(...s, true));
/** Whether the result is on the far side from the mid-point of all four points. */
const wrongSide = s => {
    const i = byEndpoints(...s, false);
    return i !== null && s.map(p => N(p).toNvector()).reduce((a, b) => a.plus(b)).dot(N(i).toNvector()) < 0;
};
record('nvector-spherical', 'intersectionUnlimited', segments.filter(s => !wrongSide(s)), (...s) => byEndpoints(...s, false));
diverge('7-intersection-midpoint', segments.filter(wrongSide).slice(0, 40), (...s) => byEndpoints(...s, false));

record('nvector-spherical', 'crossTrackDistanceTo', tracks.map(t => [ ...t, pick(radii) ]), (p, a, b, r) => N(p).crossTrackDistanceTo(N(a), N(b), r));
record('nvector-spherical', 'alongTrackDistanceTo', tracks.map(t => [ ...t, pick(radii) ]), (p, a, b, r) => N(p).alongTrackDistanceTo(N(a), N(b), r));
record('nvector-spherical', 'crossTrackDistanceToBearing', tracks.map(([ p, a ]) => [ p, a, bearing(), pick(radii) ]), (p, a, b, r) => N(p).crossTrackDistanceTo(N(a), b, r));
record('nvector-spherical', 'alongTrackDistanceToBearing', tracks.map(([ p, a ]) => [ p, a, bearing(), pick(radii) ]), (p, a, b, r) => N(p).alongTrackDistanceTo(N(a), b, r));
const nearSegments = [ ...tracks, [ [ 51, 1 ], [ 51, 1 ], [ 51, 1 ] ], [ [ 51, 1 ], [ 52, 1 ], [ 52, 1 ] ] ];
record('nvector-spherical', 'nearestPointOnSegment', nearSegments, (p, a, b) => ll(N(p).nearestPointOnSegment(N(a), N(b))));
record('nvector-spherical', 'isWithinExtent', nearSegments, (p, a, b) => N(p).isWithinExtent(N(a), N(b)));
record('nvector-spherical', 'triangulate', times(300, () => { const p = randomPoint(); return [ p, bearing(), near(p, 5), bearing() ]; }), (p1, b1, p2, b2) => ll(LatLonN.triangulate(N(p1), b1, N(p2), b2)));
record('nvector-spherical', 'trilaterate', [ ...times(300, () => {
    const p = randomPoint(), stations = times(3, () => near(p, 1));
    return stations.flatMap(s => [ s, N(s).distanceTo(N(p)) * between(0.999, 1.001) ]).concat(6371e3);
}), [ [ 0, 0 ], 1, [ 0, 0 ], 1, [ 1, 1 ], 1, 6371e3 ] ], (p1, d1, p2, d2, p3, d3, r) => ll(LatLonN.trilaterate(N(p1), d1, N(p2), d2, N(p3), d3, r)));
record('nvector-spherical', 'isEnclosedBy', polygons.flatMap(p => [ [ near(p[0], 1), p ], [ p[1].map((x, i) => (x + p[0][i]) / 2), p ], [ randomPoint(), p ] ]).concat([ [ [ 1, 1 ], [ [ 0, 0 ], [ 2, 2 ] ] ] ]),
    (p, poly) => N(p).isEnclosedBy(poly.map(N)));
record('nvector-spherical', 'areaOf', polygons.map(p => [ p, pick(radii) ]), (p, r) => LatLonN.areaOf(p.map(N), r));
record('nvector-spherical', 'centreOf', polygons.map(p => [ p ]), p => ll(LatLonN.centreOf(p.map(N))));
// the first vertex is more than 90° from the centre; the last input is a point known to be on the right side
const wide = [ [ 19, -96.1 ], [ -33.3, -44 ], [ -41.9, -35.9 ], [ -49.1, 46 ], [ 12.9, 23.1 ], [ -8.4, -29.6 ] ];
diverge('24-centre-of-wide-polygon', [ wide, [ wide[0], ...wide.slice(1).reverse() ] ].map(p => [ p, [ -31, -34.6 ] ]), p => ll(LatLonN.centreOf(p.map(N))));
record('nvector-spherical', 'meanOf', times(200, () => [ times(2 + Math.floor(random() * 6), randomPoint) ]), p => ll(LatLonN.meanOf(p.map(N))));

// ================================================================ ellipsoidal, datums

const height = () => pick([ 0, round(between(-400, 9000), 3), round(between(0, 4e5), 1) ]);
const points3d = points.map(p => [ ...p, height() ]);
const cartesians = points3d.map(p => xyz(new LatLonE(...p).toCartesian())).concat([ [ 6378137, 0, 0 ], [ 0, 6378137, 0 ], [ -6378137, 0, 0 ], [ 1e7, 1e7, 1e7 ] ]);

record('ellipsoidal', 'parse', pointText.filter(([ s ]) => s.split(',').length == 2), s => llh(LatLonE.parse(s)));
record('ellipsoidal', 'toCartesian', points3d.map(p => [ p ]), p => xyz(new LatLonE(...p).toCartesian()));
record('ellipsoidal', 'cartesianToLatLon', cartesians.map(c => [ c ]), c => llh(new Cartesian(...c).toLatLon()));
diverge('8-cartesian-on-polar-axis', [ [ [ 0, 0, 6356752.314245 ] ], [ [ 0, 0, -6356752.314245 ] ], [ [ 0, 0, 6356852.314245 ] ], [ [ 0, 0, 1e7 ] ] ], c => llh(new Cartesian(...c).toLatLon()));
record('ellipsoidal', 'cartesianToString', cartesians.slice(0, 60).map((c, i) => [ c, i % 4 ]), (c, dp) => new Cartesian(...c).toString(dp));
record('ellipsoidal', 'toString', points3d.slice(0, 120).flatMap(p => [ [ 'd', null, null ], [ 'dms', 2, 0 ], [ 'n', null, 2 ], [ 'dm', 3, 1 ] ].map(f => [ p, ...f ])),
    (p, format, dp, dpHeight) => new LatLonE(...p).toString(format, dp ?? undefined, dpHeight));

record('datum', 'ellipsoids', Object.keys(LatLonD.ellipsoids).map(n => [ n ]), n => { const { a, b, f } = LatLonD.ellipsoids[n]; return [ a, b, f ]; });
record('datum', 'datums', Object.keys(datums).map(n => [ n ]), n => [ Object.keys(LatLonD.ellipsoids).find(e => LatLonD.ellipsoids[e] === datums[n].ellipsoid), ...datums[n].transform ]);
const datumNames = Object.keys(datums);
const datumPairs = datumNames.flatMap(a => datumNames.filter(b => b != a).map(b => [ a, b ]));
record('datum', 'toCartesian', datumNames.flatMap(d => times(20, () => [ [ ...randomPoint(), height() ], d ])), (p, d) => xyz(new LatLonD(...p, datums[d]).toCartesian()));
record('datum', 'cartesianToLatLon', datumNames.flatMap(d => times(20, () => [ pick(cartesians.slice(20, 400)), d ])), (c, d) => llh(new CartesianD(...c, datums[d]).toLatLon()));
record('datum', 'convertDatum', datumPairs.flatMap(([ a, b ]) => times(6, () => [ [ ...randomPoint(), height() ], a, b ])), (p, a, b) => llh(new LatLonD(...p, datums[a]).convertDatum(datums[b])));
record('datum', 'cartesianConvertDatum', datumPairs.flatMap(([ a, b ]) => times(3, () => [ pick(cartesians), a, b ])), (c, a, b) => xyz(new CartesianD(...c, datums[a]).convertDatum(datums[b])));
/** Those with rotation or scale; for others the error is too small to matter. */
diverge('23-conversion-to-the-same-datum-moves-point', [ 'Irl1975', 'OSGB36', 'Potsdam' ].map(d => [ [ 3909833, -147097, 5020322 ], d ]), (c, d) => xyz(new CartesianD(...c, datums[d]).convertDatum(datums[d])));

// ================================================================ reference frames

const frames = LatLonF.referenceFrames, frameNames = Object.keys(frames);
record('referenceframe', 'referenceFrames', frameNames.map(n => [ n ]), n => [ frames[n].name, frames[n].epoch, frames[n].ellipsoid === LatLonF.ellipsoids.WGS84 ? 'WGS84' : 'GRS80' ]);
record('referenceframe', 'transformParameters', Object.keys(LatLonF.transformParameters).map(n => [ n ]), n => { const t = LatLonF.transformParameters[n]; return [ Number(t.epoch), ...t.params, ...t.rates ]; });
const framePairs = frameNames.flatMap(a => frameNames.map(b => [ a, b ]));
const convertible = ([ a, b ]) => { try { new LatLonF(50, 1, 0, frames[a]).convertReferenceFrame(frames[b]); return true; } catch { return false; } };
const epoch = () => pick([ null, 2000, 2017, round(between(1985, 2025), 2) ]);
record('referenceframe', 'convertReferenceFrame', framePairs.filter(convertible).flatMap(([ a, b ]) => times(5, () => [ [ ...randomPoint(), height() ], a, epoch(), b ])),
    (p, a, t, b) => { const q = new LatLonF(...p, frames[a], t ?? undefined).convertReferenceFrame(frames[b]); return [ ...llh(q), q.epoch ]; });
record('referenceframe', 'cartesianConvertReferenceFrame', framePairs.filter(convertible).flatMap(([ a, b ]) => times(5, () => [ pick(cartesians), a, epoch(), b ])),
    (c, a, t, b) => { const q = new CartesianF(...c, frames[a], t ?? undefined).convertReferenceFrame(frames[b]); return [ ...xyz(q), q.epoch ]; });
const labelLost = ([ a, b ]) => new LatLonF(50, 1, 0, frames[a]).convertReferenceFrame(frames[b]).referenceFrame.name != b;
diverge('5-frame-label-not-updated', framePairs.filter(convertible).filter(labelLost), (a, b) => new LatLonF(50, 1, 0, frames[a]).convertReferenceFrame(frames[b]).referenceFrame.name);
diverge('6-frame-conversion-crashes', framePairs.filter(p => !convertible(p)), (a, b) => { new LatLonF(50, 1, 0, frames[a]).convertReferenceFrame(frames[b]); return 'converted'; });
record('referenceframe', 'toString', times(100, () => [ [ ...randomPoint(), height() ], pick(frameNames), epoch(), pick([ 'd', 'dms', 'n' ]) ]), (p, f, t, format) => new LatLonF(...p, frames[f], t ?? undefined).toString(format, 3, 2, true));
record('referenceframe', 'cartesianToString', times(50, i => [ pick(cartesians), pick(frameNames), epoch(), i % 4 ]), (c, f, t, dp) => new CartesianF(...c, frames[f], t ?? undefined).toString(dp));

// ================================================================ vincenty

const vincenty = (p, d) => { const v = new LatLonV(...p); if (d) v.datum = datums[d]; return v; };
const maybeDatum = () => pick([ null, null, 'OSGB36', 'ED50', 'NAD27' ]);
const vincentyInputs = [ ...pairs, [ [ 0, 0 ], [ 0.5, 179.5 ] ], [ [ 0, 0 ], [ 0.5, 179.7 ] ], [ [ 5, 0 ], [ -5.1, 179.4 ] ], [ [ 0, 0 ], [ 1e-9, 1e-9 ] ] ].map(pq => [ ...pq, maybeDatum() ]);
record('vincenty', 'inverse', vincentyInputs, (p, q, d) => {
    try { const { distance, initialBearing, finalBearing } = vincenty(p, d).inverse(vincenty(q)); return [ distance, orNull(initialBearing), orNull(finalBearing) ]; }
    catch (e) { if (e instanceof EvalError) return null; throw e; }
});
record('vincenty', 'direct', journeys.map(([ p, s, b ]) => [ p, s, b, maybeDatum() ]), (p, s, b, d) => { const r = vincenty(p, d).direct(s, b); return [ ...ll(r.point), orNull(r.finalBearing) ]; });
record('vincenty', 'intermediatePointTo', randomPairs.map(([ p, q ]) => [ p, q, pick([ 0, 0.5, 1, random() ]), maybeDatum() ]), (p, q, f, d) => ll(vincenty(p, d).intermediatePointTo(vincenty(q), f)));
record('vincenty', 'rounded', randomPairs, (p, q) => { const a = vincenty(p), b = vincenty(q); return [ a.distanceTo(b), a.initialBearingTo(b), a.finalBearingTo(b) ].map(orNull); });
diverge('2-vincenty-destination-datum', [ [ [ 50, 1 ], 1000, 90, 'OSGB36' ] ], (p, s, b, d) => vincenty(p, d).destinationPoint(s, b).datum ?? null);

// ================================================================ n-vector ellipsoidal

const NE = p => new LatLonNE(...p);
const pairs3d = randomPairs.map(([ p, q ]) => [ [ ...p, height() ], [ ...q, height() ] ]);
const ned = d => [ d.north, d.east, d.down ];
record('nvector-ellipsoidal', 'deltaTo', pairs3d, (p, q) => ned(NE(p).deltaTo(NE(q))));
record('nvector-ellipsoidal', 'destinationPoint', points3d.map(p => [ p, times(3, () => round(between(-1e6, 1e6), 3)) ]), (p, d) => llh(NE(p).destinationPoint(new Ned(...d))));
record('nvector-ellipsoidal', 'toNvector', points.map(p => [ p ]), p => xyz(NE(p).toNvector()));
diverge('1-nvector-drops-height', [ [ [ 50, 1, 100 ] ], [ [ -10, 20, -5 ] ] ], p => NE(p).toNvector().h);
record('nvector-ellipsoidal', 'nvectorToLatLon', times(200, () => [ vector(), height() ]), (v, h) => llh(new NvectorE(...v, h).toLatLon()));
record('nvector-ellipsoidal', 'nvectorToCartesian', times(300, () => [ vector(), height(), pick(datumNames) ]), (v, h, d) => xyz(new NvectorE(...v, h, datums[d]).toCartesian()));
record('nvector-ellipsoidal', 'cartesianToNvector', cartesians.map(c => [ c, pick(datumNames) ]), (c, d) => { const n = new CartesianN(...c).toNvector(datums[d]); return [ ...xyz(n), n.h ]; });
record('nvector-ellipsoidal', 'nvectorToString', times(60, i => [ vector(), height(), i % 5, pick([ null, 0, 2 ]) ]), (v, h, dp, dpH) => new NvectorE(...v, h).toString(dp, dpH));
const deltas = times(200, () => times(3, () => between(-1e5, 1e5)));
record('nvector-ellipsoidal', 'ned', deltas.map(d => [ d ]), d => { const n = new Ned(...d); return [ n.length, n.bearing, n.elevation ]; });
record('nvector-ellipsoidal', 'nedFromDistanceBearingElevation', times(200, () => [ between(0, 1e5), bearing(), between(-90, 90) ]), (d, b, e) => ned(Ned.fromDistanceBearingElevation(d, b, e)));
record('nvector-ellipsoidal', 'nedToString', deltas.slice(0, 50).map((d, i) => [ d, i % 4 ]), (d, dp) => new Ned(...d).toString(dp));

// ================================================================ utm

const utmPoint = () => [ round(between(-80, 84), 6), round(between(-180, 180), 6) ];
const utmPoints = [
    ...edgePoints.filter(p => p[0] >= -80 && p[0] <= 84 && p[1] != 180), ...times(500, utmPoint),
    ...times(100, () => [ round(between(56, 64), 4), round(between(-1, 13), 4) ]),     // Norway
    ...times(200, () => [ round(between(72, 84), 4), round(between(-1, 43), 4) ]),     // Svalbard
    ...[ -80, -72, -8, 0, 8, 56, 64, 72, 84 ].flatMap(lat => [ -180, -174, 0, 3, 6, 9, 12, 21, 33, 179.9999 ].map(lon => [ lat, lon ])),
    [ -80.1, 0 ], [ 84.1, 0 ],
];
const utmOut = u => [ u.zone, u.hemisphere, u.easting, u.northing, u.convergence, u.scale ];
record('utm', 'toUtm', utmPoints.map(p => [ p, pick([ 'WGS84', 'WGS84', 'ED50', 'OSGB36' ]) ]), (p, d) => utmOut(new LatLonU(...p, 0, datums[d]).toUtm()));
const zoneOf = lon => Math.floor((lon + 180) / 6) % 60 + 1;
const overrides = times(200, () => { const p = [ round(between(-55, 55), 5), round(between(-168, 168), 5) ]; return [ p, zoneOf(p[1]) + pick([ -1, 0, 1 ]) ]; });
const overrideFails = ([ p, z ]) => { try { new LatLonU(...p).toUtm(z); return false; } catch { return true; } };
record('utm', 'toUtmZoneOverride', overrides.filter(o => !overrideFails(o)), (p, z) => utmOut(new LatLonU(...p).toUtm(z)));
diverge('4-zone-override-range-check', [ [ [ 1, 1 ], 40 ], ...overrides.filter(overrideFails).slice(0, 20) ], (p, z) => utmOut(new LatLonU(...p).toUtm(z)));
diverge('20-zone-override-ignored-in-norway-and-svalbard', [ [ [ 60, 4 ], 31 ], [ [ 75, 8 ], 32 ], [ [ 75, 10 ], 32 ], [ [ 75, 20 ], 34 ], [ [ 75, 22 ], 34 ], [ [ 75, 32 ], 36 ], [ [ 75, 34 ], 36 ] ], (p, z) => utmOut(new LatLonU(...p).toUtm(z)));
diverge('14-utm-at-180-degrees', [ [ [ 0, 180 ] ], [ [ 52, 180 ] ], [ [ -45, 180 ] ] ], p => utmOut(new LatLonU(...p).toUtm()));
/** Beyond the maximum northing accepted for the northern hemisphere, though these are valid points (in the 12°-wide Svalbard zones). */
const tooFarNorth = p => { const u = new LatLonU(...p).toUtm(); return u.hemisphere == 'N' && u.northing >= 9329006; };
const mgrsPoints = utmPoints.filter(p => p[0] >= -80 && p[0] <= 84);
diverge('15-northing-limit-at-svalbard', mgrsPoints.filter(tooFarNorth).map(p => [ p ]), p => new LatLonM(...p).toUtm().toMgrs().toString());
const utms = utmPoints.filter(p => p[0] >= -80 && p[0] <= 84).map(p => new LatLonU(...p).toUtm());
record('utm', 'toLatLon', utms.map(u => [ u.zone, u.hemisphere, round(u.easting, 3), round(u.northing, 3), pick([ 'WGS84', 'WGS84', 'ED50' ]) ]).filter(u => !(u[1] == 'N' && u[3] >= 9329006)),
    (z, h, e, n, d) => { const p = new Utm(z, h, e, n, datums[d]).toLatLon(); return [ ...llh(p), p.convergence, p.scale ]; });
record('utm', 'toString', utms.filter(u => u.hemisphere == 'S' || u.northing < 9329006).slice(0, 200).map((u, i) => [ u.zone, u.hemisphere, u.easting, u.northing, i % 5 ]), (z, h, e, n, dp) => new Utm(z, h, e, n).toString(dp));
record('utm', 'parse', [ '31 N 448251 5411932', '48 N 377298.745 1483034.794', ' 08  s 453580   2594272 ', 'Cambridge', '', '0 N 0 0', '61 N 0 0', '1.5 N 0 0', '1 E 0 0', '1 N 1001000 0', '1 N 0 9340000', '1 S 0 1116000', '31 N 448251', '31 N x 0' ].map(s => [ s ]),
    s => utmOut(Utm.parse(s)).slice(0, 4));

// ================================================================ mgrs

const mgrsOut = m => [ m.zone, m.band, m.e100k, m.n100k, m.easting, m.northing ];
record('mgrs', 'latLonToMgrs', mgrsPoints.filter(p => !tooFarNorth(p)).map(p => [ p ]), p => new LatLonM(...p).toUtm().toMgrs().toString());
record('mgrs', 'utmToMgrs', utms.filter(u => u.northing < 9329006 || u.hemisphere == 'S').map(u => [ u.zone, u.hemisphere, round(u.easting, 3), round(u.northing, 3) ]), (...u) => mgrsOut(new UtmM(...u).toMgrs()));
const mgrsRefs = mgrsPoints.filter(p => !tooFarNorth(p)).map(p => new LatLonM(...p).toUtm().toMgrs());
record('mgrs', 'toUtm', mgrsRefs.map(m => [ m.toString() ]), s => utmOut(Mgrs.parse(s).toUtm()).slice(0, 4));
record('mgrs', 'parse', [
    ...mgrsRefs.slice(0, 100).map(m => m.toString(pick([ 2, 4, 6, 8, 10 ]))), ...mgrsRefs.slice(100, 200).map(m => m.toString(pick([ 2, 4, 6, 8, 10 ])).replaceAll(' ', '')),
    '4Q FJ 1 6', '12S TC 52000.123 86000.123', '18SUU80', 'Cambridge', 'New York', '', '01P ET 00000 68935', '01A AA 0 0', '00C AA 0 0', '61C AA 0 0', '02C AA 0 0', '01C AI 0 0', '01C IA 0 0',
].map(s => [ s ]), s => mgrsOut(Mgrs.parse(s)));
record('mgrs', 'toString', mgrsRefs.slice(0, 200).map(m => [ m.toString(), pick([ 2, 4, 6, 8, 10 ]) ]), (s, digits) => Mgrs.parse(s).toString(digits));
diverge('21-mgrs-parse-accepts-malformed-text', [ '31UDQ123', 'x31UDQ4825111932', '31UDQ4825111932x', '131U DQ 1 2', '31U DQX 1 2', '31U DQ 1 23' ].map(s => [ s ]), s => mgrsOut(Mgrs.parse(s)));
diverge('3-mgrs-datum', [ [ 31, 'N', 448251, 5411932, 'ED50' ] ], (z, h, e, n, d) => { const m = new UtmM(z, h, e, n, datums[d]).toMgrs(); return datumNames.find(k => datums[k] === m.datum); });

// ================================================================ os grid references

const ukPoints = [ [ 52.65798, 1.71605 ], [ 50.0682, -5.7152 ], [ 60.5339, -1.4461 ], ...times(400, () => [ round(between(50, 60.5), 5), round(between(-6, 1.7), 5) ]), [ 0, 0 ], [ 53.35, 6.26 ] ];
record('osgridref', 'toOsGrid', ukPoints.map(p => [ p, pick([ 'WGS84', 'OSGB36' ]) ]), (p, d) => { const g = new LatLonOs(...p, 0, datums[d]).toOsGrid(); return [ g.easting, g.northing, g.toString() ]; });
const gridRefs = times(400, () => [ round(between(0, 700e3), 3), round(between(0, 1300e3), 3) ]);
record('osgridref', 'toLatLon', gridRefs.map(g => [ ...g, pick([ 'WGS84', 'OSGB36', 'ED50' ]) ]), (e, n, d) => llh(new OsGridRef(e, n).toLatLon(datums[d])));
const gridRefDigits = [ ...gridRefs, [ 0, 0 ], [ 700e3, 1300e3 ], [ 651409.9999, 313177.0005 ], [ 1, 1 ] ].map(g => [ ...g, pick([ 0, 2, 4, 6, 8, 10, 12, 14, 16 ]) ]);
const gridRefToString = (e, n, digits) => new OsGridRef(e, n).toString(digits);
/** Whether digits are other than those of the coordinate, which can be when dividing by a fraction of a metre. */
const wrongDigits = ([ e, n, digits ]) => digits > 10 && gridRefToString(e, n, digits).slice(3) != [ e, n ].map(x => x.toFixed(4).padStart(10, '0').slice(-10).replace('.', '').slice(0, digits / 2)).join(' ');
record('osgridref', 'toString', gridRefDigits.filter(g => !wrongDigits(g)), gridRefToString);
diverge('19-os-grid-digits-below-a-metre', gridRefDigits.filter(wrongDigits), gridRefToString);
const gridText = gridRefs.slice(0, 200).map(g => { const t = new OsGridRef(...g).toString(pick([ 2, 4, 6, 8, 10 ])); return random() < 0.5 ? t : t.replaceAll(' ', ''); });
const parseGrid = s => { const g = OsGridRef.parse(s); return [ g.easting, g.northing ]; };
record('osgridref', 'parse', [
    ...gridText.filter(s => !/^[JO]/.test(s)),
    'TG 51409 13177', 'SU00', 'SU 0 0', 'su387148', '438700,114800', '438700, 114800', 'Cambridge', 'AA 1 2', 'SV 1 20', '', 'TI 1 1', '800000,0', 'SU 123',
].map(s => [ s ]), parseGrid);
diverge('16-os-grid-squares-j-and-o', [ 'OV 02000 98000', ...gridText.filter(s => /^[JO]/.test(s)).slice(0, 20) ].map(s => [ s ]), parseGrid);

// ================================================================ output

files.divergences = divergences;

const commit = execFileSync('git', [ '-C', source, 'rev-parse', 'HEAD' ], { encoding: 'utf8' }).trim();
const { version } = JSON.parse(readFileSync(join(source, 'package.json'), 'utf8'));
const count = Object.fromEntries(Object.entries(files).map(([ file, fns ]) => [ file, Object.values(fns).reduce((n, c) => n + c.length, 0) ]));
const manifest = { library: `geodesy ${version}`, commit, node: process.version, seed: SEED, cases: count };

/** One case per line, so that changes are readable in a diff. */
const format = fns => '{\n' + Object.entries(fns).map(([ fn, cases ]) => `"${fn}": [\n${cases.map(c => JSON.stringify(c)).join(',\n')}\n]`).join(',\n') + '\n}\n';

/** Other versions of Node may differ in the last bits of trig functions, so numbers only have to be very close. */
function same(a, b) {
    if (typeof a == 'number' && typeof b == 'number') return Math.abs(a - b) <= 1e-9 * Math.max(1, Math.abs(a), Math.abs(b));
    if (a === null || b === null || typeof a != 'object' || typeof b != 'object') return a === b;
    const ka = Object.keys(a), kb = Object.keys(b);
    return ka.length == kb.length && ka.every(k => same(a[k], b[k]));
}

if (check) {
    const problems = [];
    for (const [ file, fns ] of Object.entries(files)) {
        const recorded = JSON.parse(readFileSync(join(outDir, `${file}.json`), 'utf8'));
        const current = JSON.parse(format(fns));
        for (const fn of new Set([ ...Object.keys(recorded), ...Object.keys(current) ])) {
            if (recorded[fn]?.length != current[fn]?.length) { problems.push(`${file}/${fn}: different cases`); continue; }
            const changed = current[fn].filter((c, i) => !same(c, recorded[fn][i])).length;
            if (changed > 0) problems.push(`${file}/${fn}: ${changed} of ${current[fn].length} results differ`);
        }
    }
    const expected = [ ...Object.keys(files), 'manifest' ].map(f => `${f}.json`).sort().join();
    if (readdirSync(outDir).sort().join() != expected) problems.push('unexpected or missing files');
    if (problems.length > 0) {
        console.error(`Reference results do not match ${source} @ ${commit}:\n  ${problems.join('\n  ')}`);
        process.exit(1);
    }
    console.info(`Reference results match ${source} @ ${commit}`);
} else {
    mkdirSync(outDir, { recursive: true });
    for (const [ file, fns ] of Object.entries(files)) writeFileSync(join(outDir, `${file}.json`), format(fns));
    writeFileSync(join(outDir, 'manifest.json'), JSON.stringify(manifest, null, 2) + '\n');
    console.info(manifest);
}
