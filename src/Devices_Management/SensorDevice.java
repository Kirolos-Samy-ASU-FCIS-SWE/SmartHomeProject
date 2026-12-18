package Devices_Management;

import Event_Management.AutomationEvent;
import Event_Management.Observer;
import Event_Management.Subject;

import java.util.ArrayList;
import java.util.List;

/**
 * Sensor device is an event source in the Observer pattern.
 * Every new reading is published to registered observers.
 */
public class SensorDevice extends SmartDevice implements Subject {
    private static final long serialVersionUID = 1L;

    public static final String SENSOR_READING_EVENT = "SENSOR_READING";

    private final ArrayList<Observer> observers = new ArrayList<>();
    private SensorType type;
    private Double currentReading; // nullable = no reading yet

    public SensorDevice(String deviceName, boolean isOnline, double powerInWatts, SensorType type) {
        super(deviceName, isOnline, powerInWatts);
        setType(type);
        this.currentReading = null;
    }

    // Constructor used by the factory side of the project.
    public SensorDevice(String deviceName, double powerInWatts, SensorType type) {
        this(deviceName, true, powerInWatts, type);
    }

    public void updateReading(double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("reading must be finite");
        }
        this.currentReading = value;

        // Publish after state is updated so observers see the new value.
        notifyObservers(new AutomationEvent(
                SENSOR_READING_EVENT,
                getId(),
                getName(),
                value
        ));
    }

    @Override
    public boolean addObserver(Observer observer) {
        if (observer == null || observers.contains(observer)) {
            return false;
        }
        return observers.add(observer);
    }

    @Override
    public boolean removeObserver(Observer observer) {
        return observer != null && observers.remove(observer);
    }

    @Override
    public void notifyObservers(AutomationEvent event) {
        if (event == null) {
            return;
        }
        for (Observer observer : new ArrayList<>(observers)) {
            observer.onUpdate(event);
        }
    }

    public SensorType getType() {
        return type;
    }

    public final void setType(SensorType type) {
        if (type == null) {
            throw new IllegalArgumentException("Sensor type is required");
        }
        this.type = type;
    }

    @Override
    public void applySettings(DeviceSettings settings) {
        // Sensors keep monitoring in every policy, including Away.
    }

    @Override
    public double estimateKwh(DeviceSettings settings, double hours) {
        if (!Double.isFinite(hours) || hours < 0) {
            throw new IllegalArgumentException("hours cannot be negative");
        }
        return isStatus() ? calculateEnergyKwh(hours) : 0.0;
    }

    // Unit is derived from the type, so it can never go out of sync.
    public String getUnit() {
        return type.getUnit();
    }

    public Double getCurrentReading() {
        return currentReading;
    }

    @Override
    public String toString() {
        String readingText = (currentReading == null) ? "N/A" : (currentReading + " " + getUnit());
        return super.toString() + ", Type: " + type + ", Reading: " + readingText;
    }
}