package Automation_Management;

import java.io.Serializable;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Validated schedule with three modes:
 * - DAILY: "minute hour * * *"
 * - INTERVAL: "star-slash N * * * *" (every N minutes from the Unix epoch)
 * - ONCE: a single Instant
 */
public final class Schedule implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Kind { DAILY, INTERVAL, ONCE }

    private final String cronExpression;
    private final String timezone;
    private final ZoneId zone;
    private final Kind kind;
    private final int minute;
    private final int hour;
    private final long intervalMillis;
    private final long onceEpochMillis;

    public Schedule(String cronExpression, String timezone) {
        if (cronExpression == null || cronExpression.isBlank()) {
            throw new IllegalArgumentException("cronExpression is required");
        }
        if (timezone == null || timezone.isBlank()) {
            throw new IllegalArgumentException("timezone is required");
        }
        this.zone = parseZone(timezone);
        this.timezone = timezone;
        this.cronExpression = cronExpression.trim();

        String[] parts = this.cronExpression.split("\\s+");
        if (parts.length != 5) {
            throw new IllegalArgumentException("cronExpression must have 5 fields");
        }
        for (int i = 2; i < parts.length; i++) {
            if (!"*".equals(parts[i])) {
                throw new IllegalArgumentException("Only daily/interval schedules are supported");
            }
        }

        if (parts[0].startsWith("*/")) {
            long minutes = parsePositiveLong(parts[0].substring(2), "interval minutes");
            if (minutes > 1440) {
                throw new IllegalArgumentException("interval minutes cannot exceed 1440");
            }
            if (!"*".equals(parts[1])) {
                throw new IllegalArgumentException("interval schedules require '*' in the hour field");
            }
            this.kind = Kind.INTERVAL;
            this.intervalMillis = minutes * 60_000L;
            this.minute = 0;
            this.hour = 0;
            this.onceEpochMillis = 0L;
            return;
        }

        this.minute = parseMinute(parts[0]);
        this.hour = parseHour(parts[1]);
        this.kind = Kind.DAILY;
        this.intervalMillis = 0L;
        this.onceEpochMillis = 0L;
    }

    private Schedule(Kind kind, String expression, ZoneId zone, int minute, int hour,
                     long intervalMillis, long onceEpochMillis) {
        this.kind = kind;
        this.cronExpression = expression;
        this.zone = zone;
        this.timezone = zone.getId();
        this.minute = minute;
        this.hour = hour;
        this.intervalMillis = intervalMillis;
        this.onceEpochMillis = onceEpochMillis;
    }

    public static Schedule daily(int hour, int minute, ZoneId zone) {
        if (zone == null) {
            throw new IllegalArgumentException("zone is required");
        }
        Schedule parsed = new Schedule(String.format(Locale.ROOT, "%d %d * * *", minute, hour), zone.getId());
        return parsed;
    }

    public static Schedule every(int minutes, ZoneId zone) {
        if (zone == null) {
            throw new IllegalArgumentException("zone is required");
        }
        long interval = parsePositiveLong(String.valueOf(minutes), "interval minutes");
        if (interval > 1440) {
            throw new IllegalArgumentException("interval minutes cannot exceed 1440");
        }
        return new Schedule(Kind.INTERVAL, "*/" + interval + " * * * *", zone,
                0, 0, interval * 60_000L, 0L);
    }

    public static Schedule once(Instant instant, ZoneId zone) {
        if (instant == null || zone == null) {
            throw new IllegalArgumentException("instant and zone are required");
        }
        String expression = "ONCE " + DateTimeFormatter.ISO_INSTANT.format(instant);
        return new Schedule(Kind.ONCE, expression, zone, 0, 0, 0L, instant.toEpochMilli());
    }

    public boolean isDue(long currentTime) {
        if (currentTime < 0) {
            throw new IllegalArgumentException("currentTime cannot be negative");
        }
        if (kind == Kind.INTERVAL) {
            return currentTime % intervalMillis == 0;
        }
        if (kind == Kind.ONCE) {
            return currentTime == onceEpochMillis;
        }
        ZonedDateTime time = Instant.ofEpochMilli(currentTime).atZone(zone);
        return time.getHour() == hour && time.getMinute() == minute;
    }

    /** Stable key used by the engine to prevent duplicate firing in the same slot. */
    public String getDueKey(long currentTime) {
        if (kind == Kind.INTERVAL) {
            return kind + ":" + (currentTime / intervalMillis);
        }
        if (kind == Kind.ONCE) {
            return kind + ":" + onceEpochMillis;
        }
        ZonedDateTime time = Instant.ofEpochMilli(currentTime).atZone(zone);
        return kind + ":" + time.toLocalDate() + ":" + hour + ":" + minute;
    }

    public String getDescription() {
        if (kind == Kind.INTERVAL) {
            return "Every " + (intervalMillis / 60_000L) + " minutes (" + timezone + ")";
        }
        if (kind == Kind.ONCE) {
            return "Once at " + DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(onceEpochMillis))
                    + " (" + timezone + ")";
        }
        return String.format("Every day at %02d:%02d (%s)", hour, minute, timezone);
    }

    public String getCronExpression() {
        return cronExpression;
    }

    public String getTimezone() {
        return timezone;
    }

    public Kind getKind() {
        return kind;
    }

    @Override
    public String toString() {
        return "Schedule: " + getDescription() + " [" + cronExpression + "]";
    }

    private static ZoneId parseZone(String timezone) {
        try {
            return ZoneId.of(timezone);
        } catch (DateTimeException e) {
            throw new IllegalArgumentException("Invalid timezone: " + timezone, e);
        }
    }

    private static int parseMinute(String text) {
        int minute = Integer.parseInt(text);
        if (minute < 0 || minute > 59) {
            throw new IllegalArgumentException("minute must be between 0 and 59");
        }
        return minute;
    }

    private static int parseHour(String text) {
        int hour = Integer.parseInt(text);
        if (hour < 0 || hour > 23) {
            throw new IllegalArgumentException("hour must be between 0 and 23");
        }
        return hour;
    }

    private static long parsePositiveLong(String text, String name) {
        try {
            long value = Long.parseLong(text);
            if (value <= 0) {
                throw new IllegalArgumentException(name + " must be > 0");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(name + " must be a number", e);
        }
    }
}