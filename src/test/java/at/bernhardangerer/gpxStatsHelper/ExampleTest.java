package at.bernhardangerer.gpxStatsHelper;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.parallel.Resources.SYSTEM_OUT;

class ExampleTest {

    @Test
    @ResourceLock(SYSTEM_OUT)
    void printsTrackStatisticsWithoutGeocodingByDefault() {
        final PrintStream originalOut = System.out;
        final ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (PrintStream capturedOut = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setOut(capturedOut);
            Example.main(new String[0]);
        } finally {
            System.setOut(originalOut);
        }

        final String report = output.toString(StandardCharsets.UTF_8);
        assertTrue(report.contains("Distance (Total)"));
        assertFalse(report.contains("Geolocation Metadata"));
    }
}
