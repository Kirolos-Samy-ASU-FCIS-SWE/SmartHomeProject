package Devices_Management;

public class SensorDevice extends SmartDevice {
    private SensorType type;
    private String unit;

    public SensorDevice(String deviceName, double powerInWatts, SensorType type) {
        super(deviceName, powerInWatts);
        this.type = type;
        this.unit = (type == null) ? "" : type.getUnit();
    }

    public SensorType getType() {
        return type;
    }

    public void setType(SensorType type) {
        this.type = type;
        this.unit = (type == null) ? "" : type.getUnit();
    }

    public String getUnit() {
        return unit;
    }

    @Override
    public String toString() {
        return super.toString() + ", Type: " + type + ", Unit: " + unit;
    }
}
