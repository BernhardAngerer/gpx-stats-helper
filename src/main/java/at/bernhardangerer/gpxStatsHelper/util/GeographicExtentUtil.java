package at.bernhardangerer.gpxStatsHelper.util;

import at.bernhardangerer.gpxStatsHelper.model.BoundingBox;
import com.topografix.model.Track;
import com.topografix.model.Waypoint;

import java.math.BigDecimal;
import java.util.Iterator;

public final class GeographicExtentUtil {

    private GeographicExtentUtil() {
    }

    /**
     * Calculates the geographic bounding box (minimum and maximum latitude and longitude)
     * that encloses all waypoints in the provided GPX {@link Track}.
     * <p>
     * The bounding box is useful for auto-zooming maps, validating coordinate ranges, or slicing datasets.
     *
     * @param track the GPX {@link Track} to analyze
     * @return a {@link BoundingBox} representing minLat, minLon, maxLat, maxLon;
     *         or {@code null} if the track has no waypoints with coordinates
     */
    public static BoundingBox findBounding(final Track track) {
        final Iterator<Waypoint> points = TrackUtil.waypoints(track)
                .filter(waypoint -> waypoint.getLat() != null && waypoint.getLon() != null)
                .iterator();
        if (!points.hasNext()) {
            return null;
        }

        final Waypoint first = points.next();
        BigDecimal minLat = first.getLat();
        BigDecimal minLon = first.getLon();
        BigDecimal maxLat = minLat;
        BigDecimal maxLon = minLon;
        while (points.hasNext()) {
            final Waypoint waypoint = points.next();
            minLat = minLat.min(waypoint.getLat());
            minLon = minLon.min(waypoint.getLon());
            maxLat = maxLat.max(waypoint.getLat());
            maxLon = maxLon.max(waypoint.getLon());
        }
        return new BoundingBox(minLat, minLon, maxLat, maxLon);
    }

}
