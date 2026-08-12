package com.nova.backend.task.parser;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * NaturalDateParser — Parses natural language date/time expressions into LocalDateTime.
 *
 * Examples supported:
 * - "2026-08-11T19:00:00" / "2026-08-11 19:00"
 * - "today at 7 PM" / "7 PM" / "7:30 PM" / "8:00 PM"
 * - "tomorrow morning" / "tomorrow at 9 AM" / "tomorrow 10:00"
 * - "in 30 minutes" / "in 2 hours" / "in 1 hour"
 * - "Friday at 10 AM" / "Monday 8 PM"
 * - "every day at 8 PM"
 */
public class NaturalDateParser {

    private static final Logger logger = LoggerFactory.getLogger(NaturalDateParser.class);

    private static final ZoneId DEFAULT_ZONE = ZoneId.of("Asia/Kolkata");

    private static final List<DateTimeFormatter> ISO_FORMATTERS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE_TIME,
            DateTimeFormatter.ISO_DATE_TIME,
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")
    );

    // Regex patterns for relative offsets ("in 30 minutes", "in 2 hours")
    private static final Pattern IN_MINUTES_PATTERN = Pattern.compile("(?i)in\\s+(\\d+)\\s+min(?:ute)?s?");
    private static final Pattern IN_HOURS_PATTERN = Pattern.compile("(?i)in\\s+(\\d+)\\s+hour?s?");

    // Regex for time of day ("7 PM", "7:30 PM", "19:00", "8 AM")
    private static final Pattern TIME_PATTERN = Pattern.compile("(?i)(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?");

    // Day of week matching ("Friday at 10 AM", "on Monday at 5 PM")
    private static final Pattern DAY_OF_WEEK_PATTERN = Pattern.compile("(?i)(monday|tuesday|wednesday|thursday|friday|saturday|sunday)");

    public static LocalDateTime parse(String input) {
        return parse(input, DEFAULT_ZONE);
    }

    public static LocalDateTime parse(String input, ZoneId zoneId) {
        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException("Scheduled date/time input cannot be empty");
        }

        String raw = input.trim();

        // 1. Attempt parsing ISO formats directly
        for (DateTimeFormatter formatter : ISO_FORMATTERS) {
            try {
                return LocalDateTime.parse(raw, formatter);
            } catch (DateTimeParseException ignored) {}
        }

        // 2. Relative time: "in X minutes" / "in X hours"
        LocalDateTime now = LocalDateTime.now(zoneId);

        Matcher minMatcher = IN_MINUTES_PATTERN.matcher(raw);
        if (minMatcher.find()) {
            int mins = Integer.parseInt(minMatcher.group(1));
            return now.plusMinutes(mins).withNano(0);
        }

        Matcher hrMatcher = IN_HOURS_PATTERN.matcher(raw);
        if (hrMatcher.find()) {
            int hrs = Integer.parseInt(hrMatcher.group(1));
            return now.plusHours(hrs).withNano(0);
        }

        // Lowercase for keyword matching
        String lower = raw.toLowerCase();

        // Determine base date
        LocalDate targetDate = now.toLocalDate();
        if (lower.contains("tomorrow")) {
            targetDate = targetDate.plusDays(1);
        } else {
            // Check day of week (e.g., "Friday", "Monday")
            Matcher dayMatcher = DAY_OF_WEEK_PATTERN.matcher(lower);
            if (dayMatcher.find()) {
                String dayName = dayMatcher.group(1).toUpperCase();
                DayOfWeek targetDay = DayOfWeek.valueOf(dayName);
                targetDate = targetDate.with(TemporalAdjusters.nextOrSame(targetDay));
                // If same day but time has already passed, push to next week
                if (targetDate.equals(now.toLocalDate()) && isTimeInPastToday(lower, now.toLocalTime())) {
                    targetDate = targetDate.plusWeeks(1);
                }
            }
        }

        // Determine time of day
        LocalTime targetTime = extractTime(lower, now.toLocalTime());

        LocalDateTime result = LocalDateTime.of(targetDate, targetTime).withNano(0);

        // If scheduled for today and the time has already passed, adjust to tomorrow or next week
        if (!lower.contains("today") && !lower.contains("tomorrow") && result.isBefore(now)) {
            result = result.plusDays(1);
        }

        logger.debug("Parsed natural date input '{}' -> '{}'", input, result);
        return result;
    }

    private static LocalTime extractTime(String text, LocalTime defaultNowTime) {
        if (text.contains("morning")) {
            return LocalTime.of(9, 0);
        }
        if (text.contains("noon")) {
            return LocalTime.of(12, 0);
        }
        if (text.contains("afternoon")) {
            return LocalTime.of(14, 0);
        }
        if (text.contains("evening")) {
            return LocalTime.of(18, 0);
        }
        if (text.contains("night")) {
            return LocalTime.of(21, 0);
        }

        Matcher timeMatcher = TIME_PATTERN.matcher(text);
        while (timeMatcher.find()) {
            String hourStr = timeMatcher.group(1);
            String minStr = timeMatcher.group(2);
            String ampm = timeMatcher.group(3);

            int hour = Integer.parseInt(hourStr);
            int min = (minStr != null) ? Integer.parseInt(minStr) : 0;

            if (ampm != null) {
                ampm = ampm.toLowerCase();
                if ("pm".equals(ampm) && hour < 12) {
                    hour += 12;
                } else if ("am".equals(ampm) && hour == 12) {
                    hour = 0;
                }
            } else if (hour <= 12 && (text.contains("pm") || text.contains("evening") || text.contains("night"))) {
                if (hour < 12) hour += 12;
            }

            if (hour >= 0 && hour <= 23 && min >= 0 && min <= 59) {
                return LocalTime.of(hour, min);
            }
        }

        // Fallback default: 1 hour from now or 9:00 AM
        return defaultNowTime.plusHours(1).withMinute(0).withSecond(0);
    }

    private static boolean isTimeInPastToday(String text, LocalTime nowTime) {
        LocalTime parsed = extractTime(text, nowTime);
        return parsed.isBefore(nowTime);
    }
}
