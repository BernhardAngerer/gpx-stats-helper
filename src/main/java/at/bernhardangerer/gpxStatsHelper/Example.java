package at.bernhardangerer.gpxStatsHelper;

import at.bernhardangerer.gpxStatsHelper.enumeration.SlopeSensitivity;
import at.bernhardangerer.gpxStatsHelper.enumeration.StepRoundingMode;
import at.bernhardangerer.gpxStatsHelper.exception.WebserviceCallException;
import at.bernhardangerer.gpxStatsHelper.model.AscentDescentPair;
import at.bernhardangerer.gpxStatsHelper.model.BoundingBox;
import at.bernhardangerer.gpxStatsHelper.model.DateTimeSegments;
import at.bernhardangerer.gpxStatsHelper.model.ElevationExtremes;
import at.bernhardangerer.gpxStatsHelper.model.ElevationProfile;
import at.bernhardangerer.gpxStatsHelper.model.api.GeocodeReverseModel;
import at.bernhardangerer.gpxStatsHelper.service.GeocodeService;
import at.bernhardangerer.gpxStatsHelper.util.DateTimeUtil;
import at.bernhardangerer.gpxStatsHelper.util.DistanceCalculator;
import at.bernhardangerer.gpxStatsHelper.util.DurationInMotionCalculator;
import at.bernhardangerer.gpxStatsHelper.util.DurationInRestCalculator;
import at.bernhardangerer.gpxStatsHelper.util.ElevationCalculator;
import at.bernhardangerer.gpxStatsHelper.util.ElevationExtremesCalculator;
import at.bernhardangerer.gpxStatsHelper.util.ElevationPeakUtil;
import at.bernhardangerer.gpxStatsHelper.util.GeoCoordinateConverter;
import at.bernhardangerer.gpxStatsHelper.util.GeocodeUtil;
import at.bernhardangerer.gpxStatsHelper.util.GeographicExtentUtil;
import at.bernhardangerer.gpxStatsHelper.util.GpxReader;
import at.bernhardangerer.gpxStatsHelper.util.PaceUtil;
import at.bernhardangerer.gpxStatsHelper.util.SlopeCalculator;
import at.bernhardangerer.gpxStatsHelper.util.SlopeUtil;
import at.bernhardangerer.gpxStatsHelper.util.SpeedAvgCalculator;
import at.bernhardangerer.gpxStatsHelper.util.SpeedMaxCalculator;
import at.bernhardangerer.gpxStatsHelper.util.TrackUtil;
import at.bernhardangerer.gpxStatsHelper.util.WaypointUtil;
import com.google.gson.JsonParseException;
import com.topografix.model.Gpx;
import com.topografix.model.Track;
import com.topografix.model.Waypoint;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URISyntaxException;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static at.bernhardangerer.gpxStatsHelper.util.Constants.CET;
import static at.bernhardangerer.gpxStatsHelper.util.Constants.ESCAPE_DOUBLE_QUOTES;
import static at.bernhardangerer.gpxStatsHelper.util.Constants.H;
import static at.bernhardangerer.gpxStatsHelper.util.Constants.KM;
import static at.bernhardangerer.gpxStatsHelper.util.Constants.KMPH;
import static at.bernhardangerer.gpxStatsHelper.util.Constants.M;
import static at.bernhardangerer.gpxStatsHelper.util.Constants.MIN_PER_KM;
import static at.bernhardangerer.gpxStatsHelper.util.Constants.MSL;
import static at.bernhardangerer.gpxStatsHelper.util.Constants.ONE_DECIMAL_FORMAT;
import static at.bernhardangerer.gpxStatsHelper.util.Constants.ONE_HUNDRED;
import static at.bernhardangerer.gpxStatsHelper.util.Constants.ONE_THOUSAND;
import static at.bernhardangerer.gpxStatsHelper.util.Constants.SPACE;
import static at.bernhardangerer.gpxStatsHelper.util.Constants.THREE;
import static at.bernhardangerer.gpxStatsHelper.util.Constants.TWO_DECIMAL_FORMAT;
import static at.bernhardangerer.gpxStatsHelper.util.DateTimeUtil.calcDateTimeDifference;
import static at.bernhardangerer.gpxStatsHelper.util.DateTimeUtil.calcDateTimeDifferenceInSeconds;
import static at.bernhardangerer.gpxStatsHelper.util.DateTimeUtil.convertFromSeconds;
import static at.bernhardangerer.gpxStatsHelper.util.WaypointUtil.formatWaypoint;

public final class Example {
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM);
    private static final String GEOPOSITION = " - Geoposition";

    private Example() {
    }

    /**
     * Load an example GPX file and calculate statistic parameters.
     *
     * @param args pass {@code --geocode} to request place names from the reverse-geocoding service
     */
    @SuppressWarnings({"checkstyle:UncommentedMain", "checkstyle:MultipleStringLiterals", "checkstyle:AvoidEscapedUnicodeCharacters",
        "checkstyle:MethodLength", "checkstyle:JavaNCSS"})
    public static void main(final String[] args) {
        final GeocodeService geocodeService = Arrays.asList(args).contains("--geocode") ? new GeocodeService() : null;
        final String pathName = "example/example1.gpx";
        final Gpx gpx = GpxReader.fromClasspath(pathName);
        System.out.println("File: \"" + pathName + ESCAPE_DOUBLE_QUOTES);
        final SlopeSensitivity slopeSensitivity = SlopeSensitivity.HIGHEST;

        if (gpx.getMetadata() != null) {
            System.out.println("\n\uD83D\uDDC2\uFE0F Metadata");
            if (gpx.getMetadata().getName() != null) {
                System.out.println("Name: \"" + gpx.getMetadata().getName() + ESCAPE_DOUBLE_QUOTES);
            }
            if (gpx.getMetadata().getAuthor() != null) {
                System.out.println("Author Name: \"" + gpx.getMetadata().getAuthor().getName() + ESCAPE_DOUBLE_QUOTES);
            }
            if (gpx.getMetadata().getCopyright() != null) {
                if (gpx.getMetadata().getCopyright().getYear() != null) {
                    System.out.println("Copyright Year: \"" + gpx.getMetadata().getCopyright().getYear().getYear() + ESCAPE_DOUBLE_QUOTES);
                }
                if (gpx.getMetadata().getCopyright().getAuthor() != null) {
                    System.out.println("Copyright Author: \"" + gpx.getMetadata().getCopyright().getAuthor() + ESCAPE_DOUBLE_QUOTES);
                }
            }
            if (gpx.getMetadata().getLink() != null && !gpx.getMetadata().getLink().isEmpty()) {
                gpx.getMetadata().getLink()
                        .forEach(linkType -> System.out.println("Link Href: \"" + linkType.getHref() + ESCAPE_DOUBLE_QUOTES));
            }
        }

        int count = 1;
        for (final Track track : gpx.getTrk()) {
            System.out.println("\n### Track Nr. " + count++
                    + (track.getName() != null ? " - \"" + track.getName() + ESCAPE_DOUBLE_QUOTES : "") + " ###");

            System.out.println("\n\uD83E\uDDED General Track Info");
            final long numberOfWaypoints = TrackUtil.countWaypoints(track);
            System.out.println("Number Of Waypoints: " + numberOfWaypoints);
            if (numberOfWaypoints == 0) {
                continue;
            }

            System.out.println("\n\uD83D\uDCCF Distance & Elevation");
            final ElevationProfile profile = DistanceCalculator.fromTrack(track, slopeSensitivity);
            final ElevationProfile distance = profile == null ? new ElevationProfile() : profile;
            final double totalDistance = distance.sum().doubleValue();
            System.out.println("Distance (Total): " + TWO_DECIMAL_FORMAT.format(totalDistance / ONE_THOUSAND) + SPACE + KM);
            System.out.println("Distance (Ascent): "
                    + TWO_DECIMAL_FORMAT.format(
                    (distance.getAscent() != null ? distance.getAscent().doubleValue() : 0) / ONE_THOUSAND) + SPACE + KM);
            System.out.println("Distance (Flat): "
                    + TWO_DECIMAL_FORMAT.format(
                    (distance.getFlat() != null ? distance.getFlat().doubleValue() : 0) / ONE_THOUSAND) + SPACE + KM);
            System.out.println("Distance (Descent): "
                    + TWO_DECIMAL_FORMAT.format(
                    (distance.getDescent() != null ? distance.getDescent().doubleValue() : 0) / ONE_THOUSAND) + SPACE + KM);
            System.out.println("Distance (Unknown Elevation): "
                    + TWO_DECIMAL_FORMAT.format(
                    (distance.getUnknown() != null ? distance.getUnknown().doubleValue() : 0) / ONE_THOUSAND) + SPACE + KM);

            final Waypoint firstWaypoint = WaypointUtil.findFirstWaypoint(track);
            final Waypoint lastWaypoint = WaypointUtil.findLastWaypoint(track);

            final AscentDescentPair elevation = ElevationCalculator.fromTrack(track);
            if (elevation != null) {
                final BigDecimal elevationAscent = elevation.getAscent() != null ? elevation.getAscent() : BigDecimal.ZERO;
                final BigDecimal elevationDescent = elevation.getDescent() != null ? elevation.getDescent() : BigDecimal.ZERO;
                System.out.println("Elevation (Ascent): " + elevationAscent.setScale(0, RoundingMode.HALF_UP) + SPACE + M);
                System.out.println("Elevation (Descent): " + elevationDescent.setScale(0, RoundingMode.HALF_UP) + SPACE + M);
            }

            final ElevationExtremes elevationExtremes = ElevationExtremesCalculator.fromTrack(track);
            if (elevationExtremes != null) {
                final Waypoint highestWaypoint = elevationExtremes.getHighestPoint();
                System.out.println("Highest Point: "
                        + highestWaypoint.getEle().setScale(0, RoundingMode.HALF_UP) + SPACE + MSL);
                final Waypoint lowestWaypoint = elevationExtremes.getLowestPoint();
                System.out.println("Lowest Point: "
                        + lowestWaypoint.getEle().setScale(0, RoundingMode.HALF_UP) + SPACE + MSL);
            }

            final Double slope = SlopeUtil.calcSlopePercent(firstWaypoint, lastWaypoint);
            if (slope != null) {
                System.out.println("Slope between start and end point: " + ONE_DECIMAL_FORMAT.format(slope) + " %");
            }

            final int percentageStep = 10;
            final Map<Integer, Double> percentageStepMap =
                    SlopeCalculator.fromTrack(track, percentageStep, StepRoundingMode.DOWN, slopeSensitivity);
            percentageStepMap.entrySet().stream()
                    .sorted(Map.Entry.<Integer, Double>comparingByKey().reversed())
                    .forEach(entry -> System.out.println(
                            "Slope " + entry.getKey() + " to " + (entry.getKey() + percentageStep) + " % -> "
                                    + TWO_DECIMAL_FORMAT.format(entry.getValue() / ONE_THOUSAND) + SPACE + KM));

            System.out.println("\n\uD83D\uDDFA\uFE0F Geographic Extents");
            final BoundingBox boundingBox = GeographicExtentUtil.findBounding(track);
            System.out.println("Latitude Range: " + boundingBox.minLat() + " => " + boundingBox.maxLat());
            System.out.println("Longitude Range: " + boundingBox.minLon() + " => " + boundingBox.maxLon());

            System.out.println("\n⏱\uFE0F Time & Duration");
            Long durationTotal = null;
            if (firstWaypoint.getTime() != null && lastWaypoint.getTime() != null) {
                durationTotal = calcDateTimeDifferenceInSeconds(firstWaypoint.getTime(), lastWaypoint.getTime());
                final DateTimeSegments displayDuration = calcDateTimeDifference(firstWaypoint.getTime(), lastWaypoint.getTime());
                System.out.println("Duration (Total): " + displayDuration.format() + SPACE + H);
            }

            final Long durationInMotion = DurationInMotionCalculator.fromTrack(track);
            if (durationInMotion != null) {
                System.out.println("Duration (Motion): " + convertFromSeconds(durationInMotion).format() + SPACE + H);
            }

            final Long durationAtRest = DurationInRestCalculator.fromTrack(track);
            if (durationAtRest != null) {
                System.out.println("Duration (Rest): " + convertFromSeconds(durationAtRest).format() + SPACE + H);
            }

            if (firstWaypoint.getTime() != null && lastWaypoint.getTime() != null) {
                System.out.println("Start Time: " + DATE_TIME_FORMATTER.format(
                        DateTimeUtil.convertFromUtcTime(firstWaypoint.getTime(), CET)) + SPACE + H);
                System.out.println("End Time: " + DATE_TIME_FORMATTER.format(
                        DateTimeUtil.convertFromUtcTime(lastWaypoint.getTime(), CET)) + SPACE + H);
            }

            System.out.println("\n\uD83D\uDEB4 Speed & Movement");
            final Double speedMax = SpeedMaxCalculator.fromTrack(track);
            if (speedMax != null) {
                System.out.println("Speed (Maximum): " + ONE_DECIMAL_FORMAT.format(speedMax) + SPACE + KMPH);
            }

            final Double averageSpeed = SpeedAvgCalculator.fromTrack(track);
            if (averageSpeed != null) {
                System.out.println("Speed (Average): " + ONE_DECIMAL_FORMAT.format(averageSpeed) + SPACE + KMPH);
            }

            if (durationTotal != null && totalDistance > 0) {
                final double paceTotal = PaceUtil.calculatePace(totalDistance, durationTotal);
                System.out.println("Pace Average (Total): " + PaceUtil.format(paceTotal) + SPACE + MIN_PER_KM);
            }
            if (durationInMotion != null) {
                final double paceInMotion = PaceUtil.calculatePace(totalDistance, durationInMotion);
                System.out.println("Pace Average (Motion): " + PaceUtil.format(paceInMotion) + SPACE + MIN_PER_KM);
            }

            System.out.println("\n\uD83D\uDCCD Geopositions");
            System.out.println("Start Position: " + formatWaypoint(firstWaypoint));
            System.out.println("End Position: " + formatWaypoint(lastWaypoint));

            final Waypoint farthestWaypoint = WaypointUtil.findFarthestWaypoint(firstWaypoint, track);
            System.out.println("Farthest Point: " + formatWaypoint(farthestWaypoint));

            final List<Waypoint> positivePeaks =
                    ElevationPeakUtil.findPositivePeaksFromTrack(track, BigDecimal.valueOf(ONE_HUNDRED));
            final AtomicInteger counter = new AtomicInteger(0);
            positivePeaks.forEach(
                    waypoint -> System.out.println("Positive Peak " + counter.incrementAndGet() + ": " + formatWaypoint(waypoint)));

            final List<Waypoint> negativePeaks =
                    ElevationPeakUtil.findNegativePeaksFromTrack(track, BigDecimal.valueOf(ONE_HUNDRED));
            counter.set(0);
            negativePeaks.forEach(
                    waypoint -> System.out.println("Negative Peak " + counter.incrementAndGet() + ": " + formatWaypoint(waypoint)));

            System.out.println("\n\uD83D\uDD04 Coordinate Format Conversion");
            System.out.println(formatWaypoint(firstWaypoint, false) + " -> " + GeoCoordinateConverter.waypointToDms(firstWaypoint));

            if (geocodeService != null && !Thread.currentThread().isInterrupted()) {
                printGeolocation(geocodeService, firstWaypoint, lastWaypoint);
            }
        }
    }

    @SuppressWarnings("checkstyle:AvoidEscapedUnicodeCharacters")
    private static void printGeolocation(final GeocodeService service, final Waypoint firstWaypoint, final Waypoint lastWaypoint) {
        System.out.println("\n\uD83D\uDDE3\uFE0F Geolocation Metadata");
        System.out.println("Geocoding data: OpenStreetMap contributors (https://www.openstreetmap.org/copyright)");
        try {
            final GeocodeReverseModel startPos = getGeocodeReverseModel(service, firstWaypoint);
            final double[] bounds = startPos.getBoundingBox();
            if (bounds != null && bounds.length > THREE && GeocodeUtil.isBounded(lastWaypoint.getLat().doubleValue(),
                    lastWaypoint.getLon().doubleValue(), bounds[0], bounds[2], bounds[1], bounds[THREE])) {
                printPosition("Start = End", startPos, firstWaypoint);
            } else {
                printPosition("Start", startPos, firstWaypoint);
                final GeocodeReverseModel endPos = getGeocodeReverseModel(service, lastWaypoint);
                printPosition("End", endPos, lastWaypoint);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException | URISyntaxException | WebserviceCallException | JsonParseException e) {
            System.err.println("Reverse geocoding failed: " + e.getMessage());
        }
    }

    private static GeocodeReverseModel getGeocodeReverseModel(final GeocodeService service, final Waypoint waypoint)
            throws IOException, URISyntaxException, WebserviceCallException, InterruptedException {
        // The example uses the public service. Space each lookup at least one second apart.
        TimeUnit.SECONDS.sleep(1);
        final GeocodeReverseModel result = GeocodeUtil.convertFromJson(service.reverseGeocodeAsJson(waypoint));
        if (result == null) {
            throw new IOException("Reverse-geocoding response was empty");
        }
        return result;
    }

    private static void printPosition(final String label, final GeocodeReverseModel location, final Waypoint waypoint) {
        final String text = label + GEOPOSITION;
        System.out.println(text + ": " + location.getDisplayName());
        System.out.println(text + " URL: " + GeocodeUtil.createOpenStreetMapUrl(waypoint));
    }
}
