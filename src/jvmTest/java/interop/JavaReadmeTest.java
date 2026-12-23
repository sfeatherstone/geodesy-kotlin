package interop;

import io.github.sfeatherstone.geodesy.Dms;
import io.github.sfeatherstone.geodesy.DmsFormat;
import io.github.sfeatherstone.geodesy.LatLon;
import io.github.sfeatherstone.geodesy.ellipsoidal.*;
import io.github.sfeatherstone.geodesy.grid.Grid;
import io.github.sfeatherstone.geodesy.grid.OsGridRef;
import io.github.sfeatherstone.geodesy.spherical.Spherical;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static io.github.sfeatherstone.geodesy.Geodesy.heading;
import static io.github.sfeatherstone.geodesy.Geodesy.towards;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Runs the examples in README-java.md, and checks that they are the same as here. */
class JavaReadmeTest {
    @Test
    void examples() {
        LatLon cambridge = new LatLon(52.205, 0.119);
        LatLon paris = LatLon.parse("48°51′25″N, 002°21′04″E");
        example("404288", Math.round(Spherical.distanceTo(cambridge, paris)));
        example("156", Math.round(Spherical.initialBearingTo(cambridge, paris)));
        example("50.5363° N, 001.2747° E", Spherical.midpointTo(cambridge, paris));
        example("52.2407° N, 000.0206° E", Spherical.destinationPoint(cambridge, 7794.0, 300.7));
        LatLon stansted = new LatLon(51.8853, 0.2545);
        LatLon charlesDeGaulle = new LatLon(49.0034, 2.5735);
        example("50.9078° N, 004.5084° E", Spherical.intersection(heading(stansted, 108.547), heading(charlesDeGaulle, 32.435)));
        example("21783", Math.round(Spherical.crossTrackDistanceTo(paris, towards(stansted, charlesDeGaulle))));
        GeodeticPoint landsEnd = new GeodeticPoint(50.06632, -5.71475);
        GeodeticPoint johnOGroats = new GeodeticPoint(58.64402, -3.07009);
        example("969954", Math.round(Ellipsoidal.distanceTo(landsEnd, johnOGroats)));
        example("50.0657° N, 005.7138° W", landsEnd.toDatum(Datum.OSGB36));
        example("[4081822,-408481,4867527]", landsEnd.toCartesian());
        GeodeticPoint gps = new GeodeticPoint(51.500729, -0.124625);
        OsGridRef gridRef = Grid.toOsGridRef(gps);
        example("TQ 30268 79643", gridRef.toString());
        example("TQ 302 796", gridRef.format(6));
        example("51.500729, -0.124625", EllipsoidalPoints.formatNumeric(gridRef.toGeodeticPoint(), 6));
        OsGridRef parsed = OsGridRef.parse("TQ 30268 79643");
        example("51.500721, -0.124627", EllipsoidalPoints.formatNumeric(parsed.toGeodeticPoint(), 6));
        example("51.47788055555556", Dms.parse("51° 28′ 40.37″ N"));
        example("051° 28′ 40″", Dms.format(51.47788, DmsFormat.DEGREES_MINUTES_SECONDS));
        example("NNE", Dms.compassPoint(24.0));
    }

    @Test
    void everyExampleIsChecked() throws IOException {
        String source = Files.readString(Path.of("src/jvmTest/java/interop/JavaReadmeTest.java"));
        String readme = Files.readString(Path.of("README-java.md"));
        int count = 0;
        var blocks = Pattern.compile("```java\n(.*?)```", Pattern.DOTALL).matcher(readme);
        while (blocks.find()) {
            for (String line : blocks.group(1).split("\n")) {
                if (line.isBlank() || line.startsWith("import ")) continue;
                String[] parts = line.split("\\s*;\\s*// ");
                String expected = parts.length == 1 ? line : "example(\"" + parts[1] + "\", " + parts[0] + ");";
                assertTrue(source.contains(expected + "\n"), expected);
                count++;
            }
        }
        assertTrue(count > 20);
    }

    private static void example(String expected, Object actual) {
        // the README has ordinary spaces in place of narrow ones, which look the same but can’t be typed
        assertEquals(expected, actual.toString().replace('\u202f', ' '));
    }
}
