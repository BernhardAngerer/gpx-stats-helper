package at.bernhardangerer.gpxStatsHelper.util;

import com.topografix.model.Track;
import com.topografix.model.TrackSegment;
import com.topografix.model.Waypoint;

import java.util.List;

public final class SpeedAvgCalculator {

    private static final double MOTION_MIN_SPEED = Double.parseDouble(PropertyUtil.loadConfigValue("motionMinSpeedThreshold"));

    private SpeedAvgCalculator() {
    }

    static TimedDistance fromWaypoints(final Waypoint fromWaypoint, final Waypoint toWaypoint) {
        final TimedDistance interval = TimedDistance.between(fromWaypoint, toWaypoint);
        return interval != null && isInMotion(interval) ? interval : null;
    }

    static boolean isInMotion(final TimedDistance interval) {
        return interval.speed() > MOTION_MIN_SPEED;
    }

    static TimedDistance fromWaypointList(final List<Waypoint> waypointList) {
        if (waypointList != null && waypointList.size() >= 2) {
            TimedDistance total = null;
            for (int count = 0; (count + 1) < waypointList.size(); count++) {
                final TimedDistance interval = fromWaypoints(waypointList.get(count), waypointList.get(count + 1));
                if (interval != null) {
                    total = total == null ? interval : total.plus(interval);
                }
            }
            return total;
        }
        return null;
    }

    static TimedDistance fromTrackSegment(final TrackSegment trackSegment) {
        if (trackSegment != null) {
            return fromWaypointList(trackSegment.getTrkpt());
        }
        return null;
    }

    static TimedDistance fromTrackSegmentList(final List<TrackSegment> trackSegmentList) {
        if (trackSegmentList != null && !trackSegmentList.isEmpty()) {
            TimedDistance total = null;
            for (final TrackSegment trackSegment : trackSegmentList) {
                final TimedDistance segment = fromTrackSegment(trackSegment);
                if (segment != null) {
                    total = total == null ? segment : total.plus(segment);
                }
            }
            return total;
        }
        return null;
    }

    /**
     * Calculates the average speed in motion in kilometers per hour.
     *
     * @param track the track to analyze
     * @return average moving speed, or {@code null} if there are no usable moving intervals
     */
    public static Double fromTrack(final Track track) {
        final TimedDistance total = track == null ? null : fromTrackSegmentList(track.getTrkseg());
        return total == null ? null : total.speed();
    }
}
