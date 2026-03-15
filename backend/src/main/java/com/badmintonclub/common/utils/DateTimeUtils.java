package com.badmintonclub.common.utils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;

public final class DateTimeUtils {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private DateTimeUtils() {
    }

    public static DayRange getDayRange(LocalDate date) {
        OffsetDateTime startOfDay = date.atStartOfDay(VN_ZONE).toOffsetDateTime();
        OffsetDateTime endOfDay = date.plusDays(1)
                .atStartOfDay(VN_ZONE)
                .minusNanos(1)
                .toOffsetDateTime();

        return new DayRange(startOfDay, endOfDay);
    }

    public static DayRange getDayRange(LocalDateTime dateTime) {
        return getDayRange(dateTime.toLocalDate());
    }

    public static DayRange getDayRange(OffsetDateTime dateTime) {
        return getDayRange(dateTime.atZoneSameInstant(VN_ZONE).toLocalDate());
    }

    public static DayRange getTodayRange() {
        return getDayRange(LocalDate.now(VN_ZONE));
    }

    public record DayRange(
            OffsetDateTime startOfDay,
            OffsetDateTime endOfDay
    ) {
    }
}