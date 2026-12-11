package at.bernhardangerer.gpxStatsHelper.util;

import com.topografix.model.Waypoint;

import java.time.Duration;

record TimedDistance(double distance, Duration duration) {

    static TimedDistance between(final Waypoint start, final Waypoint end) {
        if (start == null || end == null || start.getTime() == null || end.getTime() == null
                || !end.getTime().isAfter(start.getTime())) {
            return null;
        }
        final Double distance = DistanceUtil.calcDistance(start, end);
        return distance == null ? null : new TimedDistance(distance, Duration.between(start.getTime(), end.getTime()));
    }

    TimedDistance plus(final TimedDistance other) {
        return new TimedDistance(distance + other.distance, duration.plus(other.duration));
    }

    double speed() {
        return SpeedUtil.calculateSpeed(distance, duration);
    }
}
