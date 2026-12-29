package com.ashkan.ticketing.sla.calendar;

import org.springframework.stereotype.Component;
import java.time.*;
import java.util.Objects;

/** Adds business minutes in the configured local time zone, skipping non-working time. */
@Component
public class BusinessTimeCalculator {
    private final BusinessCalendarProperties config;
    private final SlaHolidayRepository holidays;
    public BusinessTimeCalculator(BusinessCalendarProperties config, SlaHolidayRepository holidays){ this.config=config; this.holidays=holidays; }

    public Instant addBusinessMinutes(Instant start, long minutes) {
        if (minutes < 0) throw new IllegalArgumentException("Business minutes cannot be negative.");
        ZonedDateTime cursor = start.atZone(config.zoneId());
        long remaining = minutes;
        int guard = 0;
        while (remaining > 0) {
            if (++guard > 3660) throw new IllegalStateException("Business calendar search exceeded ten years.");
            LocalDate date = cursor.toLocalDate();
            if (!isWorkingDay(date)) {
                cursor = date.plusDays(1).atTime(config.getStart()).atZone(config.zoneId());
                continue;
            }
            ZonedDateTime opening = date.atTime(config.getStart()).atZone(config.zoneId());
            ZonedDateTime closing = date.atTime(config.getEnd()).atZone(config.zoneId());
            if (cursor.isBefore(opening)) cursor = opening;
            if (!cursor.isBefore(closing)) {
                cursor = date.plusDays(1).atTime(config.getStart()).atZone(config.zoneId());
                continue;
            }
            long available = Duration.between(cursor, closing).toMinutes();
            long consumed = Math.min(remaining, available);
            cursor = cursor.plusMinutes(consumed);
            remaining -= consumed;
            if (remaining > 0 && !cursor.isBefore(closing))
                cursor = date.plusDays(1).atTime(config.getStart()).atZone(config.zoneId());
        }
        return cursor.toInstant();
    }

    public long businessMinutesBetween(Instant from, Instant to) {
        if (to.isBefore(from)) return -businessMinutesBetween(to, from);
        ZonedDateTime cursor = from.atZone(config.zoneId());
        ZonedDateTime finish = to.atZone(config.zoneId());
        long total = 0;
        int guard = 0;
        while (cursor.toLocalDate().isBefore(finish.toLocalDate()) || cursor.toLocalDate().equals(finish.toLocalDate())) {
            if (++guard > 3660) throw new IllegalArgumentException("Date range exceeds ten years.");
            LocalDate date = cursor.toLocalDate();
            if (isWorkingDay(date)) {
                ZonedDateTime opening = date.atTime(config.getStart()).atZone(config.zoneId());
                ZonedDateTime closing = date.atTime(config.getEnd()).atZone(config.zoneId());
                ZonedDateTime fromBound = cursor.isAfter(opening) ? cursor : opening;
                ZonedDateTime toBound = finish.isBefore(closing) ? finish : closing;
                if (toBound.isAfter(fromBound)) total += Duration.between(fromBound, toBound).toMinutes();
            }
            if (!date.isBefore(finish.toLocalDate())) break;
            cursor = date.plusDays(1).atStartOfDay(config.zoneId());
        }
        return total;
    }

    public boolean isWorkingDay(LocalDate date) {
        return config.getWorkingDays().contains(date.getDayOfWeek()) && !config.getHolidays().contains(date) && !holidays.existsByDate(date);
    }

    public BusinessCalendarProperties config(){ return config; }
}
