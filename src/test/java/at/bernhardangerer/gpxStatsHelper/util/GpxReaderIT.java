package at.bernhardangerer.gpxStatsHelper.util;

import com.topografix.model.Gpx;
import org.junit.jupiter.api.Test;

import java.net.URL;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class GpxReaderIT {

    @Test
    void readsBundledExampleFromPackagedJar() {
        final String resourcePath = "example/example1.gpx";
        final URL resource = GpxReader.class.getClassLoader().getResource(resourcePath);
        assertNotNull(resource);
        assertEquals("jar", resource.getProtocol());

        final Gpx gpx = GpxReader.fromClasspath(resourcePath);
        assertFalse(gpx.getTrk().isEmpty());
        assertEquals(gpx.getTrk().size(), GpxReader.fromFile(resourcePath).getTrk().size());
    }
}
