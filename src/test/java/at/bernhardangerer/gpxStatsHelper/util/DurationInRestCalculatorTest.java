package at.bernhardangerer.gpxStatsHelper.util;

import com.topografix.model.Track;
import com.topografix.model.TrackSegment;
import com.topografix.model.Waypoint;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static at.bernhardangerer.gpxStatsHelper.util.WaypointUtil.createWaypoint;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DurationInRestCalculatorTest {

    private static final LocalDateTime START = LocalDateTime.of(2025, 1, 1, 12, 0);

    @Test
    void returnsNullForNullTrackOrSinglePoint() {
        assertNull(DurationInRestCalculator.fromTrack(null));
        assertNull(DurationInRestCalculator.fromTrack(track(segment(createWaypoint(0, 0, 100, START)))));
    }

    @Test
    void returnsZeroWhenEveryUsableIntervalIsMoving() {
        final Track track = track(segment(
                createWaypoint(0, 0, 100, START),
                createWaypoint(0, 0.001, 100, START.plusSeconds(10)),
                createWaypoint(0, 0.002, 100, START.plusSeconds(20))));

        assertEquals(0L, DurationInRestCalculator.fromTrack(track));
    }

    @Test
    void countsSlowDriftAsRestWhenElevationIsMissing() {
        final Waypoint start = createWaypoint(0, 0, 100, START);
        final Waypoint end = createWaypoint(0, 0.00001, 100, START.plusSeconds(20));
        end.setEle(null);

        assertEquals(20L, DurationInRestCalculator.fromTrack(track(segment(start, end))));
    }

    @Test
    void skipsMissingDuplicateAndBackwardTimestampsButUsesLaterValidIntervals() {
        final TrackSegment segment = segment(
                createWaypoint(0, 0, 100, START),
                createWaypoint(0, 0, 100, START),
                createWaypoint(0, 0, 100, START.minusSeconds(1)),
                createWaypoint(0, 0, 100),
                createWaypoint(0, 0, 100, START.plusSeconds(20)));
        final Track track = track(segment);

        assertNull(DurationInRestCalculator.fromTrack(track));

        segment.getTrkpt().add(createWaypoint(0, 0, 100, START.plusSeconds(27)));
        assertEquals(7L, DurationInRestCalculator.fromTrack(track));
    }

    @Test
    void sumsFractionalRestAcrossSegmentsBeforeTruncatingToSeconds() {
        final LocalDateTime later = START.plusHours(1);
        final Track track = track(
                segment(createWaypoint(0, 0, 100, START),
                        createWaypoint(0, 0, 100, START.plusNanos(600_000_000))),
                segment(createWaypoint(0, 0, 100, later),
                        createWaypoint(0, 0, 100, later.plusNanos(600_000_000))));

        assertEquals(1L, DurationInRestCalculator.fromTrack(track));
        assertEquals(1L, DurationInMotionCalculator.atRestFromTrack(track));
    }

    private static TrackSegment segment(final Waypoint... points) {
        final TrackSegment segment = new TrackSegment();
        segment.getTrkpt().addAll(List.of(points));
        return segment;
    }

    private static Track track(final TrackSegment... segments) {
        final Track track = new Track();
        track.getTrkseg().addAll(List.of(segments));
        return track;
    }
}
