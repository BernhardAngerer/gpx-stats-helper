package at.bernhardangerer.gpxStatsHelper.service;

import at.bernhardangerer.gpxStatsHelper.enumeration.OutputFormat;
import at.bernhardangerer.gpxStatsHelper.exception.WebserviceCallException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.apache.hc.core5.http.NameValuePair;
import org.apache.hc.core5.net.URIBuilder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import static at.bernhardangerer.gpxStatsHelper.util.WaypointUtil.createWaypoint;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeocodeServiceHttpTest {

    private static final String PATH = "/geocoding/reverse";
    private static final String BODY = "{\"display_name\":\"Stub place\"}";
    private static final String USER_AGENT = "gpx-stats-helper-test/1.0";
    private final AtomicReference<Request> lastRequest = new AtomicReference<>();
    private HttpServer server;

    @BeforeEach
    void startStub() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
    }

    @AfterEach
    void stopStub() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void sendsAdvancedOptionsToTheConfiguredEndpoint() throws Exception {
        server.createContext(PATH, exchange -> respond(exchange, 200));
        final GeocodeService service = new GeocodeService(endpoint("?lang=de&lat=old"), HttpClient.newHttpClient(), USER_AGENT);

        assertEquals(BODY, service.reverseGeocode("+47.25", "-12.75", OutputFormat.GEO_JSON, 11, false, true, true, true));

        final Request request = lastRequest.get();
        assertEquals("GET", request.method());
        assertEquals(PATH, request.uri().getPath());
        assertEquals(USER_AGENT, request.userAgent());
        assertEquals(Map.of("lang", "de", "lat", "+47.25", "lon", "-12.75", "format", "geojson", "zoom", "11",
                "addressdetails", "0", "extratags", "1", "namedetails", "1", "polygon_svg", "1"), query(request.uri()));
    }

    @Test
    void sendsDefaultJsonOptionsForWaypoint() throws Exception {
        server.createContext(PATH, exchange -> respond(exchange, 200));
        final GeocodeService service = new GeocodeService(endpoint(""), HttpClient.newHttpClient());

        assertEquals(BODY, service.reverseGeocodeAsJson(createWaypoint(47.25, -12.75, 587)));

        final Request request = lastRequest.get();
        assertNotNull(request.userAgent());
        assertTrue(request.userAgent().contains("gpx-stats-helper"));
        assertEquals(Map.of("lat", "47.25", "lon", "-12.75", "format", "json", "zoom", "18",
                "addressdetails", "1", "extratags", "0", "namedetails", "0", "polygon_svg", "0"), query(request.uri()));
    }

    @ParameterizedTest
    @ValueSource(ints = {429, 503})
    void reportsNonSuccessfulResponses(final int status) {
        server.createContext(PATH, exchange -> respond(exchange, status));
        final GeocodeService service = new GeocodeService(endpoint(""), HttpClient.newHttpClient());

        final WebserviceCallException failure =
                assertThrows(WebserviceCallException.class, () -> service.reverseGeocodeAsJson("47.25", "-12.75"));
        assertEquals("Endpoint responded with status code " + status, failure.getMessage());
    }

    private URI endpoint(final String query) {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + PATH + query);
    }

    private void respond(final HttpExchange exchange, final int status) throws IOException {
        try {
            lastRequest.set(new Request(exchange.getRequestMethod(), exchange.getRequestURI(),
                    exchange.getRequestHeaders().getFirst("User-Agent")));
            final byte[] response = BODY.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, response.length);
            exchange.getResponseBody().write(response);
        } finally {
            exchange.close();
        }
    }

    private static Map<String, String> query(final URI uri) {
        return new URIBuilder(uri).getQueryParams().stream()
                .collect(Collectors.toMap(NameValuePair::getName, NameValuePair::getValue));
    }

    private record Request(String method, URI uri, String userAgent) {
    }
}
