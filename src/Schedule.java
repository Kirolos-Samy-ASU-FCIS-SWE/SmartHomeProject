import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;

public class Schedule {
    private String cronExpression;
    private String timezone;

    public Schedule(String cronExpression, String timezone) {
        this.cronExpression = cronExpression;
        this.timezone = timezone;
    }

    public boolean isDue(long currentTime) {
        ZonedDateTime time = Instant.ofEpochMilli(currentTime).atZone(ZoneId.of(timezone));
        String[] parts = cronExpression.split(" ");
        int minute = Integer.parseInt(parts[0]);
        int hour = Integer.parseInt(parts[1]);
        return time.getHour() == hour && time.getMinute() == minute;
    }

    public String getDescription() {
        String[] parts = cronExpression.split(" ");
        int minute = Integer.parseInt(parts[0]);
        int hour = Integer.parseInt(parts[1]);
        return String.format("Every day at %02d:%02d (%s)", hour, minute, timezone);
    }
}
