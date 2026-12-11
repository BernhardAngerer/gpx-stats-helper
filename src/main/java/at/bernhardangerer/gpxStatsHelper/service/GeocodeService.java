package at.bernhardangerer.gpxStatsHelper.service;

import at.bernhardangerer.gpxStatsHelper.enumeration.OutputFormat;
import at.bernhardangerer.gpxStatsHelper.exception.WebserviceCallException;
import at.bernhardangerer.gpxStatsHelper.util.PropertyUtil;
import at.bernhardangerer.gpxStatsHelper.webservice.ApiClient;
import com.topografix.model.Waypoint;
import org.apache.hc.core5.net.URIBuilder;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.util.Objects;

public final class GeocodeService {

    private static final String DEFAULT_USER_AGENT = "gpx-stats-helper (https://github.com/BernhardAngerer/gpx-stats-helper)";
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(10);
    private static final String ZERO = "0";
    private static final String ONE = "1";
    private static final int EIGHTEEN = 18;
    private final URI endpoint;
    private final ApiClient client;
    private final String userAgent;

    public GeocodeService() {
        this(URI.create(PropertyUtil.loadConfigValue("reverseBaseUrl")),
                HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build());
    }

    /**
     * Uses a Nominatim-compatible endpoint and the supplied HTTP transport settings.
     *
     * @param endpoint the full reverse-geocoding endpoint URI
     * @param client the HTTP client to use
     */
    public GeocodeService(final URI endpoint, final HttpClient client) {
        this(endpoint, client, DEFAULT_USER_AGENT);
    }

    /**
     * Uses a Nominatim-compatible endpoint, HTTP client, and application identifier.
     *
     * @param endpoint the full reverse-geocoding endpoint URI
     * @param client the HTTP client to use
     * @param userAgent the application's identifying User-Agent header value
     */
    public GeocodeService(final URI endpoint, final HttpClient client, final String userAgent) {
        this.endpoint = Objects.requireNonNull(endpoint, "Endpoint must not be null");
        this.client = new ApiClient(client);
        this.userAgent = Objects.requireNonNull(userAgent, "User-Agent must not be null");
    }

    /**
     * Performs reverse geocoding for the specified latitude and longitude using the configured endpoint,
     * and returns the result in JSON format.
     *
     * @param lat the latitude value as a string
     * @param lon the longitude value as a string
     * @return a JSON string representing the reverse-geocoded location
     * @throws IOException if an I/O error occurs
     * @throws WebserviceCallException if the web service call fails or returns a non-successful status
     * @throws InterruptedException if the operation is interrupted
     * @throws URISyntaxException if the generated URI is invalid
     */
    public String reverseGeocodeAsJson(final String lat, final String lon)
            throws IOException, WebserviceCallException, InterruptedException, URISyntaxException {
        return reverseGeocode(lat, lon, OutputFormat.JSON, EIGHTEEN, true, false, false, false);
    }

    /**
     * Performs reverse geocoding using coordinates from the given {@link Waypoint},
     * and returns the result in JSON format.
     *
     * @param waypoint the {@code Waypoint} object containing latitude and longitude (must not be {@code null})
     * @return a JSON string representing the reverse-geocoded location
     * @throws IOException if an I/O error occurs
     * @throws WebserviceCallException if the web service call fails or returns a non-successful status
     * @throws InterruptedException if the operation is interrupted
     * @throws URISyntaxException if the generated URI is invalid
     */
    public String reverseGeocodeAsJson(final Waypoint waypoint)
            throws IOException, WebserviceCallException, InterruptedException, URISyntaxException {
        return reverseGeocodeAsJson(waypoint.getLat().toString(), waypoint.getLon().toString());
    }

    /**
     * Executes a reverse geocoding request with advanced options.
     *
     * @param lat the latitude as a string
     * @param lon the longitude as a string
     * @param outputFormat desired output format (e.g., {@code JSON}, {@code XML})
     * @param zoomLevel level of detail (0 = continent, 18 = building)
     * @param addressDetails if {@code true}, include address breakdown (e.g., street, city)
     * @param extraTags if {@code true}, include additional tags such as website, opening hours
     * @param nameDetails if {@code true}, include multilingual name details
     * @param polygonSvg if {@code true}, return the location's shape as an SVG polygon
     * @return a string representing the geocoded result, formatted according to the selected output format
     * @throws IOException if an I/O error occurs
     * @throws WebserviceCallException if the web service call fails or returns a non-successful status
     * @throws InterruptedException if the operation is interrupted
     * @throws URISyntaxException if the generated URI is invalid
     */
    @SuppressWarnings("checkstyle:ParameterNumber")
    public String reverseGeocode(final String lat, final String lon, final OutputFormat outputFormat, final int zoomLevel,
                                 final boolean addressDetails, final boolean extraTags, final boolean nameDetails,
                                 final boolean polygonSvg)
            throws IOException, WebserviceCallException, InterruptedException, URISyntaxException {
        final URIBuilder builder = new URIBuilder(endpoint);
        builder.setParameter("lat", lat);
        builder.setParameter("lon", lon);
        builder.setParameter("format", outputFormat.getFormat());
        builder.setParameter("zoom", String.valueOf(zoomLevel));
        builder.setParameter("addressdetails", addressDetails ? ONE : ZERO);
        builder.setParameter("extratags", extraTags ? ONE : ZERO);
        builder.setParameter("namedetails", nameDetails ? ONE : ZERO);
        builder.setParameter("polygon_svg", polygonSvg ? ONE : ZERO);

        final HttpRequest request = HttpRequest.newBuilder(builder.build())
                .timeout(REQUEST_TIMEOUT)
                .header("User-Agent", userAgent)
                .GET()
                .build();
        return client.send(request);
    }
}
