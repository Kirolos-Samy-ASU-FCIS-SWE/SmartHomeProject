package Devices_Management;

import Event_Management.Observer;
import Event_Management.Subject;
import java.util.ArrayList;
import java.util.List;

/** Observer Subject: publishes each numeric reading to registered observers. */
public class SensorDevice extends SmartDevice implements Subject {
    private final List<Observer> observers = new ArrayList<>();
    private final SensorType type;
    private Double currentReading;

    public SensorDevice(String name, boolean online, double watts, SensorType type, Vendor vendor) {
        super(name, online, watts, vendor);
        if (type == null) { throw new IllegalArgumentException("type is required"); }
        this.type = type;
    }

    public SensorDevice(String name, double watts, SensorType type, Vendor vendor) {
        this(name, true, watts, type, vendor);
    }

    public void updateReading(double reading) {
        currentReading = reading;
        for (Observer observer : new ArrayList<>(observers)) { observer.onUpdate(reading); }
    }

    @Override
    public boolean addObserver(Observer observer) {
        return observer != null && !observers.contains(observer) && observers.add(observer);
    }

    @Override
    public boolean removeObserver(Observer observer) { return observer != null && observers.remove(observer); }
    @Override
    public void notifyObservers(double reading) { updateReading(reading); }
    public SensorType getType() { return type; }
    public String getUnit() { return type.getUnit(); }
    public Double getCurrentReading() { return currentReading; }

    @Override
    public void applySettings(DeviceSettings settings) { /* Sensors keep monitoring under every policy. */ }

    @Override
    public double estimateKwh(DeviceSettings settings, double hours) {
        if (hours < 0) { throw new IllegalArgumentException("hours cannot be negative"); }
        return isStatus() ? calculateEnergyKwh(hours) : 0.0;
    }

    @Override
    public String toString() {
        String reading = currentReading == null ? "N/A" : currentReading + " " + getUnit();
        return super.toString() + ", Type: " + type + ", Reading: " + reading;
    }
}
