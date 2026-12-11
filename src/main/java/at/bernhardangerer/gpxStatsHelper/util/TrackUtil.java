package at.bernhardangerer.gpxStatsHelper.util;

import com.topografix.model.Track;
import com.topografix.model.TrackSegment;
import com.topografix.model.Waypoint;

import java.util.Objects;
import java.util.stream.Stream;

public final class TrackUtil {

    private TrackUtil() {
    }

    static Stream<TrackSegment> populatedSegments(final Track track) {
        return track == null ? Stream.empty() : track.getTrkseg().stream()
                .filter(Objects::nonNull)
                .filter(segment -> !segment.getTrkpt().isEmpty());
    }

    static Stream<Waypoint> waypoints(final Track track) {
        return populatedSegments(track)
                .flatMap(segment -> segment.getTrkpt().stream())
                .filter(Objects::nonNull);
    }

    /**
     * Counts the total number of {@link Waypoint} entries across all {@link TrackSegment}s in the given GPX {@link Track}.
     * <p>
     * This is a useful utility for analytics, validation, or preview summaries.
     *
     * @param track the {@link Track} object to analyze
     * @return total count of {@link Waypoint}s, or {@code 0} if track is {@code null}, has no segments, or empty points
     */
    public static long countWaypoints(final Track track) {
        return waypoints(track).count();
    }

    /**
     * Checks whether all waypoints in the given track have a non-null timestamp.
     *
     * <p>This method traverses all track segments and their corresponding waypoints,
     * verifying that each waypoint has a timestamp set (i.e., {@code waypoint.getTime() != null}).
     *
     * @param track the {@link Track} object containing the track segments and waypoints to be checked
     * @return {@code true} if all waypoints have a non-null time; {@code false} if the track,
     *         segments, or any waypoint is missing or lacks a timestamp
     */
    public static boolean allWaypointsWithTime(final Track track) {
        return waypoints(track).findAny().isPresent() && waypoints(track).allMatch(waypoint -> waypoint.getTime() != null);
    }

    /**
     * Checks whether all waypoints in the given track have a non-null elevation.
     *
     * <p>This method traverses all track segments and their corresponding waypoints,
     * verifying that each waypoint has an elevation set (i.e., {@code waypoint.getEle() != null}).
     *
     * @param track the {@link Track} object containing the track segments and waypoints to be checked
     * @return {@code true} if all waypoints have a non-null elevation; {@code false} if the track,
     *         segments, or any waypoint is missing or lacks elevation data
     */
    public static boolean allWaypointsWithElevation(final Track track) {
        return waypoints(track).findAny().isPresent() && waypoints(track).allMatch(waypoint -> waypoint.getEle() != null);
    }

}
