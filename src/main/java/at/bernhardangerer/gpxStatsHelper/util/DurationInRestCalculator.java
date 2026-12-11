package at.bernhardangerer.gpxStatsHelper.util;

import com.topografix.model.Track;
import com.topografix.model.Waypoint;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

public final class DurationInRestCalculator {

    private DurationInRestCalculator() {
    }

    /**
     * Calculates recorded time at rest from timed waypoint pairs within each track segment.
     * The result is truncated to whole seconds after summing all intervals.
     *
     * @param track the track to analyze
     * @return the duration at rest, or {@code null} if there are no usable timed pairs
     */
    public static Long fromTrack(final Track track) {
        return TrackUtil.populatedSegments(track)
                .map(segment -> durationAtRest(segment.getTrkpt()))
                .filter(Objects::nonNull)
                .reduce(Duration::plus)
                .map(Duration::toSeconds)
                .orElse(null);
    }

    private static Duration durationAtRest(final List<Waypoint> waypoints) {
        Duration total = null;
        for (int index = 1; index < waypoints.size(); index++) {
            final TimedDistance interval = TimedDistance.between(waypoints.get(index - 1), waypoints.get(index));
            if (interval != null) {
                if (total == null) {
                    total = Duration.ZERO;
                }
                if (!SpeedAvgCalculator.isInMotion(interval)) {
                    total = total.plus(interval.duration());
                }
            }
        }
        return total;
    }
}
