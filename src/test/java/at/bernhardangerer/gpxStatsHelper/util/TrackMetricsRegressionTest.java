package at.bernhardangerer.gpxStatsHelper.util;

import at.bernhardangerer.gpxStatsHelper.enumeration.SlopeSensitivity;
import at.bernhardangerer.gpxStatsHelper.model.ElevationProfile;
import com.topografix.model.Track;
import com.topografix.model.TrackSegment;
import com.topografix.model.Waypoint;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static at.bernhardangerer.gpxStatsHelper.util.WaypointUtil.createWaypoint;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TrackMetricsRegressionTest {

    private static final LocalDateTime START = LocalDateTime.of(2025, 1, 1, 0, 0);

    @Test
    void missingElevationUsesHorizontalDistanceAndStillAllowsMotionMetrics() {
        final Waypoint start = createWaypoint(47, 12, 500, START);
        final Waypoint end = createWaypoint(47, 12.001, 501, START.plusSeconds(10));
        end.setEle(null);
        final Track track = trackWithPoints(start, end);

        final double horizontalDistance = DistanceUtil.calcHaversineDistance(start, end);
        final ElevationProfile profile = DistanceCalculator.fromTrack(track, SlopeSensitivity.HIGHEST);
        assertEquals(horizontalDistance, profile.sum().doubleValue(), 0.000001);
        assertEquals(horizontalDistance, profile.getUnknown().doubleValue(), 0.000001);
        assertNull(SlopeUtil.calcSlopePercent(start, end));
        assertEquals(horizontalDistance * 0.36, SpeedAvgCalculator.fromTrack(track), 0.000001);
        assertEquals(horizontalDistance * 0.36, SpeedMaxCalculator.fromTrack(track), 0.000001);
        assertEquals(10L, DurationInMotionCalculator.fromTrack(track));

        end.setLon(start.getLon());
        assertEquals(0.0, DistanceCalculator.fromTrack(track, SlopeSensitivity.HIGHEST).sum().doubleValue());
        assertNull(DurationInMotionCalculator.fromTrack(track));
    }

    @Test
    void accumulatesSubsecondIntervalsAndSkipsNonIncreasingTimes() {
        final Waypoint first = createWaypoint(0, 0, 10, START);
        final Waypoint second = createWaypoint(0, 0.001, 10, START.plusNanos(600_000_000));
        final Waypoint third = createWaypoint(0, 0.003, 10, START.plusNanos(1_200_000_000));
        final Waypoint duplicateTime = createWaypoint(0, 0.004, 10, third.getTime());
        final Waypoint earlierTime = createWaypoint(0, 0.005, 10, START);
        final Track track = trackWithPoints(first, second, third, duplicateTime, earlierTime);

        final double firstDistance = DistanceUtil.calcHaversineDistance(first, second);
        final double secondDistance = DistanceUtil.calcHaversineDistance(second, third);
        assertEquals((firstDistance + secondDistance) * 3.6 / 1.2, SpeedAvgCalculator.fromTrack(track), 0.000001);
        assertEquals(secondDistance * 3.6 / 0.6, SpeedMaxCalculator.fromTrack(track), 0.000001);
        assertEquals(1L, DurationInMotionCalculator.fromTrack(track));
    }

    @Test
    void slopeIsUnavailableWhenBothPointsHaveTheSameCoordinates() {
        final Waypoint start = createWaypoint(47, 12, 500);
        final Waypoint end = createWaypoint(47, 12, 510);

        assertNull(SlopeUtil.calcSlopePercent(start, end));
    }

    private static Track trackWithPoints(final Waypoint... points) {
        final TrackSegment segment = new TrackSegment();
        segment.getTrkpt().addAll(List.of(points));
        final Track track = new Track();
        track.getTrkseg().add(segment);
        return track;
    }
}
