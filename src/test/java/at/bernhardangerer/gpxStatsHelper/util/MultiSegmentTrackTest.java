package at.bernhardangerer.gpxStatsHelper.util;

import at.bernhardangerer.gpxStatsHelper.enumeration.SlopeSensitivity;
import at.bernhardangerer.gpxStatsHelper.enumeration.StepRoundingMode;
import at.bernhardangerer.gpxStatsHelper.model.AscentDescentPair;
import at.bernhardangerer.gpxStatsHelper.model.BoundingBox;
import com.topografix.model.Track;
import com.topografix.model.TrackSegment;
import com.topografix.model.Waypoint;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MultiSegmentTrackTest {

    @Test
    void trackWithOnlyEmptySegmentsHasNoStatistics() {
        final Track track = new Track();
        track.getTrkseg().addAll(List.of(new TrackSegment(), new TrackSegment()));

        assertEquals(0, TrackUtil.countWaypoints(track));
        assertFalse(TrackUtil.allWaypointsWithTime(track));
        assertFalse(TrackUtil.allWaypointsWithElevation(track));
        assertNull(WaypointUtil.findFirstWaypoint(track));
        assertNull(WaypointUtil.findLastWaypoint(track));
        assertNull(GeographicExtentUtil.findBounding(track));
        assertNull(DistanceCalculator.fromTrack(track, SlopeSensitivity.LOW));
        assertNull(ElevationCalculator.fromTrack(track));
        assertNull(SpeedAvgCalculator.fromTrack(track));
        assertNull(SpeedMaxCalculator.fromTrack(track));
        assertNull(DurationInMotionCalculator.fromTrack(track));
        assertNull(DurationInRestCalculator.fromTrack(track));
        assertTrue(SlopeCalculator.fromTrack(track, 10, StepRoundingMode.DOWN, SlopeSensitivity.LOW).isEmpty());
        assertTrue(ElevationPeakUtil.findPositivePeaksFromTrack(track, BigDecimal.TEN).isEmpty());
        assertTrue(ElevationPeakUtil.findNegativePeaksFromTrack(track, BigDecimal.TEN).isEmpty());
    }

    @Test
    void combinesSegmentsWithoutCountingTheGapsAsTravelOrRest() {
        final Track track = GpxReader.fromString("""
                <gpx xmlns="http://www.topografix.com/GPX/1/1" version="1.1" creator="test">
                  <trk>
                    <trkseg/>
                    <trkseg>
                      <trkpt lat="0" lon="0"><ele>100</ele><time>2025-01-01T10:00:00Z</time></trkpt>
                      <trkpt lat="0" lon="0.001"><ele>120</ele><time>2025-01-01T10:00:10Z</time></trkpt>
                      <trkpt lat="0" lon="0.001"><ele>120</ele><time>2025-01-01T10:00:15Z</time></trkpt>
                    </trkseg>
                    <trkseg/>
                    <trkseg>
                      <trkpt lat="2" lon="3"><ele>400</ele><time>2025-01-01T10:30:00Z</time></trkpt>
                    </trkseg>
                    <trkseg>
                      <trkpt lat="1" lon="1"><ele>190</ele><time>2025-01-01T11:00:00Z</time></trkpt>
                      <trkpt lat="1" lon="1.002"><ele>160</ele><time>2025-01-01T11:00:30Z</time></trkpt>
                    </trkseg>
                    <trkseg/>
                  </trk>
                </gpx>
                """).getTrk().get(0);
        final List<Waypoint> uphill = track.getTrkseg().get(1).getTrkpt();
        final List<Waypoint> downhill = track.getTrkseg().get(4).getTrkpt();
        final Waypoint start = uphill.get(0);
        final Waypoint end = downhill.get(1);
        assertEquals(6, TrackUtil.countWaypoints(track));
        assertTrue(TrackUtil.allWaypointsWithTime(track));
        assertTrue(TrackUtil.allWaypointsWithElevation(track));
        assertSame(start, WaypointUtil.findFirstWaypoint(track));
        assertSame(end, WaypointUtil.findLastWaypoint(track));
        assertEquals(new BoundingBox(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.valueOf(2), BigDecimal.valueOf(3)),
                GeographicExtentUtil.findBounding(track));

        final double uphillDistance = Math.hypot(DistanceUtil.calcHaversineDistance(start, uphill.get(1)), 20);
        final double downhillDistance = Math.hypot(DistanceUtil.calcHaversineDistance(downhill.get(0), end), 30);
        final double total = uphillDistance + downhillDistance;
        assertEquals(total, DistanceCalculator.fromTrack(track, SlopeSensitivity.LOW).sum().doubleValue(), 0.000001);
        assertEquals(new AscentDescentPair(BigDecimal.valueOf(20), BigDecimal.valueOf(30)), ElevationCalculator.fromTrack(track));
        assertEquals(total * 3.6 / 40, SpeedAvgCalculator.fromTrack(track), 0.000001);
        assertEquals(uphillDistance * 3.6 / 10, SpeedMaxCalculator.fromTrack(track), 0.000001);
        assertEquals(40L, DurationInMotionCalculator.fromTrack(track));
        assertEquals(5L, DurationInRestCalculator.fromTrack(track));

        final Map<Integer, Double> buckets = SlopeCalculator.fromTrack(track, 10, StepRoundingMode.DOWN, SlopeSensitivity.LOW);
        assertEquals(2, buckets.size());
        assertEquals(uphillDistance, buckets.get(10), 0.000001);
        assertEquals(downhillDistance, buckets.get(-20), 0.000001);
        assertEquals(List.of(uphill.get(1), downhill.get(0)), ElevationPeakUtil.findPositivePeaksFromTrack(track, BigDecimal.TEN));
        assertEquals(List.of(start, end), ElevationPeakUtil.findNegativePeaksFromTrack(track, BigDecimal.TEN));
    }
}
