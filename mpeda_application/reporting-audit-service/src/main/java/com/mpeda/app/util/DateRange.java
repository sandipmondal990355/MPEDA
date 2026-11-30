package com.mpeda.app.util;

import com.mpeda.app.exception.BadRequestException;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/** UTC calendar-day range; {@code toExclusive} is the start of the day after dateTo, so dateTo is inclusive. */
public record DateRange(LocalDate dateFrom, LocalDate dateTo, OffsetDateTime from, OffsetDateTime toExclusive) {

    public static DateRange required(LocalDate dateFrom, LocalDate dateTo) {
        if (dateFrom == null || dateTo == null) {
            throw new BadRequestException("dateFrom and dateTo are required (format yyyy-MM-dd)");
        }
        return of(dateFrom, dateTo);
    }

    public static DateRange of(LocalDate dateFrom, LocalDate dateTo) {
        if (dateFrom.isAfter(dateTo)) {
            throw new BadRequestException("dateFrom must not be after dateTo");
        }
        return new DateRange(dateFrom, dateTo,
                dateFrom.atStartOfDay(ZoneOffset.UTC).toOffsetDateTime(),
                dateTo.plusDays(1).atStartOfDay(ZoneOffset.UTC).toOffsetDateTime());
    }

    /** Both optional: missing dateTo = today (UTC); missing dateFrom = 29 days before dateTo. */
    public static DateRange optionalWithDefaults(LocalDate dateFrom, LocalDate dateTo) {
        LocalDate to = dateTo != null ? dateTo : LocalDate.now(ZoneOffset.UTC);
        LocalDate from = dateFrom != null ? dateFrom : to.minusDays(29);
        return of(from, to);
    }

    /** Optional bounds for searches: null on either side means "open". */
    public static OffsetDateTime startOf(LocalDate d) {
        return d == null ? null : d.atStartOfDay(ZoneOffset.UTC).toOffsetDateTime();
    }

    public static OffsetDateTime endExclusiveOf(LocalDate d) {
        return d == null ? null : d.plusDays(1).atStartOfDay(ZoneOffset.UTC).toOffsetDateTime();
    }
}
