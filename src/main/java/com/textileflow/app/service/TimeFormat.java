package com.textileflow.app.service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class TimeFormat {

    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
    private static final DateTimeFormatter TIME_ONLY = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);

    private TimeFormat() {}

    public static String relativeTime(LocalDateTime dt) {
        if (dt == null) return "";
        Duration d = Duration.between(dt, LocalDateTime.now());
        long mins = Math.max(0, d.toMinutes());
        if (mins < 1) return "Just now";
        if (mins < 60) return mins + " min ago";
        long hours = d.toHours();
        if (hours < 24) return hours == 1 ? "1 hour ago" : hours + " hours ago";
        long days = d.toDays();
        if (days == 1) return "Yesterday";
        return days + " days ago";
    }

    public static String shortRelative(LocalDateTime dt) {
        if (dt == null) return "";
        Duration d = Duration.between(dt, LocalDateTime.now());
        long mins = Math.max(0, d.toMinutes());
        if (mins < 1) return "now";
        if (mins < 60) return mins + "m";
        long hours = d.toHours();
        if (hours < 24) return hours + "h";
        return d.toDays() + "d";
    }

    public static String shortDate(LocalDate date) {
        return date == null ? "" : date.format(SHORT_DATE);
    }

    public static String timeOnly(LocalDateTime dt) {
        return dt == null ? "" : dt.format(TIME_ONLY);
    }
}
