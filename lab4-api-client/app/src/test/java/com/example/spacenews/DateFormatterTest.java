package com.example.spacenews;

import static org.junit.Assert.assertEquals;

import com.example.spacenews.util.DateFormatter;

import org.junit.Test;

import java.time.ZoneId;
import java.time.ZoneOffset;

public class DateFormatterTest {

    @Test
    public void formatsIsoDateInRussian() {
        assertEquals("1 мая 2024, 12:34",
                DateFormatter.formatDateTime("2024-05-01T12:34:56Z", ZoneOffset.UTC));
    }

    @Test
    public void convertsToGivenTimeZone() {
        assertEquals("31 декабря 2026, 02:00",
                DateFormatter.formatDateTime("2026-12-30T23:00:00Z", ZoneId.of("Europe/Minsk")));
    }

    @Test
    public void acceptsFractionalSecondsAndOffset() {
        assertEquals("2 декабря 2026, 10:15",
                DateFormatter.formatDateTime("2026-12-02T10:15:30.123456+00:00", ZoneOffset.UTC));
    }

    @Test
    public void returnsInputWhenFormatIsUnknown() {
        assertEquals("вчера", DateFormatter.formatDateTime("вчера", ZoneOffset.UTC));
        assertEquals("", DateFormatter.formatDateTime(null, ZoneOffset.UTC));
    }
}
