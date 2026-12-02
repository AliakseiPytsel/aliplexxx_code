package com.example.spacenews.util;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/** Превращает дату из API ("2026-12-01T10:15:00Z") в понятный вид ("1 декабря 2026, 13:15"). */
public final class DateFormatter {

    private static final Locale RUSSIAN = Locale.forLanguageTag("ru-RU");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", RUSSIAN);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm", RUSSIAN);

    private DateFormatter() {
    }

    /** Только дата, в часовом поясе телефона. */
    public static String formatDate(String isoDate) {
        return format(isoDate, DATE, ZoneId.systemDefault());
    }

    /** Дата и время, в часовом поясе телефона. */
    public static String formatDateTime(String isoDate) {
        return format(isoDate, DATE_TIME, ZoneId.systemDefault());
    }

    /** Дата и время в заданном часовом поясе (нужно для тестов, чтобы результат не зависел от компьютера). */
    public static String formatDateTime(String isoDate, ZoneId zone) {
        return format(isoDate, DATE_TIME, zone);
    }

    private static String format(String isoDate, DateTimeFormatter formatter, ZoneId zone) {
        if (isoDate == null || isoDate.isEmpty()) {
            return "";
        }
        try {
            // ISO-8601: "2026-12-01T10:15:00Z" или "2026-12-01T10:15:00.123456+00:00"
            OffsetDateTime dateTime = OffsetDateTime.parse(isoDate);
            return dateTime.atZoneSameInstant(zone).format(formatter);
        } catch (DateTimeParseException e) {
            return isoDate; // неизвестный формат — показываем как есть
        }
    }
}
