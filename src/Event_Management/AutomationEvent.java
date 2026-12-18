package Event_Management;

import java.io.Serializable;
import java.time.Instant;

/**
 * Immutable event passed from a Subject to its Observers.
 * It lives in a neutral package so devices and automation can both depend on it
 * without depending on each other.
 */
public final class AutomationEvent implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String eventType;
    private final String sourceId;
    private final String sourceName;
    private final Double value; // null when the event has no numeric reading
    private final long timestampEpochMillis;

    public AutomationEvent(String eventType, String sourceId, String sourceName, double value) {
        this(eventType, sourceId, sourceName, Double.valueOf(requireFinite(value, "value")));
    }

    public AutomationEvent(String eventType, String sourceId, String sourceName) {
        this(eventType, sourceId, sourceName, null);
    }

    private AutomationEvent(String eventType, String sourceId, String sourceName, Double value) {
        if (eventType == null || eventType.isBlank()) {
            throw new IllegalArgumentException("eventType is required");
        }
        if (sourceId == null || sourceId.isBlank()) {
            throw new IllegalArgumentException("sourceId is required");
        }
        if (sourceName == null || sourceName.isBlank()) {
            throw new IllegalArgumentException("sourceName is required");
        }

        this.eventType = eventType;
        this.sourceId = sourceId;
        this.sourceName = sourceName;
        this.value = value;
        this.timestampEpochMillis = Instant.now().toEpochMilli();
    }

    private static double requireFinite(double value, String name) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be finite");
        }
        return value;
    }

    public String getEventType() {
        return eventType;
    }

    public String getSourceId() {
        return sourceId;
    }

    public String getSourceName() {
        return sourceName;
    }

    public Double getValue() {
        return value;
    }

    public boolean hasNumericValue() {
        return value != null;
    }

    public long getTimestampEpochMillis() {
        return timestampEpochMillis;
    }

    public String describe() {
        String reading = (value == null) ? "no reading" : (String.format("%.4f", value) + " reading");
        return eventType + " from " + sourceName + " (" + reading + ")";
    }
}