package Devices_Management;

public class SensorDevice extends SmartDevice {
    private SensorType type;
    private String unit;
    private Double currentReading; // nullable = no reading yet

    public SensorDevice(String deviceName, boolean isOnline, double powerInWatts, SensorType type) {
        super(deviceName, isOnline, powerInWatts);
        setType(type);
        this.currentReading = null;
    }

    // Constructor used by the GitHub side of the project.
    public SensorDevice(String deviceName, double powerInWatts, SensorType type) {
        this(deviceName, true, powerInWatts, type);
    }

    public void updateReading(double value) {
        this.currentReading = value;
    }

    public SensorType getType() {
        return type;
    }

    public void setType(SensorType type) {
        if (type == null) {
            throw new IllegalArgumentException("Sensor type is required");
        }
        this.type = type;
        this.unit = type.getUnit();
    }

    public String getUnit() {
        return unit;
    }

    public Double getCurrentReading() {
        return currentReading;
    }

    @Override
    public String toString() {
        String readingText = (currentReading == null) ? "N/A" : (currentReading + " " + unit);
        return super.toString() + ", Type: " + type + ", Reading: " + readingText;
    }
}
