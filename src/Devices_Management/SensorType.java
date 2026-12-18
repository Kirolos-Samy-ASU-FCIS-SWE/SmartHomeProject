package Devices_Management;

public enum SensorType {
    Heat("°C"),
    Motion("Boolean"),
    Light("Lux"),
    Power("W");

    private final String unit;

    SensorType(String unit) {
        this.unit = unit;
    }

    public String getUnit() {
        return unit;
    }
}
