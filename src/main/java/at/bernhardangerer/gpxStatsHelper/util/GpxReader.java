package at.bernhardangerer.gpxStatsHelper.util;

import com.topografix.model.Gpx;
import jakarta.xml.bind.JAXB;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.io.UncheckedIOException;

public final class GpxReader {

    private GpxReader() {
    }

    /**
     * Parses a GPX-formatted XML string and converts it into a {@code Gpx} object.
     *
     * @param gpx the GPX XML content as a string (must not be {@code null} or empty)
     * @return a {@code Gpx} object representing the parsed data
     * @throws IllegalArgumentException if the input string is {@code null} or empty
     */
    public static Gpx fromString(final String gpx) {
        if (gpx == null || gpx.isEmpty()) {
            throw new IllegalArgumentException("gpx string must not be null or empty");
        }
        return JAXB.unmarshal(new StringReader(gpx), Gpx.class);
    }

    /**
     * Reads a GPX file from disk and converts it into a {@code Gpx} object.
     *
     * @param gpxFile the file containing GPX XML data (must not be {@code null})
     * @return a {@code Gpx} object representing the parsed data
     * @throws IllegalArgumentException if the file is {@code null}
     */
    public static Gpx fromFile(final File gpxFile) {
        if (gpxFile == null) {
            throw new IllegalArgumentException("file must not be null");
        }
        return JAXB.unmarshal(gpxFile, Gpx.class);
    }

    /**
     * Loads a GPX file from the classpath using the given relative path and parses it into a {@code Gpx} object.
     * <p>
     * This method expects the file to be available as a resource on the classpath
     * (e.g. {@code src/main/resources/example/example.gpx}).
     *
     * @param pathName the classpath-relative path to the GPX file (e.g. {@code "example/example.gpx"})
     * @return a {@code Gpx} object parsed from the specified file
     * @throws IllegalArgumentException if {@code pathName} is {@code null}, empty, or the resource cannot be found
     */
    public static Gpx fromFile(final String pathName) {
        return fromClasspath(pathName);
    }

    /**
     * Reads a GPX resource from the classpath, including resources packaged in a JAR.
     *
     * @param pathName the classpath-relative resource path
     * @return the parsed GPX data
     * @throws IllegalArgumentException if the path is null, empty, or the resource cannot be found
     * @throws UncheckedIOException if closing the resource fails
     */
    public static Gpx fromClasspath(final String pathName) {
        if (pathName == null || pathName.isEmpty()) {
            throw new IllegalArgumentException("pathName must not be null or empty");
        }
        try (InputStream resource = GpxReader.class.getClassLoader().getResourceAsStream(pathName)) {
            if (resource == null) {
                throw new IllegalArgumentException("Resource not found: " + pathName);
            }
            return JAXB.unmarshal(resource, Gpx.class);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to close GPX resource: " + pathName, e);
        }
    }
}
