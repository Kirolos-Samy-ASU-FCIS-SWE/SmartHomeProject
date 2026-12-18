package Alert_Management;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Immutable monitoring alert produced by a rule or a device fault. */
public final class Alert implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String alertId;
    private final long timestampEpochMillis;
    private final AlertSeverity severity;
    private final String sourceId;
    private final String sourceName;
    private final String eventType;
    private final Double value; // null when the alert has no numeric reading
    private final String message;

    public Alert(AlertSeverity severity, String sourceId, String sourceName, String eventType, String message) {
        this(severity, sourceId, sourceName, eventType, null, message);
    }

    public Alert(AlertSeverity severity, String sourceId, String sourceName,
                 String eventType, Double value, String message) {
        if (severity == null) {
            throw new IllegalArgumentException("severity is required");
        }
        if (sourceId == null || sourceId.isBlank()) {
            throw new IllegalArgumentException("sourceId is required");
        }
        if (sourceName == null || sourceName.isBlank()) {
            throw new IllegalArgumentException("sourceName is required");
        }
        if (eventType == null || eventType.isBlank()) {
            throw new IllegalArgumentException("eventType is required");
        }
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("message is required");
        }
        if (value != null && !Double.isFinite(value)) {
            throw new IllegalArgumentException("value must be finite when present");
        }

        this.alertId = UUID.randomUUID().toString();
        this.timestampEpochMillis = Instant.now().toEpochMilli();
        this.severity = severity;
        this.sourceId = sourceId;
        this.sourceName = sourceName;
        this.eventType = eventType;
        this.value = value;
        this.message = message;
    }

    public String getAlertId() {
        return alertId;
    }

    public long getTimestampEpochMillis() {
        return timestampEpochMillis;
    }

    public AlertSeverity getSeverity() {
        return severity;
    }

    public String getSourceId() {
        return sourceId;
    }

    public String getSourceName() {
        return sourceName;
    }

    public String getEventType() {
        return eventType;
    }

    public Double getValue() {
        return value;
    }

    public String getMessage() {
        return message;
    }

    public String describe() {
        String reading = (value == null) ? "" : (" | value=" + String.format("%.4f", value));
        return severity + " | " + sourceName + " | " + eventType + reading + " | " + message;
    }
}