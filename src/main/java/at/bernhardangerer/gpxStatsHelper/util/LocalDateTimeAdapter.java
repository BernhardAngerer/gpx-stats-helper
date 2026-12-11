package at.bernhardangerer.gpxStatsHelper.util;

import jakarta.xml.bind.annotation.adapters.XmlAdapter;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Maps GPX timestamps to UTC-based local date-times without losing fractional seconds.
 */
public final class LocalDateTimeAdapter extends XmlAdapter<String, LocalDateTime> {

    @Override
    public LocalDateTime unmarshal(final String v) {
        if (v == null) {
            return null;
        }

        return OffsetDateTime.parse(v, DateTimeFormatter.ISO_OFFSET_DATE_TIME)
                .withOffsetSameInstant(ZoneOffset.UTC)
                .toLocalDateTime();
    }

    @Override
    public String marshal(final LocalDateTime v) {
        return v == null ? null : DateTimeFormatter.ISO_INSTANT.format(v.toInstant(ZoneOffset.UTC));
    }
}
