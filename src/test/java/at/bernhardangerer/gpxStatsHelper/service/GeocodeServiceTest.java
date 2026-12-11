package at.bernhardangerer.gpxStatsHelper.service;

import at.bernhardangerer.gpxStatsHelper.enumeration.OutputFormat;
import at.bernhardangerer.gpxStatsHelper.exception.WebserviceCallException;
import at.bernhardangerer.gpxStatsHelper.model.api.GeocodeReverseModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static at.bernhardangerer.gpxStatsHelper.util.GeocodeUtil.convertFromJson;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GeocodeServiceTest {

    @Mock
    private HttpClient clientMock;

    @Mock
    private HttpResponse<String> response;

    private GeocodeService geocodeService;

    @BeforeEach
    void setUp() throws Exception {
        this.geocodeService = new GeocodeService(URI.create("https://geocoder.example/reverse"), clientMock, "gpx-stats-helper-test");
        when(clientMock.<String>send(any(), any())).thenReturn(response);
        when(response.statusCode()).thenReturn(200);
    }

    @Test
    void reverseGeocodeSimple() throws IOException, URISyntaxException, WebserviceCallException, InterruptedException {
        final String mockedResult = loadTestFile("ReverseGeocodeSimple.json");
        when(response.body()).thenReturn(mockedResult);

        final String resultJson = geocodeService.reverseGeocodeAsJson(String.valueOf(47.392036), String.valueOf(11.266654));
        assertNotNull(resultJson);
        final GeocodeReverseModel model = convertFromJson(resultJson);
        assertNotNull(model);
        assertTrue(model.getDisplayName().length() > 30);
        assertTrue(model.getDisplayName().contains("Scharnitz"));
        assertNotNull(model.getBoundingBox());
        assertNotNull(model.getAddress());
        assertNotNull(model.getLat());
        assertNotNull(model.getLon());
        assertNotNull(model.getLicence());
        assertTrue(model.getPlaceId() > 0);
        assertTrue(model.getOsmId() > 0);
        assertNotNull(model.getOsmType());
        assertNull(model.getExtraTags());
        assertNull(model.getSvg());
        assertNull(model.getNameDetails());

        final ArgumentCaptor<HttpRequest> request = ArgumentCaptor.forClass(HttpRequest.class);
        verify(clientMock).send(request.capture(), any());
        assertEquals(Duration.ofSeconds(10), request.getValue().timeout().orElseThrow());
    }

    @Test
    void reverseGeocodeComplex() throws IOException, URISyntaxException, WebserviceCallException, InterruptedException {
        final String mockedResult = loadTestFile("ReverseGeocodeComplex.json");
        when(response.body()).thenReturn(mockedResult);

        final String resultJson = geocodeService.reverseGeocode(String.valueOf(47.392036), String.valueOf(11.266654),
                OutputFormat.JSON, 10, true, true, true, true);
        assertNotNull(resultJson);
        final GeocodeReverseModel model = convertFromJson(resultJson);
        assertNotNull(model);
        assertTrue(model.getDisplayName().contains("Scharnitz"));
        assertNotNull(model.getBoundingBox());
        assertNotNull(model.getAddress());
        assertNotNull(model.getLat());
        assertNotNull(model.getLon());
        assertNotNull(model.getLicence());
        assertTrue(model.getPlaceId() > 0);
        assertTrue(model.getOsmId() > 0);
        assertNotNull(model.getOsmType());
        assertNotNull(model.getExtraTags());
        assertNotNull(model.getSvg());
        assertNotNull(model.getNameDetails());

        verify(clientMock).send(any(), any());
    }

    private String loadTestFile(final String fileName) throws IOException {
        try (InputStream is = getClass().getResourceAsStream("/" + fileName)) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
