package Automation_Management;

import java.time.LocalTime;

/** Simple daily schedule: hour/minute only, checked with LocalTime. */
public final class Schedule {
    private final int hour;
    private final int minute;

    public Schedule(int hour, int minute) {
        if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
            throw new IllegalArgumentException("invalid daily time");
        }
        this.hour = hour;
        this.minute = minute;
    }

    public boolean isDue(LocalTime now) {
        return now != null && now.getHour() == hour && now.getMinute() == minute;
    }

    public int getHour() {
        return hour;
    }

    public int getMinute() {
        return minute;
    }

    public String getDescription() {
        return String.format("Every day at %02d:%02d", hour, minute);
    }

    @Override
    public String toString() {
        return "Schedule: " + getDescription();
    }
}
