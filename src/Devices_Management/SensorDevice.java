package Devices_Management;

public class SensorDevice extends SmartDevice {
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
    }

    public SensorType getType() {
        return type;
    }

    public void setType(SensorType type) {
        if (type == null) {
            throw new IllegalArgumentException("Sensor type is required");
        }
        this.type = type;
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
