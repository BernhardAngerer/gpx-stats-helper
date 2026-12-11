package at.bernhardangerer.gpxStatsHelper.util;

import com.topografix.model.Track;
import com.topografix.model.TrackSegment;
import com.topografix.model.Waypoint;

import java.util.List;

public final class DurationInMotionCalculator {

    private DurationInMotionCalculator() {
    }

    static Long fromWaypoints(final Waypoint fromWaypoint, final Waypoint toWaypoint) {
        return wholeSeconds(SpeedAvgCalculator.fromWaypoints(fromWaypoint, toWaypoint));
    }

    static Long fromWaypointList(final List<Waypoint> waypointList) {
        return wholeSeconds(SpeedAvgCalculator.fromWaypointList(waypointList));
    }

    static Long fromTrackSegment(final TrackSegment trackSegment) {
        return wholeSeconds(SpeedAvgCalculator.fromTrackSegment(trackSegment));
    }

    static Long fromTrackSegmentList(final List<TrackSegment> trackSegmentList) {
        return wholeSeconds(SpeedAvgCalculator.fromTrackSegmentList(trackSegmentList));
    }

    private static Long wholeSeconds(final TimedDistance total) {
        return total == null ? null : total.duration().toSeconds();
    }

    /**
     * Calculates the duration in motion, truncating to whole seconds after summing all intervals.
     *
     * @param track the track to analyze
     * @return the duration in motion in seconds, or {@code null} if there are no usable moving intervals
     */
    public static Long fromTrack(final Track track) {
        if (track != null) {
            return fromTrackSegmentList(track.getTrkseg());
        }
        return null;
    }

    /**
     * Calculates recorded time at rest using {@link DurationInRestCalculator#fromTrack(Track)}.
     *
     * @param track the track to analyze
     * @return the duration at rest, or {@code null} if there are no usable timed pairs
     */
    public static Long atRestFromTrack(final Track track) {
        return DurationInRestCalculator.fromTrack(track);
    }
}
