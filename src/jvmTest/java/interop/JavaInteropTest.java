package interop;

import io.github.sfeatherstone.geodesy.*;
import io.github.sfeatherstone.geodesy.ellipsoidal.*;
import io.github.sfeatherstone.geodesy.grid.*;
import io.github.sfeatherstone.geodesy.nvector.NvectorSpherical;
import io.github.sfeatherstone.geodesy.nvector.Range;
import io.github.sfeatherstone.geodesy.spherical.Spherical;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;

import static io.github.sfeatherstone.geodesy.Geodesy.heading;
import static io.github.sfeatherstone.geodesy.Geodesy.towards;
import static org.junit.jupiter.api.Assertions.*;

/** Uses the library as Java code would, from another package. Results are checked in detail by the Kotlin tests. */
class JavaInteropTest {
    private static final LatLon CAMBRIDGE = new LatLon(52.205, 0.119);
    private static final LatLon PARIS = new LatLon(48.857, 2.351);
    private static final GeodeticPoint GREENWICH = new GeodeticPoint(51.47788, -0.00147);

    @Test
    void constants() {
        assertEquals(6371e3, Geodesy.EARTH_RADIUS_METRES);
        assertEquals(1609.344, Geodesy.METRES_PER_MILE);
        assertEquals(1852, Geodesy.METRES_PER_NAUTICAL_MILE);
        assertEquals("WGS84", Datum.WGS84.getName());
        assertEquals(6377563.396, Ellipsoid.AIRY_1830.getA());
        assertEquals(11, Datum.getEntries().size());
        assertEquals(9, Ellipsoid.getEntries().size());
        assertEquals(2010.0, ReferenceFrame.ITRF2014.getEpoch());
    }

    @Test
    void degrees() {
        assertEquals(51.5, Dms.parse("51°30′N"));
        assertNull(Dms.parseOrNull("north"));
        assertEquals("051.5000°", Dms.format(51.5));
        assertEquals("051°30′00.00″", Dms.format(51.5, DmsFormat.DEGREES_MINUTES_SECONDS, 2, ""));
        assertEquals("51.5000°N", Dms.formatLatitude(51.5, DmsFormat.DEGREES, 4, ""));
        assertEquals("000.1000°W", Dms.formatLongitude(-0.1, DmsFormat.DEGREES, 4, ""));
        assertEquals("359.0000°", Dms.formatBearing(-1));
        assertEquals("NE", Dms.compassPoint(24, CompassPrecision.INTERCARDINAL));
        assertEquals("51,5", DmsLocale.toLocale("51.5", Locale.GERMANY));
        assertEquals(-179, Dms.wrap180(181));
    }

    @Test
    void latLon() {
        assertEquals(52.205, CAMBRIDGE.getLat());
        assertEquals("52.2050,0.1190", CAMBRIDGE.formatNumeric());
        assertEquals(CAMBRIDGE, LatLon.parse("52.205", "0.119"));
        assertEquals(CAMBRIDGE.hashCode(), LatLon.parse("52.205, 0.119").hashCode());
        assertNull(LatLon.parseOrNull("cam, bridge"));
        assertTrue(CAMBRIDGE.isCloseTo(new LatLon(52.205 + 1e-10, 0.119)));
        assertEquals("{\"type\":\"Point\",\"coordinates\":[0.119,52.205]}", CAMBRIDGE.toGeoJson());
    }

    @Test
    void vectors() {
        Vector3d x = new Vector3d(1, 0, 0);
        Vector3d y = new Vector3d(0, 1, 0);
        assertEquals(new Vector3d(1, 2, 0), x.plus(y.times(2)));
        assertEquals(new Vector3d(0, 0, 1), x.cross(y));
        assertEquals(new Vector3d(-0.5, -1, -1.5), new Vector3d(1, 2, 3).div(2).unaryMinus());
        assertEquals(Math.PI / 2, x.angleTo(y), 1e-9);
        assertEquals(-Math.PI / 2, x.angleTo(y, new Vector3d(0, 0, -1)), 1e-9);
    }

    @Test
    void spherical() {
        assertEquals(404279, Spherical.distanceTo(CAMBRIDGE, PARIS), 1);
        assertEquals(251.2, Spherical.distanceTo(CAMBRIDGE, PARIS, 3959), 0.1);
        assertNull(Spherical.initialBearingTo(PARIS, PARIS));
        assertNotNull(Spherical.finalBearingTo(CAMBRIDGE, PARIS));
        assertNotNull(Spherical.destinationPoint(CAMBRIDGE, 1000, 90));
        assertNotNull(Spherical.intersection(heading(CAMBRIDGE, 90), towards(PARIS, new LatLon(55, 5))));
        assertTrue(Spherical.rhumbDistanceTo(CAMBRIDGE, PARIS) > Spherical.distanceTo(CAMBRIDGE, PARIS));
        assertTrue(Spherical.areaOf(List.of(new LatLon(0, 0), new LatLon(1, 0), new LatLon(0, 1))) > 6e9);
        assertNull(Spherical.crossingParallels(towards(new LatLon(0, 0), new LatLon(10, 60)), 80));
    }

    @Test
    void nvectorSpherical() {
        assertEquals(404279, NvectorSpherical.distanceTo(CAMBRIDGE, PARIS), 1);
        assertTrue(NvectorSpherical.isWithinExtentOf(new LatLon(50.5, 1.3), towards(CAMBRIDGE, PARIS)));
        assertTrue(NvectorSpherical.isEnclosedBy(new LatLon(0.2, 0.2),
            List.of(new LatLon(0, 0), new LatLon(1, 0), new LatLon(0, 1))));
        assertTrue(CAMBRIDGE.isCloseTo(NvectorSpherical.toLatLon(NvectorSpherical.toNvector(CAMBRIDGE))));
        assertNotNull(NvectorSpherical.triangulate(heading(new LatLon(50.7175, 1.65139), 333.3508),
            heading(new LatLon(50.9250, 1.7094), 310.1414)));
        assertNotNull(NvectorSpherical.trilaterate(new Range(new LatLon(0, 0), 157e3),
            new Range(new LatLon(0, 1), 111e3), new Range(new LatLon(1, 0), 111e3)));
    }

    @Test
    void ellipsoidal() {
        assertEquals(0, GREENWICH.getHeight());
        assertEquals(Datum.WGS84, GREENWICH.getDatum());
        assertEquals("51.4779, -0.0015 +0m", GREENWICH.formatNumeric(4, 0));
        assertEquals(GREENWICH, Ellipsoidal.toGeodeticPoint(new LatLon(51.47788, -0.00147)));
        assertEquals(new GeodeticPoint(51.47788, -0.00147, 0, Datum.OSGB36),
            GeodeticPoint.parse("51.47788, -0.00147", 0, Datum.OSGB36));
        assertEquals(new GeodeticPoint(51.47788, -0.00147, 9), GREENWICH.copy(GREENWICH.getLat(), GREENWICH.getLon(), 9));
        assertTrue(GREENWICH.isCloseTo(GREENWICH.toCartesian().toGeodeticPoint()));
        assertTrue(GREENWICH.isCloseTo(Ellipsoidal.toNvector(GREENWICH).toGeodeticPoint()));
    }

    @Test
    void formattingPoints() {
        assertEquals(GREENWICH.toString(), EllipsoidalPoints.format(GREENWICH));
        assertEquals("51°\u202f28′\u202f40″\u202fN, 000°\u202f00′\u202f05″\u202fW",
            EllipsoidalPoints.format(GREENWICH, DmsFormat.DEGREES_MINUTES_SECONDS));
        assertEquals("51.48°\u202fN, 000.00°\u202fW", EllipsoidalPoints.format(GREENWICH, DmsFormat.DEGREES, 2));
        assertEquals("51.48°\u202fN, 000.00°\u202fW +0.0m", EllipsoidalPoints.format(GREENWICH, DmsFormat.DEGREES, 2, 1));
        assertEquals("51.4779, -0.0015", EllipsoidalPoints.formatNumeric(GREENWICH));
        assertEquals("51.47788, -0.00147", EllipsoidalPoints.formatNumeric(GREENWICH, 5));
        assertEquals("51.4779, -0.0015", EllipsoidalPoints.formatNumeric(new FramePoint(51.47788, -0.00147)));
    }

    @Test
    void vincenty() {
        GeodeticPoint start = new GeodeticPoint(-37.95103, 144.42487);
        GeodesicDestination end = Ellipsoidal.destination(start, 54972.271, 306.86816);
        assertEquals("37.6528°\u202fS, 143.9265°\u202fE", end.getPoint().toString());
        Geodesic geodesic = Ellipsoidal.geodesicTo(start, end.getPoint());
        assertNotNull(geodesic);
        assertEquals(54972.271, geodesic.getDistance(), 0.001);
        assertNull(Ellipsoidal.distanceTo(new GeodeticPoint(0, 0), new GeodeticPoint(0.5, 179.7)));
        Ned delta = Ellipsoidal.deltaTo(start, end.getPoint());
        assertTrue(end.getPoint().isCloseTo(Ellipsoidal.destinationPoint(start, delta)));
        assertNotNull(Ned.fromDistanceBearingElevation(1000, 45, 10));
    }

    @Test
    void referenceFrames() {
        FramePoint point = new FramePoint(51.47788, -0.00147, 0, ReferenceFrame.ITRF2000);
        assertEquals("51.47787826°\u202fN, 000.00147125°\u202fW",
            EllipsoidalPoints.format(point.toFrame(ReferenceFrame.ETRF2000), DmsFormat.DEGREES, 8));
        assertEquals(1997, point.getEpoch());
        assertEquals(ReferenceFrame.ITRF2014, new FramePoint(0, 0).getFrame());
    }

    @Test
    void grids() {
        Utm utm = Grid.toUtm(new GeodeticPoint(48.8582, 2.2945));
        assertEquals("31 N 448252 5411933", utm.toString());
        assertEquals(30, Grid.toUtm(new GeodeticPoint(48.8582, 2.2945), 30).getZone());
        assertEquals("31 N 448252.0 5411933.0", new Utm(31, Hemisphere.NORTH, 448252, 5411933).format(1));
        assertEquals("31U DQ 48251 11932", utm.toMgrs().toString());
        assertEquals(new Mgrs(31, 'U', 'D', 'Q', 48251, 11932), Mgrs.parse("31U DQ 48251 11932"));
        assertNull(Utm.parseOrNull("Eiffel Tower"));
        assertEquals("TG 51409 13177", new OsGridRef(651409, 313177).toString());
        assertEquals(Datum.OSGB36, new OsGridRef(651409, 313177).toGeodeticPoint(Datum.OSGB36).getDatum());
    }

    @Test
    void invalidValues() {
        assertThrows(IllegalArgumentException.class, () -> new LatLon(Double.NaN, 0));
        assertThrows(IllegalArgumentException.class, () -> OsGridRef.parse("Caister"));
        assertThrows(NullPointerException.class, () -> LatLon.parse(null));
        assertThrows(NullPointerException.class, () -> Spherical.distanceTo(CAMBRIDGE, null));
    }

    @Test
    void nullBearingToPrimitive() {
        assertThrows(NullPointerException.class, () -> {
            double bearing = Spherical.initialBearingTo(PARIS, PARIS);
            fail("got " + bearing);
        });
    }
}
